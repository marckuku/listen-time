#define _GNU_SOURCE
#include <gtk/gtk.h>
#include <webkit2/webkit2.h>
#include <ctype.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

/* -------------------------------------------------------------------------
 * Minimal RFC 8259 UTF-8 JSON parser & serializer (zero extra dependencies)
 * ------------------------------------------------------------------------- */
typedef enum { J_NULL, J_BOOL, J_NUM, J_STR, J_OBJ, J_ARR } JType;

typedef struct JVal JVal;
typedef struct JEntry {
    char *key;
    JVal *val;
} JEntry;

struct JVal {
    JType type;
    bool b;
    double num;
    char *str;
    JEntry *entries;
    size_t len;
    JVal **items;
};

static void jval_free(JVal *v) {
    if (!v) return;
    if (v->type == J_STR) free(v->str);
    else if (v->type == J_OBJ) {
        for (size_t i = 0; i < v->len; i++) {
            free(v->entries[i].key);
            jval_free(v->entries[i].val);
        }
        free(v->entries);
    } else if (v->type == J_ARR) {
        for (size_t i = 0; i < v->len; i++) jval_free(v->items[i]);
        free(v->items);
    }
    free(v);
}

static const JVal *jobj_get(const JVal *obj, const char *key) {
    if (!obj || obj->type != J_OBJ) return NULL;
    for (size_t i = 0; i < obj->len; i++) {
        if (strcmp(obj->entries[i].key, key) == 0) return obj->entries[i].val;
    }
    return NULL;
}

static const char *jval_str(const JVal *v, const char *fallback) {
    return (v && v->type == J_STR && v->str) ? v->str : fallback;
}

static bool jval_bool(const JVal *v, bool fallback) {
    return (v && v->type == J_BOOL) ? v->b : fallback;
}

typedef struct {
    const char *p;
    const char *end;
} JParser;

static void jp_ws(JParser *jp) {
    while (jp->p < jp->end && (*jp->p == ' ' || *jp->p == '\t' || *jp->p == '\r' || *jp->p == '\n')) jp->p++;
}

static bool jp_hex4(JParser *jp, uint32_t *out) {
    if (jp->end - jp->p < 4) return false;
    uint32_t val = 0;
    for (int i = 0; i < 4; i++) {
        char c = *jp->p++;
        val <<= 4;
        if (c >= '0' && c <= '9') val |= (uint32_t)(c - '0');
        else if (c >= 'a' && c <= 'f') val |= (uint32_t)(c - 'a' + 10);
        else if (c >= 'A' && c <= 'F') val |= (uint32_t)(c - 'A' + 10);
        else return false;
    }
    *out = val;
    return true;
}

static void buf_append(char **buf, size_t *len, size_t *cap, char c) {
    if (*len + 2 > *cap) {
        *cap = (*cap == 0) ? 64 : (*cap * 2);
        *buf = (char *)realloc(*buf, *cap);
    }
    (*buf)[(*len)++] = c;
    (*buf)[*len] = '\0';
}

static void buf_append_utf8(char **buf, size_t *len, size_t *cap, uint32_t cp) {
    if (cp <= 0x7F) {
        buf_append(buf, len, cap, (char)cp);
    } else if (cp <= 0x7FF) {
        buf_append(buf, len, cap, (char)(0xC0 | (cp >> 6)));
        buf_append(buf, len, cap, (char)(0x80 | (cp & 0x3F)));
    } else if (cp <= 0xFFFF) {
        buf_append(buf, len, cap, (char)(0xE0 | (cp >> 12)));
        buf_append(buf, len, cap, (char)(0x80 | ((cp >> 6) & 0x3F)));
        buf_append(buf, len, cap, (char)(0x80 | (cp & 0x3F)));
    } else if (cp <= 0x10FFFF) {
        buf_append(buf, len, cap, (char)(0xF0 | (cp >> 18)));
        buf_append(buf, len, cap, (char)(0x80 | ((cp >> 12) & 0x3F)));
        buf_append(buf, len, cap, (char)(0x80 | ((cp >> 6) & 0x3F)));
        buf_append(buf, len, cap, (char)(0x80 | (cp & 0x3F)));
    }
}

static char *jp_parse_str(JParser *jp) {
    if (jp->p >= jp->end || *jp->p != '"') return NULL;
    jp->p++;
    size_t len = 0, cap = 64;
    char *buf = (char *)malloc(cap);
    buf[0] = '\0';
    while (jp->p < jp->end) {
        char c = *jp->p++;
        if (c == '"') return buf;
        if (c == '\\') {
            if (jp->p >= jp->end) { free(buf); return NULL; }
            char e = *jp->p++;
            switch (e) {
                case '"': buf_append(&buf, &len, &cap, '"'); break;
                case '\\': buf_append(&buf, &len, &cap, '\\'); break;
                case '/': buf_append(&buf, &len, &cap, '/'); break;
                case 'b': buf_append(&buf, &len, &cap, '\b'); break;
                case 'f': buf_append(&buf, &len, &cap, '\f'); break;
                case 'n': buf_append(&buf, &len, &cap, '\n'); break;
                case 'r': buf_append(&buf, &len, &cap, '\r'); break;
                case 't': buf_append(&buf, &len, &cap, '\t'); break;
                case 'u': {
                    uint32_t hi = 0;
                    if (!jp_hex4(jp, &hi)) { free(buf); return NULL; }
                    if (hi >= 0xD800 && hi <= 0xDBFF) {
                        if (jp->end - jp->p >= 2 && jp->p[0] == '\\' && jp->p[1] == 'u') {
                            jp->p += 2;
                            uint32_t lo = 0;
                            if (!jp_hex4(jp, &lo)) { free(buf); return NULL; }
                            if (lo >= 0xDC00 && lo <= 0xDFFF) {
                                uint32_t cp = 0x10000 + (((hi - 0xD800) << 10) | (lo - 0xDC00));
                                buf_append_utf8(&buf, &len, &cap, cp);
                                break;
                            }
                        }
                        buf_append_utf8(&buf, &len, &cap, 0xFFFD);
                    } else {
                        buf_append_utf8(&buf, &len, &cap, hi);
                    }
                    break;
                }
                default: free(buf); return NULL;
            }
        } else {
            buf_append(&buf, &len, &cap, c);
        }
    }
    free(buf);
    return NULL;
}

static JVal *jp_parse_val(JParser *jp, int depth) {
    if (depth > 32) return NULL;
    jp_ws(jp);
    if (jp->p >= jp->end) return NULL;
    char c = *jp->p;
    if (c == '"') {
        char *s = jp_parse_str(jp);
        if (!s) return NULL;
        JVal *v = (JVal *)calloc(1, sizeof(JVal));
        v->type = J_STR;
        v->str = s;
        return v;
    }
    if (c == '{') {
        jp->p++;
        JVal *v = (JVal *)calloc(1, sizeof(JVal));
        v->type = J_OBJ;
        jp_ws(jp);
        if (jp->p < jp->end && *jp->p == '}') { jp->p++; return v; }
        size_t cap = 0;
        while (jp->p < jp->end) {
            jp_ws(jp);
            char *k = jp_parse_str(jp);
            if (!k) { jval_free(v); return NULL; }
            jp_ws(jp);
            if (jp->p >= jp->end || *jp->p != ':') { free(k); jval_free(v); return NULL; }
            jp->p++;
            JVal *child = jp_parse_val(jp, depth + 1);
            if (!child) { free(k); jval_free(v); return NULL; }
            if (v->len + 1 > cap) {
                cap = cap == 0 ? 8 : cap * 2;
                v->entries = (JEntry *)realloc(v->entries, cap * sizeof(JEntry));
            }
            v->entries[v->len].key = k;
            v->entries[v->len].val = child;
            v->len++;
            jp_ws(jp);
            if (jp->p >= jp->end) { jval_free(v); return NULL; }
            if (*jp->p == '}') { jp->p++; return v; }
            if (*jp->p != ',') { jval_free(v); return NULL; }
            jp->p++;
        }
        jval_free(v);
        return NULL;
    }
    if (c == '[') {
        jp->p++;
        JVal *v = (JVal *)calloc(1, sizeof(JVal));
        v->type = J_ARR;
        jp_ws(jp);
        if (jp->p < jp->end && *jp->p == ']') { jp->p++; return v; }
        size_t cap = 0;
        while (jp->p < jp->end) {
            JVal *child = jp_parse_val(jp, depth + 1);
            if (!child) { jval_free(v); return NULL; }
            if (v->len + 1 > cap) {
                cap = cap == 0 ? 8 : cap * 2;
                v->items = (JVal **)realloc(v->items, cap * sizeof(JVal *));
            }
            v->items[v->len++] = child;
            jp_ws(jp);
            if (jp->p >= jp->end) { jval_free(v); return NULL; }
            if (*jp->p == ']') { jp->p++; return v; }
            if (*jp->p != ',') { jval_free(v); return NULL; }
            jp->p++;
        }
        jval_free(v);
        return NULL;
    }
    if (jp->end - jp->p >= 4 && memcmp(jp->p, "true", 4) == 0) {
        jp->p += 4; JVal *v = (JVal *)calloc(1, sizeof(JVal)); v->type = J_BOOL; v->b = true; return v;
    }
    if (jp->end - jp->p >= 5 && memcmp(jp->p, "false", 5) == 0) {
        jp->p += 5; JVal *v = (JVal *)calloc(1, sizeof(JVal)); v->type = J_BOOL; v->b = false; return v;
    }
    if (jp->end - jp->p >= 4 && memcmp(jp->p, "null", 4) == 0) {
        jp->p += 4; JVal *v = (JVal *)calloc(1, sizeof(JVal)); v->type = J_NULL; return v;
    }
    char *num_end = NULL;
    double d = strtod(jp->p, &num_end);
    if (num_end == jp->p) return NULL;
    jp->p = num_end;
    JVal *v = (JVal *)calloc(1, sizeof(JVal));
    v->type = J_NUM;
    v->num = d;
    return v;
}

static JVal *jparse(const char *s, size_t n) {
    JParser jp = { s, s + n };
    JVal *v = jp_parse_val(&jp, 0);
    if (!v) return NULL;
    jp_ws(&jp);
    if (jp.p != jp.end) { jval_free(v); return NULL; }
    return v;
}

static GMutex g_stdout_lock;

static void emit_simple_event(const char *type) {
    g_mutex_lock(&g_stdout_lock);
    fprintf(stdout, "{\"type\":\"%s\"}\n", type);
    fflush(stdout);
    g_mutex_unlock(&g_stdout_lock);
}

static void emit_url_event(const char *type, const char *url) {
    if (!url) return;
    g_mutex_lock(&g_stdout_lock);
    fprintf(stdout, "{\"type\":\"%s\",\"url\":\"", type);
    for (const unsigned char *p = (const unsigned char *)url; *p; p++) {
        switch (*p) {
            case '"': fputs("\\\"", stdout); break;
            case '\\': fputs("\\\\", stdout); break;
            case '\b': fputs("\\b", stdout); break;
            case '\f': fputs("\\f", stdout); break;
            case '\n': fputs("\\n", stdout); break;
            case '\r': fputs("\\r", stdout); break;
            case '\t': fputs("\\t", stdout); break;
            default:
                if (*p < 0x20) fprintf(stdout, "\\u%04x", *p);
                else fputc(*p, stdout);
        }
    }
    fputs("\"}\n", stdout);
    fflush(stdout);
    g_mutex_unlock(&g_stdout_lock);
}

/* -------------------------------------------------------------------------
 * URL Scheme Helpers
 * ------------------------------------------------------------------------- */
static bool starts_with_ci(const char *s, const char *prefix) {
    if (!s || !prefix) return false;
    while (*prefix) {
        if (!*s || tolower((unsigned char)*s) != tolower((unsigned char)*prefix)) return false;
        s++; prefix++;
    }
    return true;
}

static bool is_source_scheme(const char *url) {
    return starts_with_ci(url, "legado://") || starts_with_ci(url, "yuedu://");
}

static bool is_http_url(const char *url) {
    return starts_with_ci(url, "http://") || starts_with_ci(url, "https://");
}

static bool is_json_url(const char *url) {
    if (!is_http_url(url)) return false;
    const char *q = strchr(url, '?');
    const char *h = strchr(url, '#');
    const char *end = url + strlen(url);
    if (q && q < end) end = q;
    if (h && h < end) end = h;
    size_t len = (size_t)(end - url);
    if (len < 5) return false;
    return g_ascii_strncasecmp(end - 5, ".json", 5) == 0;
}

/* -------------------------------------------------------------------------
 * Application State
 * ------------------------------------------------------------------------- */
typedef struct {
    GtkWidget *window;
    GtkHeaderBar *header;
    GtkWidget *btn_back;
    GtkWidget *btn_forward;
    GtkWidget *btn_reload;
    GtkWidget *btn_favorite;
    GtkWidget *btn_browser;
    GtkWidget *progress;
    GtkWidget *toast_box;
    GtkWidget *toast_label;
    WebKitWebView *web_view;
    guint toast_timer;

    JVal *cfg;
    char *initial_url;
    char *initial_html;
    char *base_url;
    char *inject_js;
    bool enable_js;
    bool favorite;
    bool can_favorite;
    bool recorded_read;
    const char *lbl_load_failed;
} AppState;

static AppState g_app;

static void update_favorite_icon(void) {
    if (!g_app.btn_favorite) return;
    GtkWidget *img = gtk_image_new_from_icon_name(
        g_app.favorite ? "starred-symbolic" : "non-starred-symbolic",
        GTK_ICON_SIZE_BUTTON);
    gtk_button_set_image(GTK_BUTTON(g_app.btn_favorite), img);
}

static void update_nav_state(void) {
    if (!g_app.web_view) return;
    gtk_widget_set_sensitive(g_app.btn_back, webkit_web_view_can_go_back(g_app.web_view));
    gtk_widget_set_sensitive(g_app.btn_forward, webkit_web_view_can_go_forward(g_app.web_view));
    const char *title = webkit_web_view_get_title(g_app.web_view);
    if (title && title[0]) {
        gtk_header_bar_set_title(g_app.header, title);
        gtk_window_set_title(GTK_WINDOW(g_app.window), title);
    }
    const char *uri = webkit_web_view_get_uri(g_app.web_view);
    if (uri && is_http_url(uri)) {
        gtk_header_bar_set_subtitle(g_app.header, uri);
        gtk_widget_set_sensitive(g_app.btn_browser, TRUE);
    } else if (g_app.initial_url && is_http_url(g_app.initial_url)) {
        gtk_header_bar_set_subtitle(g_app.header, g_app.initial_url);
        gtk_widget_set_sensitive(g_app.btn_browser, TRUE);
    } else {
        gtk_header_bar_set_subtitle(g_app.header, NULL);
        gtk_widget_set_sensitive(g_app.btn_browser, FALSE);
    }
}

static gboolean hide_toast_cb(gpointer data) {
    (void)data;
    g_app.toast_timer = 0;
    gtk_widget_hide(g_app.toast_box);
    return G_SOURCE_REMOVE;
}

static void show_toast(const char *msg, bool is_error, bool sticky) {
    if (g_app.toast_timer) {
        g_source_remove(g_app.toast_timer);
        g_app.toast_timer = 0;
    }
    if (!msg || !msg[0]) {
        gtk_widget_hide(g_app.toast_box);
        return;
    }
    gtk_label_set_text(GTK_LABEL(g_app.toast_label), msg);
    GtkStyleContext *ctx = gtk_widget_get_style_context(g_app.toast_box);
    if (is_error) {
        gtk_style_context_add_class(ctx, "lt-toast-error");
    } else {
        gtk_style_context_remove_class(ctx, "lt-toast-error");
    }
    gtk_widget_show_all(g_app.toast_box);
    if (!sticky) {
        g_app.toast_timer = g_timeout_add(3200, hide_toast_cb, NULL);
    }
}

static void load_initial_content(void) {
    if (g_app.initial_html && g_app.initial_html[0]) {
        webkit_web_view_load_html(g_app.web_view, g_app.initial_html,
                                  (g_app.base_url && g_app.base_url[0]) ? g_app.base_url : NULL);
        return;
    }
    if (!g_app.initial_url || !is_http_url(g_app.initial_url)) {
        show_toast(g_app.lbl_load_failed, true, true);
        return;
    }
    WebKitURIRequest *req = webkit_uri_request_new(g_app.initial_url);
    const JVal *hdrs = jobj_get(g_app.cfg, "headers");
    if (hdrs && hdrs->type == J_OBJ) {
        SoupMessageHeaders *sh = webkit_uri_request_get_http_headers(req);
        if (sh) {
            for (size_t i = 0; i < hdrs->len; i++) {
                if (hdrs->entries[i].val && hdrs->entries[i].val->type == J_STR) {
                    soup_message_headers_append(sh, hdrs->entries[i].key, hdrs->entries[i].val->str);
                }
            }
        }
    }
    webkit_web_view_load_request(g_app.web_view, req);
    g_object_unref(req);
}

static void on_back_clicked(GtkButton *b, gpointer d) {
    (void)b; (void)d;
    if (webkit_web_view_can_go_back(g_app.web_view)) webkit_web_view_go_back(g_app.web_view);
}
static void on_forward_clicked(GtkButton *b, gpointer d) {
    (void)b; (void)d;
    if (webkit_web_view_can_go_forward(g_app.web_view)) webkit_web_view_go_forward(g_app.web_view);
}
static void on_reload_clicked(GtkButton *b, gpointer d) {
    (void)b; (void)d;
    const char *uri = webkit_web_view_get_uri(g_app.web_view);
    if (uri && is_http_url(uri)) webkit_web_view_reload(g_app.web_view);
    else load_initial_content();
}
static void on_favorite_clicked(GtkButton *b, gpointer d) {
    (void)b; (void)d;
    emit_simple_event("favorite");
}
static void on_browser_clicked(GtkButton *b, gpointer d) {
    (void)b; (void)d;
    const char *uri = webkit_web_view_get_uri(g_app.web_view);
    if (uri && is_http_url(uri)) emit_url_event("openBrowser", uri);
    else if (g_app.initial_url && is_http_url(g_app.initial_url)) emit_url_event("openBrowser", g_app.initial_url);
}

static void on_script_message(WebKitUserContentManager *mgr, WebKitJavascriptResult *res, gpointer d) {
    (void)mgr; (void)d;
    JSCValue *val = webkit_javascript_result_get_js_value(res);
    if (!val || !jsc_value_is_string(val)) return;
    char *s = jsc_value_to_string(val);
    if (s) {
        if (is_source_scheme(s) || is_json_url(s)) {
            emit_url_event("import", s);
        }
        g_free(s);
    }
}

static gboolean on_decide_policy(WebKitWebView *wv, WebKitPolicyDecision *decision, WebKitPolicyDecisionType type, gpointer d) {
    (void)d;
    if (type == WEBKIT_POLICY_DECISION_TYPE_NAVIGATION_ACTION ||
        type == WEBKIT_POLICY_DECISION_TYPE_NEW_WINDOW_ACTION) {
        WebKitNavigationPolicyDecision *npd = WEBKIT_NAVIGATION_POLICY_DECISION(decision);
        WebKitNavigationAction *action = webkit_navigation_policy_decision_get_navigation_action(npd);
        WebKitURIRequest *req = webkit_navigation_action_get_request(action);
        const char *uri = webkit_uri_request_get_uri(req);
        if (uri && is_source_scheme(uri)) {
            emit_url_event("import", uri);
            webkit_policy_decision_ignore(decision);
            return TRUE;
        }
        WebKitNavigationType nt = webkit_navigation_action_get_navigation_type(action);
        if (uri && (type == WEBKIT_POLICY_DECISION_TYPE_NEW_WINDOW_ACTION || nt == WEBKIT_NAVIGATION_TYPE_LINK_CLICKED) && is_json_url(uri)) {
            emit_url_event("import", uri);
            webkit_policy_decision_ignore(decision);
            return TRUE;
        }
        if (type == WEBKIT_POLICY_DECISION_TYPE_NEW_WINDOW_ACTION) {
            if (uri && is_http_url(uri)) webkit_web_view_load_uri(wv, uri);
            webkit_policy_decision_ignore(decision);
            return TRUE;
        }
        if (uri && !is_http_url(uri) && !starts_with_ci(uri, "about:") && !starts_with_ci(uri, "data:") && !starts_with_ci(uri, "blob:")) {
            webkit_policy_decision_ignore(decision);
            return TRUE;
        }
    } else if (type == WEBKIT_POLICY_DECISION_TYPE_RESPONSE) {
        WebKitResponsePolicyDecision *rpd = WEBKIT_RESPONSE_POLICY_DECISION(decision);
        WebKitURIResponse *resp = webkit_response_policy_decision_get_response(rpd);
        const char *uri = webkit_uri_response_get_uri(resp);
        const char *mime = webkit_uri_response_get_mime_type(resp);
        bool is_json_mime = mime && (strstr(mime, "json") != NULL);
        if (uri && is_http_url(uri) && is_json_mime &&
            (!webkit_response_policy_decision_is_mime_type_supported(rpd) || is_json_url(uri))) {
            emit_url_event("import", uri);
            webkit_policy_decision_ignore(decision);
            return TRUE;
        }
    }
    return FALSE;
}

static void on_progress_notify(GObject *obj, GParamSpec *pspec, gpointer d) {
    (void)pspec; (void)d;
    double p = webkit_web_view_get_estimated_load_progress(WEBKIT_WEB_VIEW(obj));
    if (p >= 0.999) {
        gtk_widget_hide(g_app.progress);
    } else {
        gtk_progress_bar_set_fraction(GTK_PROGRESS_BAR(g_app.progress), p < 0.08 ? 0.08 : p);
        gtk_widget_show(g_app.progress);
    }
}

static void on_title_or_uri_notify(GObject *obj, GParamSpec *pspec, gpointer d) {
    (void)obj; (void)pspec; (void)d;
    update_nav_state();
}

static void on_load_changed(WebKitWebView *wv, WebKitLoadEvent evt, gpointer d) {
    (void)wv; (void)d;
    update_nav_state();
    if (evt == WEBKIT_LOAD_FINISHED && !g_app.recorded_read) {
        g_app.recorded_read = true;
        emit_simple_event("read");
    }
}

static gboolean on_load_failed(WebKitWebView *wv, WebKitLoadEvent evt, gchar *uri, GError *err, gpointer d) {
    (void)wv; (void)evt; (void)uri; (void)d;
    if (err && (err->code == WEBKIT_NETWORK_ERROR_CANCELLED || err->code == WEBKIT_POLICY_ERROR_FRAME_LOAD_INTERRUPTED_BY_POLICY_CHANGE)) {
        return TRUE;
    }
    show_toast(g_app.lbl_load_failed, true, false);
    return FALSE;
}

static void on_window_destroy(GtkWidget *w, gpointer d) {
    (void)w; (void)d;
    emit_simple_event("closed");
    gtk_main_quit();
}

typedef struct {
    char *type;
    char *message;
    bool is_error;
    bool sticky;
    bool fav_val;
} HostCmd;

static gboolean dispatch_host_cmd(gpointer data) {
    HostCmd *cmd = (HostCmd *)data;
    if (strcmp(cmd->type, "toast") == 0) {
        show_toast(cmd->message, cmd->is_error, cmd->sticky);
    } else if (strcmp(cmd->type, "favorite") == 0) {
        g_app.favorite = cmd->fav_val;
        update_favorite_icon();
    } else if (strcmp(cmd->type, "close") == 0) {
        gtk_window_close(GTK_WINDOW(g_app.window));
    }
    free(cmd->type);
    free(cmd->message);
    free(cmd);
    return G_SOURCE_REMOVE;
}

static gpointer stdin_thread_fn(gpointer data) {
    (void)data;
    char *line = NULL;
    size_t cap = 0;
    ssize_t n;
    while ((n = getline(&line, &cap, stdin)) > 0) {
        while (n > 0 && (line[n - 1] == '\n' || line[n - 1] == '\r')) line[--n] = '\0';
        if (n == 0) continue;
        JVal *v = jparse(line, (size_t)n);
        if (!v || v->type != J_OBJ) { jval_free(v); continue; }
        const char *t = jval_str(jobj_get(v, "type"), "");
        if (t[0]) {
            HostCmd *cmd = (HostCmd *)calloc(1, sizeof(HostCmd));
            cmd->type = strdup(t);
            cmd->message = strdup(jval_str(jobj_get(v, "message"), ""));
            cmd->is_error = jval_bool(jobj_get(v, "isError"), false);
            cmd->sticky = jval_bool(jobj_get(v, "sticky"), false);
            cmd->fav_val = jval_bool(jobj_get(v, "value"), false);
            g_idle_add(dispatch_host_cmd, cmd);
        }
        jval_free(v);
    }
    free(line);
    HostCmd *close_cmd = (HostCmd *)calloc(1, sizeof(HostCmd));
    close_cmd->type = strdup("close");
    close_cmd->message = strdup("");
    g_idle_add(dispatch_host_cmd, close_cmd);
    return NULL;
}

static char *read_file_all(const char *path, size_t *out_len) {
    FILE *f = fopen(path, "rb");
    if (!f) return NULL;
    fseek(f, 0, SEEK_END);
    long sz = ftell(f);
    fseek(f, 0, SEEK_SET);
    if (sz <= 0 || sz > 64L * 1024L * 1024L) { fclose(f); return NULL; }
    char *buf = (char *)malloc((size_t)sz + 1);
    size_t r = fread(buf, 1, (size_t)sz, f);
    fclose(f);
    buf[r] = '\0';
    *out_len = r;
    return buf;
}

int main(int argc, char **argv) {
    if (argc < 2) return 2;
    size_t cfg_len = 0;
    char *cfg_raw = read_file_all(argv[1], &cfg_len);
    unlink(argv[1]);
    if (!cfg_raw) return 3;

    JVal *cfg = jparse(cfg_raw, cfg_len);
    free(cfg_raw);
    if (!cfg || cfg->type != J_OBJ) { jval_free(cfg); return 4; }

    if (!gtk_init_check(&argc, &argv)) {
        emit_simple_event("unavailable");
        jval_free(cfg);
        return 10;
    }

    memset(&g_app, 0, sizeof(g_app));
    g_app.cfg = cfg;
    g_app.initial_url = (char *)jval_str(jobj_get(cfg, "url"), "");
    g_app.initial_html = (char *)jval_str(jobj_get(cfg, "html"), NULL);
    g_app.base_url = (char *)jval_str(jobj_get(cfg, "baseUrl"), NULL);
    g_app.inject_js = (char *)jval_str(jobj_get(cfg, "injectJs"), NULL);
    g_app.enable_js = jval_bool(jobj_get(cfg, "enableJs"), true);
    g_app.favorite = jval_bool(jobj_get(cfg, "favorite"), false);
    g_app.can_favorite = jval_bool(jobj_get(cfg, "canFavorite"), true);

    const JVal *labels = jobj_get(cfg, "labels");
    const char *lbl_back = jval_str(jobj_get(labels, "back"), "Back");
    const char *lbl_fwd = jval_str(jobj_get(labels, "forward"), "Forward");
    const char *lbl_reload = jval_str(jobj_get(labels, "refresh"), "Refresh");
    const char *lbl_fav = jval_str(jobj_get(labels, "favorite"), "Favorite");
    const char *lbl_browser = jval_str(jobj_get(labels, "openBrowser"), "Open in browser");
    g_app.lbl_load_failed = jval_str(jobj_get(labels, "loadFailed"), "Failed to load page");
    const char *title = jval_str(jobj_get(cfg, "title"), "Listen Time");
    if (!title[0]) title = "Listen Time";

    GtkCssProvider *css = gtk_css_provider_new();
    gtk_css_provider_load_from_data(css,
        ".lt-toast { background: rgba(24,28,32,0.88); color: #ffffff; border-radius: 18px; padding: 7px 16px; font-size: 13px; }"
        ".lt-toast-error { background: rgba(180,35,24,0.92); color: #ffffff; }"
        "progressbar.lt-progress trough { min-height: 2px; background: transparent; }"
        "progressbar.lt-progress progress { min-height: 2px; }", -1, NULL);
    gtk_style_context_add_provider_for_screen(gdk_screen_get_default(), GTK_STYLE_PROVIDER(css), GTK_STYLE_PROVIDER_PRIORITY_APPLICATION);
    g_object_unref(css);

    g_app.window = gtk_window_new(GTK_WINDOW_TOPLEVEL);
    gtk_window_set_default_size(GTK_WINDOW(g_app.window), 1060, 760);
    gtk_widget_set_size_request(g_app.window, 560, 420);
    gtk_window_set_position(GTK_WINDOW(g_app.window), GTK_WIN_POS_CENTER);
    gtk_window_set_title(GTK_WINDOW(g_app.window), title);

    g_app.header = GTK_HEADER_BAR(gtk_header_bar_new());
    gtk_header_bar_set_show_close_button(g_app.header, TRUE);
    gtk_header_bar_set_title(g_app.header, title);
    if (is_http_url(g_app.initial_url)) gtk_header_bar_set_subtitle(g_app.header, g_app.initial_url);

    g_app.btn_back = gtk_button_new_from_icon_name("go-previous-symbolic", GTK_ICON_SIZE_BUTTON);
    gtk_widget_set_tooltip_text(g_app.btn_back, lbl_back);
    g_signal_connect(g_app.btn_back, "clicked", G_CALLBACK(on_back_clicked), NULL);
    gtk_header_bar_pack_start(g_app.header, g_app.btn_back);

    g_app.btn_forward = gtk_button_new_from_icon_name("go-next-symbolic", GTK_ICON_SIZE_BUTTON);
    gtk_widget_set_tooltip_text(g_app.btn_forward, lbl_fwd);
    g_signal_connect(g_app.btn_forward, "clicked", G_CALLBACK(on_forward_clicked), NULL);
    gtk_header_bar_pack_start(g_app.header, g_app.btn_forward);

    g_app.btn_reload = gtk_button_new_from_icon_name("view-refresh-symbolic", GTK_ICON_SIZE_BUTTON);
    gtk_widget_set_tooltip_text(g_app.btn_reload, lbl_reload);
    g_signal_connect(g_app.btn_reload, "clicked", G_CALLBACK(on_reload_clicked), NULL);
    gtk_header_bar_pack_start(g_app.header, g_app.btn_reload);

    g_app.btn_browser = gtk_button_new_from_icon_name("web-browser-symbolic", GTK_ICON_SIZE_BUTTON);
    gtk_widget_set_tooltip_text(g_app.btn_browser, lbl_browser);
    g_signal_connect(g_app.btn_browser, "clicked", G_CALLBACK(on_browser_clicked), NULL);
    gtk_header_bar_pack_end(g_app.header, g_app.btn_browser);

    if (g_app.can_favorite) {
        g_app.btn_favorite = gtk_button_new();
        gtk_widget_set_tooltip_text(g_app.btn_favorite, lbl_fav);
        update_favorite_icon();
        g_signal_connect(g_app.btn_favorite, "clicked", G_CALLBACK(on_favorite_clicked), NULL);
        gtk_header_bar_pack_end(g_app.header, g_app.btn_favorite);
    }
    gtk_window_set_titlebar(GTK_WINDOW(g_app.window), GTK_WIDGET(g_app.header));

    WebKitUserContentManager *ucm = webkit_user_content_manager_new();
    g_signal_connect(ucm, "script-message-received::listenTimeBridge", G_CALLBACK(on_script_message), NULL);
    webkit_user_content_manager_register_script_message_handler(ucm, "listenTimeBridge");

    const char *bridge_js =
        "(function(){"
        "function isImp(u){if(!u)return false;var l=String(u).trim().toLowerCase();"
        "return l.indexOf('legado://')===0||l.indexOf('yuedu://')===0;}"
        "var origOpen=window.open;"
        "window.open=function(u){if(isImp(u)){try{window.webkit.messageHandlers.listenTimeBridge.postMessage(String(u));}catch(e){}return null;}"
        "if(u){location.href=u;return null;}return origOpen?origOpen.apply(this,arguments):null;};"
        "document.addEventListener('click',function(ev){"
        "var a=ev.target&&ev.target.closest?ev.target.closest('a[href]'):null;"
        "if(!a)return;var href=a.getAttribute('href')||'';"
        "if(isImp(href)){ev.preventDefault();try{window.webkit.messageHandlers.listenTimeBridge.postMessage(href);}catch(e){}}"
        "},true);"
        "})();";
    WebKitUserScript *us = webkit_user_script_new(
        bridge_js, WEBKIT_USER_CONTENT_INJECT_ALL_FRAMES, WEBKIT_USER_SCRIPT_INJECT_AT_DOCUMENT_START, NULL, NULL);
    webkit_user_content_manager_add_script(ucm, us);
    webkit_user_script_unref(us);

    if (g_app.enable_js && (!g_app.initial_html || !g_app.initial_html[0]) && g_app.inject_js && g_app.inject_js[0]) {
        WebKitUserScript *inj = webkit_user_script_new(
            g_app.inject_js, WEBKIT_USER_CONTENT_INJECT_TOP_FRAME, WEBKIT_USER_SCRIPT_INJECT_AT_DOCUMENT_END, NULL, NULL);
        webkit_user_content_manager_add_script(ucm, inj);
        webkit_user_script_unref(inj);
    }

    g_app.web_view = WEBKIT_WEB_VIEW(webkit_web_view_new_with_user_content_manager(ucm));
    WebKitSettings *settings = webkit_web_view_get_settings(g_app.web_view);
    webkit_settings_set_enable_javascript(settings, g_app.enable_js);
    const char *ua = jval_str(jobj_get(cfg, "userAgent"), NULL);
    if (ua && ua[0]) webkit_settings_set_user_agent(settings, ua);

    g_signal_connect(g_app.web_view, "decide-policy", G_CALLBACK(on_decide_policy), NULL);
    g_signal_connect(g_app.web_view, "notify::estimated-load-progress", G_CALLBACK(on_progress_notify), NULL);
    g_signal_connect(g_app.web_view, "notify::title", G_CALLBACK(on_title_or_uri_notify), NULL);
    g_signal_connect(g_app.web_view, "notify::uri", G_CALLBACK(on_title_or_uri_notify), NULL);
    g_signal_connect(g_app.web_view, "load-changed", G_CALLBACK(on_load_changed), NULL);
    g_signal_connect(g_app.web_view, "load-failed", G_CALLBACK(on_load_failed), NULL);
    g_signal_connect(g_app.window, "destroy", G_CALLBACK(on_window_destroy), NULL);

    GtkWidget *overlay = gtk_overlay_new();
    gtk_container_add(GTK_CONTAINER(overlay), GTK_WIDGET(g_app.web_view));

    g_app.progress = gtk_progress_bar_new();
    gtk_style_context_add_class(gtk_widget_get_style_context(g_app.progress), "lt-progress");
    gtk_widget_set_valign(g_app.progress, GTK_ALIGN_START);
    gtk_widget_set_halign(g_app.progress, GTK_ALIGN_FILL);
    gtk_widget_set_no_show_all(g_app.progress, TRUE);
    gtk_overlay_add_overlay(GTK_OVERLAY(overlay), g_app.progress);

    g_app.toast_box = gtk_event_box_new();
    gtk_style_context_add_class(gtk_widget_get_style_context(g_app.toast_box), "lt-toast");
    gtk_widget_set_halign(g_app.toast_box, GTK_ALIGN_CENTER);
    gtk_widget_set_valign(g_app.toast_box, GTK_ALIGN_END);
    gtk_widget_set_margin_bottom(g_app.toast_box, 24);
    gtk_widget_set_no_show_all(g_app.toast_box, TRUE);
    g_app.toast_label = gtk_label_new("");
    gtk_container_add(GTK_CONTAINER(g_app.toast_box), g_app.toast_label);
    gtk_overlay_add_overlay(GTK_OVERLAY(overlay), g_app.toast_box);

    gtk_container_add(GTK_CONTAINER(g_app.window), overlay);
    gtk_widget_show_all(g_app.window);
    update_nav_state();

    g_thread_new("stdin-reader", stdin_thread_fn, NULL);
    load_initial_content();
    emit_simple_event("ready");

    gtk_main();
    g_object_unref(ucm);
    jval_free(cfg);
    return 0;
}
