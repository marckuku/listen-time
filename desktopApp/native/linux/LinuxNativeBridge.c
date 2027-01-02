#define _POSIX_C_SOURCE 200809L
#include <dlfcn.h>
#include <gio/gio.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

/* ---------------------------------------------------------------------------
 * MPRIS2 command codes returned by lt_mpris_wait_command
 * --------------------------------------------------------------------------- */
enum MprisCmd {
    MPRIS_CMD_NONE = 0,
    MPRIS_CMD_PLAY = 1,
    MPRIS_CMD_PAUSE = 2,
    MPRIS_CMD_NEXT = 3,
    MPRIS_CMD_PREVIOUS = 4,
    MPRIS_CMD_PLAY_PAUSE = 5,
    MPRIS_CMD_RAISE = 6,
    MPRIS_CMD_SEEK = 7,
    MPRIS_CMD_SET_POSITION = 8,
};

typedef struct CmdNode {
    int cmd;
    long long arg_us;
    struct CmdNode* next;
} CmdNode;

typedef struct MprisContext {
    pthread_mutex_t mutex;
    pthread_cond_t cmd_cv;
    pthread_cond_t ready_cv;
    pthread_cond_t destroy_cv;

    int stopping;
    int started;
    int active_waiters;
    int ready;

    CmdNode* q_head;
    CmdNode* q_tail;

    char* title;
    char* artist;
    char* album;
    char* art_url;
    long long duration_us;
    long long position_us;
    int64_t pos_anchor_ms;
    int is_playing;
    int is_cleared;
    double rate;

    GMainContext* main_ctx;
    GMainLoop* loop;
    GDBusConnection* conn;
    GDBusNodeInfo* introspection;
    guint owner_id;
    guint root_reg_id;
    guint player_reg_id;
    pthread_t thread;
} MprisContext;

static const gchar MPRIS_XML[] =
    "<node>"
    "  <interface name='org.mpris.MediaPlayer2'>"
    "    <method name='Raise'/>"
    "    <method name='Quit'/>"
    "    <property name='CanQuit' type='b' access='read'/>"
    "    <property name='CanRaise' type='b' access='read'/>"
    "    <property name='HasTrackList' type='b' access='read'/>"
    "    <property name='Identity' type='s' access='read'/>"
    "    <property name='DesktopEntry' type='s' access='read'/>"
    "    <property name='SupportedUriSchemes' type='as' access='read'/>"
    "    <property name='SupportedMimeTypes' type='as' access='read'/>"
    "  </interface>"
    "  <interface name='org.mpris.MediaPlayer2.Player'>"
    "    <method name='Next'/>"
    "    <method name='Previous'/>"
    "    <method name='Pause'/>"
    "    <method name='PlayPause'/>"
    "    <method name='Stop'/>"
    "    <method name='Play'/>"
    "    <method name='Seek'><arg type='x' name='Offset' direction='in'/></method>"
    "    <method name='SetPosition'>"
    "      <arg type='o' name='TrackId' direction='in'/>"
    "      <arg type='x' name='Position' direction='in'/>"
    "    </method>"
    "    <signal name='Seeked'><arg type='x' name='Position'/></signal>"
    "    <property name='PlaybackStatus' type='s' access='read'/>"
    "    <property name='Rate' type='d' access='readwrite'/>"
    "    <property name='MinimumRate' type='d' access='read'/>"
    "    <property name='MaximumRate' type='d' access='read'/>"
    "    <property name='Metadata' type='a{sv}' access='read'/>"
    "    <property name='Volume' type='d' access='readwrite'/>"
    "    <property name='Position' type='x' access='read'/>"
    "    <property name='CanGoNext' type='b' access='read'/>"
    "    <property name='CanGoPrevious' type='b' access='read'/>"
    "    <property name='CanPlay' type='b' access='read'/>"
    "    <property name='CanPause' type='b' access='read'/>"
    "    <property name='CanSeek' type='b' access='read'/>"
    "    <property name='CanControl' type='b' access='read'/>"
    "  </interface>"
    "</node>";

static int64_t monotonic_ms(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (int64_t)ts.tv_sec * 1000LL + (int64_t)(ts.tv_nsec / 1000000L);
}

static char* dup_str(const char* s) {
    return strdup(s ? s : "");
}

static int str_eq(const char* a, const char* b) {
    return strcmp(a ? a : "", b ? b : "") == 0;
}

static void push_command(MprisContext* ctx, int cmd, long long arg_us) {
    CmdNode* node = (CmdNode*)malloc(sizeof(CmdNode));
    if (!node) return;
    node->cmd = cmd;
    node->arg_us = arg_us;
    node->next = NULL;

    pthread_mutex_lock(&ctx->mutex);
    if (!ctx->stopping) {
        if (ctx->q_tail) {
            ctx->q_tail->next = node;
            ctx->q_tail = node;
        } else {
            ctx->q_head = node;
            ctx->q_tail = node;
        }
        pthread_cond_signal(&ctx->cmd_cv);
    } else {
        free(node);
    }
    pthread_mutex_unlock(&ctx->mutex);
}

static GVariant* build_metadata_locked(MprisContext* ctx) {
    GVariantBuilder b;
    g_variant_builder_init(&b, G_VARIANT_TYPE("a{sv}"));
    if (ctx->is_cleared || (!ctx->title || ctx->title[0] == '\0')) {
        return g_variant_builder_end(&b);
    }
    g_variant_builder_add(&b, "{sv}", "mpris:trackid",
                          g_variant_new_object_path("/io/github/marckuku/listentime/track/current"));
    g_variant_builder_add(&b, "{sv}", "xesam:title", g_variant_new_string(ctx->title));
    if (ctx->artist && ctx->artist[0] != '\0') {
        GVariantBuilder artists;
        g_variant_builder_init(&artists, G_VARIANT_TYPE("as"));
        g_variant_builder_add(&artists, "s", ctx->artist);
        g_variant_builder_add(&b, "{sv}", "xesam:artist", g_variant_builder_end(&artists));
    }
    if (ctx->album && ctx->album[0] != '\0') {
        g_variant_builder_add(&b, "{sv}", "xesam:album", g_variant_new_string(ctx->album));
    }
    if (ctx->art_url && ctx->art_url[0] != '\0') {
        g_variant_builder_add(&b, "{sv}", "mpris:artUrl", g_variant_new_string(ctx->art_url));
    }
    if (ctx->duration_us > 0) {
        g_variant_builder_add(&b, "{sv}", "mpris:length", g_variant_new_int64(ctx->duration_us));
    }
    return g_variant_builder_end(&b);
}

static const char* playback_status_locked(MprisContext* ctx) {
    if (ctx->is_cleared) return "Stopped";
    return ctx->is_playing ? "Playing" : "Paused";
}

static gboolean emit_properties_cb(gpointer data) {
    MprisContext* ctx = (MprisContext*)data;
    if (!ctx->conn) return G_SOURCE_REMOVE;

    GVariantBuilder changed;
    g_variant_builder_init(&changed, G_VARIANT_TYPE("a{sv}"));

    pthread_mutex_lock(&ctx->mutex);
    const char* status = playback_status_locked(ctx);
    double rate = ctx->rate;
    GVariant* meta = build_metadata_locked(ctx);
    pthread_mutex_unlock(&ctx->mutex);

    g_variant_builder_add(&changed, "{sv}", "PlaybackStatus", g_variant_new_string(status));
    g_variant_builder_add(&changed, "{sv}", "Rate", g_variant_new_double(rate));
    g_variant_builder_add(&changed, "{sv}", "Metadata", meta);

    GVariantBuilder invalidated;
    g_variant_builder_init(&invalidated, G_VARIANT_TYPE("as"));

    g_dbus_connection_emit_signal(
        ctx->conn,
        NULL,
        "/org/mpris/MediaPlayer2",
        "org.freedesktop.DBus.Properties",
        "PropertiesChanged",
        g_variant_new("(sa{sv}as)", "org.mpris.MediaPlayer2.Player", &changed, &invalidated),
        NULL);
    return G_SOURCE_REMOVE;
}

typedef struct SeekPayload {
    MprisContext* ctx;
    long long pos_us;
} SeekPayload;

static gboolean emit_seeked_cb(gpointer data) {
    SeekPayload* payload = (SeekPayload*)data;
    MprisContext* ctx = payload->ctx;
    if (ctx->conn) {
        g_dbus_connection_emit_signal(
            ctx->conn,
            NULL,
            "/org/mpris/MediaPlayer2",
            "org.mpris.MediaPlayer2.Player",
            "Seeked",
            g_variant_new("(x)", (gint64)payload->pos_us),
            NULL);
    }
    free(payload);
    return G_SOURCE_REMOVE;
}

static void handle_root_method(
    GDBusConnection* conn,
    const gchar* sender,
    const gchar* object_path,
    const gchar* interface_name,
    const gchar* method_name,
    GVariant* parameters,
    GDBusMethodInvocation* invocation,
    gpointer user_data
) {
    (void)conn; (void)sender; (void)object_path; (void)interface_name; (void)parameters;
    MprisContext* ctx = (MprisContext*)user_data;
    if (strcmp(method_name, "Raise") == 0) {
        push_command(ctx, MPRIS_CMD_RAISE, 0);
    }
    g_dbus_method_invocation_return_value(invocation, NULL);
}

static GVariant* handle_root_get_prop(
    GDBusConnection* conn,
    const gchar* sender,
    const gchar* object_path,
    const gchar* interface_name,
    const gchar* property_name,
    GError** error,
    gpointer user_data
) {
    (void)conn; (void)sender; (void)object_path; (void)interface_name; (void)error; (void)user_data;
    if (strcmp(property_name, "CanQuit") == 0) return g_variant_new_boolean(FALSE);
    if (strcmp(property_name, "CanRaise") == 0) return g_variant_new_boolean(TRUE);
    if (strcmp(property_name, "HasTrackList") == 0) return g_variant_new_boolean(FALSE);
    if (strcmp(property_name, "Identity") == 0) return g_variant_new_string("Listen Time");
    if (strcmp(property_name, "DesktopEntry") == 0) return g_variant_new_string("listen-time");
    if (strcmp(property_name, "SupportedUriSchemes") == 0 || strcmp(property_name, "SupportedMimeTypes") == 0) {
        const gchar* empty[] = { NULL };
        return g_variant_new_strv(empty, 0);
    }
    return NULL;
}

static void handle_player_method(
    GDBusConnection* conn,
    const gchar* sender,
    const gchar* object_path,
    const gchar* interface_name,
    const gchar* method_name,
    GVariant* parameters,
    GDBusMethodInvocation* invocation,
    gpointer user_data
) {
    (void)conn; (void)sender; (void)object_path; (void)interface_name;
    MprisContext* ctx = (MprisContext*)user_data;
    if (strcmp(method_name, "Play") == 0) {
        push_command(ctx, MPRIS_CMD_PLAY, 0);
    } else if (strcmp(method_name, "Pause") == 0 || strcmp(method_name, "Stop") == 0) {
        push_command(ctx, MPRIS_CMD_PAUSE, 0);
    } else if (strcmp(method_name, "PlayPause") == 0) {
        push_command(ctx, MPRIS_CMD_PLAY_PAUSE, 0);
    } else if (strcmp(method_name, "Next") == 0) {
        push_command(ctx, MPRIS_CMD_NEXT, 0);
    } else if (strcmp(method_name, "Previous") == 0) {
        push_command(ctx, MPRIS_CMD_PREVIOUS, 0);
    } else if (strcmp(method_name, "Seek") == 0) {
        gint64 offset = 0;
        g_variant_get(parameters, "(x)", &offset);
        push_command(ctx, MPRIS_CMD_SEEK, (long long)offset);
    } else if (strcmp(method_name, "SetPosition") == 0) {
        const gchar* track_id = NULL;
        gint64 pos = 0;
        g_variant_get(parameters, "(&ox)", &track_id, &pos);
        push_command(ctx, MPRIS_CMD_SET_POSITION, (long long)pos);
    }
    g_dbus_method_invocation_return_value(invocation, NULL);
}

static GVariant* handle_player_get_prop(
    GDBusConnection* conn,
    const gchar* sender,
    const gchar* object_path,
    const gchar* interface_name,
    const gchar* property_name,
    GError** error,
    gpointer user_data
) {
    (void)conn; (void)sender; (void)object_path; (void)interface_name; (void)error;
    MprisContext* ctx = (MprisContext*)user_data;
    pthread_mutex_lock(&ctx->mutex);
    GVariant* ret = NULL;
    if (strcmp(property_name, "PlaybackStatus") == 0) {
        ret = g_variant_new_string(playback_status_locked(ctx));
    } else if (strcmp(property_name, "Rate") == 0) {
        ret = g_variant_new_double(ctx->rate);
    } else if (strcmp(property_name, "MinimumRate") == 0) {
        ret = g_variant_new_double(0.5);
    } else if (strcmp(property_name, "MaximumRate") == 0) {
        ret = g_variant_new_double(3.0);
    } else if (strcmp(property_name, "Metadata") == 0) {
        ret = build_metadata_locked(ctx);
    } else if (strcmp(property_name, "Volume") == 0) {
        ret = g_variant_new_double(1.0);
    } else if (strcmp(property_name, "Position") == 0) {
        long long est = ctx->position_us;
        if (ctx->is_playing && !ctx->is_cleared && ctx->pos_anchor_ms > 0) {
            int64_t elapsed_ms = monotonic_ms() - ctx->pos_anchor_ms;
            if (elapsed_ms > 0) {
                est += (long long)((double)elapsed_ms * 1000.0 * ctx->rate);
            }
        }
        ret = g_variant_new_int64((gint64)(est > 0 ? est : 0));
    } else if (strcmp(property_name, "CanGoNext") == 0 ||
               strcmp(property_name, "CanGoPrevious") == 0 ||
               strcmp(property_name, "CanPlay") == 0 ||
               strcmp(property_name, "CanPause") == 0 ||
               strcmp(property_name, "CanSeek") == 0 ||
               strcmp(property_name, "CanControl") == 0) {
        ret = g_variant_new_boolean(TRUE);
    }
    pthread_mutex_unlock(&ctx->mutex);
    return ret;
}

static gboolean handle_player_set_prop(
    GDBusConnection* conn,
    const gchar* sender,
    const gchar* object_path,
    const gchar* interface_name,
    const gchar* property_name,
    GVariant* value,
    GError** error,
    gpointer user_data
) {
    (void)conn; (void)sender; (void)object_path; (void)interface_name;
    (void)property_name; (void)value; (void)error; (void)user_data;
    return TRUE;
}

static const GDBusInterfaceVTable ROOT_VTABLE = {
    handle_root_method,
    handle_root_get_prop,
    NULL,
};

static const GDBusInterfaceVTable PLAYER_VTABLE = {
    handle_player_method,
    handle_player_get_prop,
    handle_player_set_prop,
};

static void* mpris_thread_main(void* arg) {
    MprisContext* ctx = (MprisContext*)arg;
    ctx->main_ctx = g_main_context_new();
    g_main_context_push_thread_default(ctx->main_ctx);
    ctx->loop = g_main_loop_new(ctx->main_ctx, FALSE);

    GError* err = NULL;
    ctx->introspection = g_dbus_node_info_new_for_xml(MPRIS_XML, &err);
    if (err) {
        g_clear_error(&err);
    }

    ctx->conn = g_bus_get_sync(G_BUS_TYPE_SESSION, NULL, &err);
    if (err) {
        g_clear_error(&err);
    }

    int ok = 0;
    if (ctx->conn && ctx->introspection) {
        ctx->root_reg_id = g_dbus_connection_register_object(
            ctx->conn,
            "/org/mpris/MediaPlayer2",
            ctx->introspection->interfaces[0],
            &ROOT_VTABLE,
            ctx,
            NULL,
            &err);
        if (err) g_clear_error(&err);

        ctx->player_reg_id = g_dbus_connection_register_object(
            ctx->conn,
            "/org/mpris/MediaPlayer2",
            ctx->introspection->interfaces[1],
            &PLAYER_VTABLE,
            ctx,
            NULL,
            &err);
        if (err) g_clear_error(&err);

        if (ctx->root_reg_id > 0 && ctx->player_reg_id > 0) {
            ctx->owner_id = g_bus_own_name_on_connection(
                ctx->conn,
                "org.mpris.MediaPlayer2.listentime",
                G_BUS_NAME_OWNER_FLAGS_NONE,
                NULL,
                NULL,
                NULL,
                NULL);
            ok = 1;
        }
    }

    pthread_mutex_lock(&ctx->mutex);
    ctx->ready = ok;
    ctx->started = 1;
    pthread_cond_signal(&ctx->ready_cv);
    pthread_mutex_unlock(&ctx->mutex);

    if (ok) {
        g_main_loop_run(ctx->loop);
    }

    if (ctx->owner_id > 0) {
        g_bus_unown_name(ctx->owner_id);
        ctx->owner_id = 0;
    }
    if (ctx->conn) {
        if (ctx->root_reg_id > 0) {
            g_dbus_connection_unregister_object(ctx->conn, ctx->root_reg_id);
            ctx->root_reg_id = 0;
        }
        if (ctx->player_reg_id > 0) {
            g_dbus_connection_unregister_object(ctx->conn, ctx->player_reg_id);
            ctx->player_reg_id = 0;
        }
        g_object_unref(ctx->conn);
        ctx->conn = NULL;
    }
    if (ctx->introspection) {
        g_dbus_node_info_unref(ctx->introspection);
        ctx->introspection = NULL;
    }
    g_main_context_pop_thread_default(ctx->main_ctx);
    g_main_loop_unref(ctx->loop);
    ctx->loop = NULL;
    g_main_context_unref(ctx->main_ctx);
    ctx->main_ctx = NULL;
    return NULL;
}

void* lt_mpris_create(void) {
    MprisContext* ctx = (MprisContext*)calloc(1, sizeof(MprisContext));
    if (!ctx) return NULL;
    pthread_mutex_init(&ctx->mutex, NULL);
    pthread_cond_init(&ctx->cmd_cv, NULL);
    pthread_cond_init(&ctx->ready_cv, NULL);
    pthread_cond_init(&ctx->destroy_cv, NULL);
    ctx->title = dup_str("");
    ctx->artist = dup_str("");
    ctx->album = dup_str("");
    ctx->art_url = dup_str("");
    ctx->is_cleared = 1;
    ctx->rate = 1.0;

    if (pthread_create(&ctx->thread, NULL, mpris_thread_main, ctx) != 0) {
        free(ctx->title); free(ctx->artist); free(ctx->album); free(ctx->art_url);
        pthread_cond_destroy(&ctx->destroy_cv);
        pthread_cond_destroy(&ctx->ready_cv);
        pthread_cond_destroy(&ctx->cmd_cv);
        pthread_mutex_destroy(&ctx->mutex);
        free(ctx);
        return NULL;
    }

    pthread_mutex_lock(&ctx->mutex);
    while (!ctx->started) {
        pthread_cond_wait(&ctx->ready_cv, &ctx->mutex);
    }
    int ok = ctx->ready;
    pthread_mutex_unlock(&ctx->mutex);

    if (!ok) {
        pthread_join(ctx->thread, NULL);
        free(ctx->title); free(ctx->artist); free(ctx->album); free(ctx->art_url);
        pthread_cond_destroy(&ctx->destroy_cv);
        pthread_cond_destroy(&ctx->ready_cv);
        pthread_cond_destroy(&ctx->cmd_cv);
        pthread_mutex_destroy(&ctx->mutex);
        free(ctx);
        return NULL;
    }
    return ctx;
}

void lt_mpris_destroy(void* ptr) {
    if (!ptr) return;
    MprisContext* ctx = (MprisContext*)ptr;

    pthread_mutex_lock(&ctx->mutex);
    ctx->stopping = 1;
    pthread_cond_broadcast(&ctx->cmd_cv);
    while (ctx->active_waiters > 0) {
        pthread_cond_wait(&ctx->destroy_cv, &ctx->mutex);
    }
    GMainLoop* loop = ctx->loop;
    pthread_mutex_unlock(&ctx->mutex);

    if (loop) {
        g_main_loop_quit(loop);
    }
    pthread_join(ctx->thread, NULL);

    CmdNode* cur = ctx->q_head;
    while (cur) {
        CmdNode* next = cur->next;
        free(cur);
        cur = next;
    }
    free(ctx->title);
    free(ctx->artist);
    free(ctx->album);
    free(ctx->art_url);
    pthread_cond_destroy(&ctx->destroy_cv);
    pthread_cond_destroy(&ctx->ready_cv);
    pthread_cond_destroy(&ctx->cmd_cv);
    pthread_mutex_destroy(&ctx->mutex);
    free(ctx);
}

void lt_mpris_update(
    void* ptr,
    const char* title,
    const char* artist,
    const char* album,
    const char* art_url,
    long long duration_ms,
    long long position_ms,
    int is_playing,
    double speed
) {
    if (!ptr) return;
    MprisContext* ctx = (MprisContext*)ptr;
    const char* t = title ? title : "";
    const char* a = artist ? artist : "";
    const char* al = album ? album : "";
    const char* au = art_url ? art_url : "";
    long long dur_us = duration_ms > 0 ? duration_ms * 1000LL : 0LL;
    long long pos_us = position_ms > 0 ? position_ms * 1000LL : 0LL;
    double rate = speed > 0.1 ? speed : 1.0;
    int playing = is_playing ? 1 : 0;

    int props_changed = 0;
    int seeked = 0;
    GMainContext* main_ctx = NULL;

    pthread_mutex_lock(&ctx->mutex);
    if (!ctx->stopping) {
        int64_t now_ms = monotonic_ms();
        long long expected_us = ctx->position_us;
        if (ctx->is_playing && !ctx->is_cleared && ctx->pos_anchor_ms > 0) {
            int64_t dt = now_ms - ctx->pos_anchor_ms;
            if (dt > 0) expected_us += (long long)((double)dt * 1000.0 * ctx->rate);
        }
        long long delta_us = pos_us > expected_us ? (pos_us - expected_us) : (expected_us - pos_us);
        if (!ctx->is_cleared && str_eq(ctx->title, t) && delta_us > 2500000LL) {
            seeked = 1;
        }
        if (ctx->is_cleared ||
            !str_eq(ctx->title, t) ||
            !str_eq(ctx->artist, a) ||
            !str_eq(ctx->album, al) ||
            !str_eq(ctx->art_url, au) ||
            ctx->duration_us != dur_us ||
            ctx->is_playing != playing ||
            (ctx->rate - rate > 0.01 || rate - ctx->rate > 0.01)) {
            props_changed = 1;
        }

        free(ctx->title); ctx->title = dup_str(t);
        free(ctx->artist); ctx->artist = dup_str(a);
        free(ctx->album); ctx->album = dup_str(al);
        free(ctx->art_url); ctx->art_url = dup_str(au);
        ctx->duration_us = dur_us;
        ctx->position_us = pos_us;
        ctx->pos_anchor_ms = now_ms;
        ctx->is_playing = playing;
        ctx->is_cleared = 0;
        ctx->rate = rate;
        main_ctx = ctx->main_ctx;
    }
    pthread_mutex_unlock(&ctx->mutex);

    if (main_ctx && props_changed) {
        g_main_context_invoke(main_ctx, emit_properties_cb, ctx);
    }
    if (main_ctx && seeked) {
        SeekPayload* sp = (SeekPayload*)malloc(sizeof(SeekPayload));
        if (sp) {
            sp->ctx = ctx;
            sp->pos_us = pos_us;
            g_main_context_invoke(main_ctx, emit_seeked_cb, sp);
        }
    }
}

void lt_mpris_clear(void* ptr) {
    if (!ptr) return;
    MprisContext* ctx = (MprisContext*)ptr;
    int changed = 0;
    GMainContext* main_ctx = NULL;
    pthread_mutex_lock(&ctx->mutex);
    if (!ctx->stopping && !ctx->is_cleared) {
        ctx->is_cleared = 1;
        ctx->is_playing = 0;
        ctx->position_us = 0;
        ctx->duration_us = 0;
        ctx->pos_anchor_ms = 0;
        free(ctx->title); ctx->title = dup_str("");
        free(ctx->artist); ctx->artist = dup_str("");
        free(ctx->album); ctx->album = dup_str("");
        free(ctx->art_url); ctx->art_url = dup_str("");
        main_ctx = ctx->main_ctx;
        changed = 1;
    }
    pthread_mutex_unlock(&ctx->mutex);
    if (main_ctx && changed) {
        g_main_context_invoke(main_ctx, emit_properties_cb, ctx);
    }
}

int lt_mpris_wait_command(void* ptr, long long* out_arg_us) {
    if (out_arg_us) *out_arg_us = 0;
    if (!ptr) return MPRIS_CMD_NONE;
    MprisContext* ctx = (MprisContext*)ptr;

    pthread_mutex_lock(&ctx->mutex);
    if (ctx->stopping) {
        pthread_mutex_unlock(&ctx->mutex);
        return MPRIS_CMD_NONE;
    }
    ++ctx->active_waiters;
    while (!ctx->stopping && !ctx->q_head) {
        pthread_cond_wait(&ctx->cmd_cv, &ctx->mutex);
    }
    int cmd = MPRIS_CMD_NONE;
    if (!ctx->stopping && ctx->q_head) {
        CmdNode* node = ctx->q_head;
        ctx->q_head = node->next;
        if (!ctx->q_head) ctx->q_tail = NULL;
        cmd = node->cmd;
        if (out_arg_us) *out_arg_us = node->arg_us;
        free(node);
    }
    --ctx->active_waiters;
    if (ctx->stopping && ctx->active_waiters == 0) {
        pthread_cond_broadcast(&ctx->destroy_cv);
    }
    pthread_mutex_unlock(&ctx->mutex);
    return cmd;
}

/* ---------------------------------------------------------------------------
 * Dynamic X11 / XWayland ShapeInput Click-Through (zero compile-time X11 dev deps)
 * --------------------------------------------------------------------------- */
typedef unsigned long LtXWindow;
typedef unsigned long LtXAtom;
typedef unsigned long LtXPixmap;
typedef int (*LtXErrorHandler)(void*, void*);

typedef struct X11Api {
    void* lib_x11;
    void* lib_xext;
    void* (*XOpenDisplay)(const char*);
    int (*XCloseDisplay)(void*);
    LtXWindow (*XDefaultRootWindow)(void*);
    LtXErrorHandler (*XSetErrorHandler)(LtXErrorHandler);
    int (*XSync)(void*, int);
    int (*XFlush)(void*);
    LtXAtom (*XInternAtom)(void*, const char*, int);
    int (*XGetWindowProperty)(
        void*, LtXWindow, LtXAtom, long, long, int, LtXAtom,
        LtXAtom*, int*, unsigned long*, unsigned long*, unsigned char**);
    int (*XQueryTree)(void*, LtXWindow, LtXWindow*, LtXWindow*, LtXWindow**, unsigned int*);
    int (*XFetchName)(void*, LtXWindow, char**);
    int (*XFree)(void*);
    void (*XShapeCombineRectangles)(void*, LtXWindow, int, int, int, void*, int, int, int);
    void (*XShapeCombineMask)(void*, LtXWindow, int, int, int, LtXPixmap, int);
} X11Api;

static int silent_x11_error(void* dpy, void* err) {
    (void)dpy; (void)err;
    return 0;
}

static int window_matches_title(const X11Api* api, void* dpy, LtXWindow win, LtXAtom net_wm_name, LtXAtom utf8_str, const char* target) {
    LtXAtom actual_type = 0;
    int actual_fmt = 0;
    unsigned long nitems = 0;
    unsigned long bytes_after = 0;
    unsigned char* prop = NULL;
    if (net_wm_name && utf8_str &&
        api->XGetWindowProperty(dpy, win, net_wm_name, 0, 256, 0, utf8_str,
                                &actual_type, &actual_fmt, &nitems, &bytes_after, &prop) == 0 && prop) {
        int matched = (nitems > 0 && strcmp((const char*)prop, target) == 0);
        api->XFree(prop);
        if (matched) return 1;
    }
    char* legacy = NULL;
    if (api->XFetchName(dpy, win, &legacy) && legacy) {
        int matched = (strcmp(legacy, target) == 0);
        api->XFree(legacy);
        if (matched) return 1;
    }
    return 0;
}

static LtXWindow find_window_recursive(
    const X11Api* api, void* dpy, LtXWindow parent,
    LtXAtom net_wm_name, LtXAtom utf8_str, const char* target, int depth
) {
    if (depth > 4) return 0;
    LtXWindow root = 0;
    LtXWindow par = 0;
    LtXWindow* children = NULL;
    unsigned int nchildren = 0;
    if (!api->XQueryTree(dpy, parent, &root, &par, &children, &nchildren) || !children) {
        return 0;
    }
    LtXWindow found = 0;
    for (unsigned int i = 0; i < nchildren; ++i) {
        if (window_matches_title(api, dpy, children[i], net_wm_name, utf8_str, target)) {
            found = children[i];
            break;
        }
    }
    if (!found && depth < 4) {
        for (unsigned int i = 0; i < nchildren; ++i) {
            found = find_window_recursive(api, dpy, children[i], net_wm_name, utf8_str, target, depth + 1);
            if (found) break;
        }
    }
    api->XFree(children);
    return found;
}

int lt_linux_set_x11_click_through(const char* window_title_utf8, int locked) {
    if (!window_title_utf8 || window_title_utf8[0] == '\0') return 0;
    X11Api api;
    memset(&api, 0, sizeof(api));
    api.lib_x11 = dlopen("libX11.so.6", RTLD_LAZY | RTLD_LOCAL);
    api.lib_xext = dlopen("libXext.so.6", RTLD_LAZY | RTLD_LOCAL);
    if (!api.lib_x11 || !api.lib_xext) {
        if (api.lib_xext) dlclose(api.lib_xext);
        if (api.lib_x11) dlclose(api.lib_x11);
        return 0;
    }

    api.XOpenDisplay = (void* (*)(const char*))dlsym(api.lib_x11, "XOpenDisplay");
    api.XCloseDisplay = (int (*)(void*))dlsym(api.lib_x11, "XCloseDisplay");
    api.XDefaultRootWindow = (LtXWindow (*)(void*))dlsym(api.lib_x11, "XDefaultRootWindow");
    api.XSetErrorHandler = (LtXErrorHandler (*)(LtXErrorHandler))dlsym(api.lib_x11, "XSetErrorHandler");
    api.XSync = (int (*)(void*, int))dlsym(api.lib_x11, "XSync");
    api.XFlush = (int (*)(void*))dlsym(api.lib_x11, "XFlush");
    api.XInternAtom = (LtXAtom (*)(void*, const char*, int))dlsym(api.lib_x11, "XInternAtom");
    api.XGetWindowProperty = (int (*)(void*, LtXWindow, LtXAtom, long, long, int, LtXAtom, LtXAtom*, int*, unsigned long*, unsigned long*, unsigned char**))dlsym(api.lib_x11, "XGetWindowProperty");
    api.XQueryTree = (int (*)(void*, LtXWindow, LtXWindow*, LtXWindow*, LtXWindow**, unsigned int*))dlsym(api.lib_x11, "XQueryTree");
    api.XFetchName = (int (*)(void*, LtXWindow, char**))dlsym(api.lib_x11, "XFetchName");
    api.XFree = (int (*)(void*))dlsym(api.lib_x11, "XFree");
    api.XShapeCombineRectangles = (void (*)(void*, LtXWindow, int, int, int, void*, int, int, int))dlsym(api.lib_xext, "XShapeCombineRectangles");
    api.XShapeCombineMask = (void (*)(void*, LtXWindow, int, int, int, LtXPixmap, int))dlsym(api.lib_xext, "XShapeCombineMask");

    if (!api.XOpenDisplay || !api.XCloseDisplay || !api.XDefaultRootWindow || !api.XSetErrorHandler ||
        !api.XSync || !api.XFlush || !api.XInternAtom || !api.XGetWindowProperty || !api.XQueryTree ||
        !api.XFetchName || !api.XFree || !api.XShapeCombineRectangles || !api.XShapeCombineMask) {
        dlclose(api.lib_xext);
        dlclose(api.lib_x11);
        return 0;
    }

    void* dpy = api.XOpenDisplay(NULL);
    if (!dpy) {
        dlclose(api.lib_xext);
        dlclose(api.lib_x11);
        return 0;
    }

    LtXErrorHandler prev_handler = api.XSetErrorHandler(silent_x11_error);
    LtXWindow root = api.XDefaultRootWindow(dpy);
    LtXAtom net_client_list = api.XInternAtom(dpy, "_NET_CLIENT_LIST", 1);
    LtXAtom net_wm_name = api.XInternAtom(dpy, "_NET_WM_NAME", 1);
    LtXAtom utf8_str = api.XInternAtom(dpy, "UTF8_STRING", 1);

    LtXWindow target = 0;
    if (net_client_list) {
        LtXAtom actual_type = 0;
        int actual_fmt = 0;
        unsigned long nitems = 0;
        unsigned long bytes_after = 0;
        unsigned char* prop = NULL;
        if (api.XGetWindowProperty(dpy, root, net_client_list, 0, 1024, 0, 33 /* XA_WINDOW */,
                                   &actual_type, &actual_fmt, &nitems, &bytes_after, &prop) == 0 && prop) {
            LtXWindow* wins = (LtXWindow*)prop;
            for (unsigned long i = 0; i < nitems; ++i) {
                if (window_matches_title(&api, dpy, wins[i], net_wm_name, utf8_str, window_title_utf8)) {
                    target = wins[i];
                    break;
                }
            }
            api.XFree(prop);
        }
    }
    if (!target) {
        target = find_window_recursive(&api, dpy, root, net_wm_name, utf8_str, window_title_utf8, 0);
    }

    int applied = 0;
    if (target) {
        if (locked) {
            api.XShapeCombineRectangles(dpy, target, 2 /* ShapeInput */, 0, 0, NULL, 0, 0 /* ShapeSet */, 0);
        } else {
            api.XShapeCombineMask(dpy, target, 2 /* ShapeInput */, 0, 0, 0 /* None */, 0 /* ShapeSet */);
        }
        api.XFlush(dpy);
        applied = 1;
    }
    api.XSync(dpy, 0);
    api.XSetErrorHandler(prev_handler);
    api.XCloseDisplay(dpy);
    dlclose(api.lib_xext);
    dlclose(api.lib_x11);
    return applied;
}

/* ---------------------------------------------------------------------------
 * Dynamic X11 / XWayland _NET_WM_MOVERESIZE native window drag handoff
 * Lets GNOME Mutter / KDE KWin / XFCE handle snapping & maximized restore natively.
 * --------------------------------------------------------------------------- */
typedef struct LtXClientMessageEvent {
    int type;
    unsigned long serial;
    int send_event;
    void* display;
    LtXWindow window;
    LtXAtom message_type;
    int format;
    union {
        char b[20];
        short s[10];
        long l[5];
    } data;
} LtXClientMessageEvent;

int lt_linux_x11_start_move(const char* window_title_utf8, int root_x, int root_y) {
    if (!window_title_utf8 || window_title_utf8[0] == '\0') return 0;

    void* lib_x11 = dlopen("libX11.so.6", RTLD_LAZY | RTLD_LOCAL);
    if (!lib_x11) return 0;

    X11Api api;
    memset(&api, 0, sizeof(api));
    api.lib_x11 = lib_x11;
    api.XOpenDisplay = (void* (*)(const char*))dlsym(lib_x11, "XOpenDisplay");
    api.XCloseDisplay = (int (*)(void*))dlsym(lib_x11, "XCloseDisplay");
    api.XDefaultRootWindow = (LtXWindow (*)(void*))dlsym(lib_x11, "XDefaultRootWindow");
    api.XSetErrorHandler = (LtXErrorHandler (*)(LtXErrorHandler))dlsym(lib_x11, "XSetErrorHandler");
    api.XSync = (int (*)(void*, int))dlsym(lib_x11, "XSync");
    api.XFlush = (int (*)(void*))dlsym(lib_x11, "XFlush");
    api.XInternAtom = (LtXAtom (*)(void*, const char*, int))dlsym(lib_x11, "XInternAtom");
    api.XGetWindowProperty = (int (*)(void*, LtXWindow, LtXAtom, long, long, int, LtXAtom, LtXAtom*, int*, unsigned long*, unsigned long*, unsigned char**))dlsym(lib_x11, "XGetWindowProperty");
    api.XQueryTree = (int (*)(void*, LtXWindow, LtXWindow*, LtXWindow*, LtXWindow**, unsigned int*))dlsym(lib_x11, "XQueryTree");
    api.XFetchName = (int (*)(void*, LtXWindow, char**))dlsym(lib_x11, "XFetchName");
    api.XFree = (int (*)(void*))dlsym(lib_x11, "XFree");
    int (*fn_ungrab_pointer)(void*, unsigned long) = (int (*)(void*, unsigned long))dlsym(lib_x11, "XUngrabPointer");
    int (*fn_send_event)(void*, LtXWindow, int, long, void*) = (int (*)(void*, LtXWindow, int, long, void*))dlsym(lib_x11, "XSendEvent");

    if (!api.XOpenDisplay || !api.XCloseDisplay || !api.XDefaultRootWindow || !api.XSetErrorHandler ||
        !api.XSync || !api.XFlush || !api.XInternAtom || !api.XGetWindowProperty || !api.XQueryTree ||
        !api.XFetchName || !api.XFree || !fn_ungrab_pointer || !fn_send_event) {
        dlclose(lib_x11);
        return 0;
    }

    void* dpy = api.XOpenDisplay(NULL);
    if (!dpy) {
        dlclose(lib_x11);
        return 0;
    }

    LtXErrorHandler prev_handler = api.XSetErrorHandler(silent_x11_error);
    LtXWindow root = api.XDefaultRootWindow(dpy);
    LtXAtom net_client_list = api.XInternAtom(dpy, "_NET_CLIENT_LIST", 1);
    LtXAtom net_wm_name = api.XInternAtom(dpy, "_NET_WM_NAME", 1);
    LtXAtom utf8_str = api.XInternAtom(dpy, "UTF8_STRING", 1);
    LtXAtom net_wm_moveresize = api.XInternAtom(dpy, "_NET_WM_MOVERESIZE", 0);

    LtXWindow target = 0;
    if (net_client_list) {
        LtXAtom actual_type = 0;
        int actual_fmt = 0;
        unsigned long nitems = 0;
        unsigned long bytes_after = 0;
        unsigned char* prop = NULL;
        if (api.XGetWindowProperty(dpy, root, net_client_list, 0, 1024, 0, 33 /* XA_WINDOW */,
                                   &actual_type, &actual_fmt, &nitems, &bytes_after, &prop) == 0 && prop) {
            LtXWindow* wins = (LtXWindow*)prop;
            for (unsigned long i = 0; i < nitems; ++i) {
                if (window_matches_title(&api, dpy, wins[i], net_wm_name, utf8_str, window_title_utf8)) {
                    target = wins[i];
                    break;
                }
            }
            api.XFree(prop);
        }
    }
    if (!target) {
        target = find_window_recursive(&api, dpy, root, net_wm_name, utf8_str, window_title_utf8, 0);
    }

    int sent = 0;
    if (target && net_wm_moveresize) {
        fn_ungrab_pointer(dpy, 0UL /* CurrentTime */);
        union {
            LtXClientMessageEvent xclient;
            long pad[24];
        } ev;
        memset(&ev, 0, sizeof(ev));
        ev.xclient.type = 33; /* ClientMessage */
        ev.xclient.send_event = 1;
        ev.xclient.display = dpy;
        ev.xclient.window = target;
        ev.xclient.message_type = net_wm_moveresize;
        ev.xclient.format = 32;
        ev.xclient.data.l[0] = (long)root_x;
        ev.xclient.data.l[1] = (long)root_y;
        ev.xclient.data.l[2] = 8L; /* _NET_WM_MOVERESIZE_MOVE */
        ev.xclient.data.l[3] = 1L; /* Button1 */
        ev.xclient.data.l[4] = 1L; /* source indication: normal application */
        /* SubstructureRedirectMask (1 << 20) | SubstructureNotifyMask (1 << 19) */
        fn_send_event(dpy, root, 0, (1L << 20) | (1L << 19), &ev);
        api.XFlush(dpy);
        sent = 1;
    }

    api.XSync(dpy, 0);
    api.XSetErrorHandler(prev_handler);
    api.XCloseDisplay(dpy);
    dlclose(lib_x11);
    return sent;
}
