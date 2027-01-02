#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0A00
#endif
#ifndef WINVER
#define WINVER 0x0A00
#endif
#define WIN32_LEAN_AND_MEAN
#define NOMINMAX
#include <windows.h>
#include <dwmapi.h>
#include <shellapi.h>
#include <shlobj.h>
#include <knownfolders.h>
#include <objbase.h>
#include <EventToken.h>
#include <io.h>
#include <fcntl.h>
#include <WebView2.h>

#include <algorithm>
#include <atomic>
#include <cctype>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <map>
#include <mutex>
#include <string>
#include <thread>
#include <type_traits>
#include <utility>
#include <vector>

#pragma comment(lib, "user32.lib")
#pragma comment(lib, "gdi32.lib")
#pragma comment(lib, "shell32.lib")
#pragma comment(lib, "ole32.lib")
#pragma comment(lib, "oleaut32.lib")
#pragma comment(lib, "uuid.lib")
#pragma comment(lib, "dwmapi.lib")
#pragma comment(lib, "advapi32.lib")
#pragma comment(lib, "version.lib")
#pragma comment(lib, "shlwapi.lib")

namespace {

// ---------------------------------------------------------------------------
// Self-contained COM smart pointer & event callback helpers (no WRL/WinRT dep)
// ---------------------------------------------------------------------------
template <typename T>
class ComPtr {
public:
    ComPtr() = default;
    ComPtr(std::nullptr_t) {}
    ComPtr(T* p) : ptr_(p) {
        if (ptr_) ptr_->AddRef();
    }
    ComPtr(const ComPtr& other) : ptr_(other.ptr_) {
        if (ptr_) ptr_->AddRef();
    }
    ComPtr(ComPtr&& other) noexcept : ptr_(other.ptr_) { other.ptr_ = nullptr; }
    ~ComPtr() { Reset(); }

    ComPtr& operator=(std::nullptr_t) {
        Reset();
        return *this;
    }
    ComPtr& operator=(T* p) {
        if (ptr_ != p) {
            if (p) p->AddRef();
            if (ptr_) ptr_->Release();
            ptr_ = p;
        }
        return *this;
    }
    ComPtr& operator=(const ComPtr& other) { return operator=(other.ptr_); }
    ComPtr& operator=(ComPtr&& other) noexcept {
        if (this != &other) {
            Reset();
            ptr_ = other.ptr_;
            other.ptr_ = nullptr;
        }
        return *this;
    }

    void Reset() {
        if (ptr_) {
            T* tmp = ptr_;
            ptr_ = nullptr;
            tmp->Release();
        }
    }
    void Attach(T* p) {
        if (ptr_) ptr_->Release();
        ptr_ = p;
    }
    T* Get() const { return ptr_; }
    T* operator->() const { return ptr_; }
    T** ReleaseAndGetAddressOf() {
        Reset();
        return &ptr_;
    }
    explicit operator bool() const { return ptr_ != nullptr; }

    template <typename U>
    HRESULT As(ComPtr<U>* out) const {
        if (!out) return E_POINTER;
        out->Reset();
        if (!ptr_) return E_POINTER;
        return ptr_->QueryInterface(__uuidof(U), reinterpret_cast<void**>(out->ReleaseAndGetAddressOf()));
    }

private:
    T* ptr_ = nullptr;
};

template <typename Interface, typename Arg1, typename Arg2, typename Fn>
class ComCallback2 final : public Interface {
public:
    explicit ComCallback2(Fn fn) : refCount_(1), fn_(std::move(fn)) {}

    HRESULT STDMETHODCALLTYPE QueryInterface(REFIID riid, void** ppv) override {
        if (!ppv) return E_POINTER;
        if (IsEqualIID(riid, IID_IUnknown) || IsEqualIID(riid, __uuidof(Interface))) {
            *ppv = static_cast<Interface*>(this);
            AddRef();
            return S_OK;
        }
        *ppv = nullptr;
        return E_NOINTERFACE;
    }

    ULONG STDMETHODCALLTYPE AddRef() override {
        return static_cast<ULONG>(refCount_.fetch_add(1, std::memory_order_relaxed) + 1);
    }

    ULONG STDMETHODCALLTYPE Release() override {
        ULONG rc = static_cast<ULONG>(refCount_.fetch_sub(1, std::memory_order_acq_rel) - 1);
        if (rc == 0) delete this;
        return rc;
    }

    HRESULT STDMETHODCALLTYPE Invoke(Arg1 a1, Arg2 a2) override {
        return fn_(a1, a2);
    }

private:
    ~ComCallback2() = default;
    std::atomic<LONG> refCount_;
    Fn fn_;
};

template <typename Interface, typename Arg1, typename Arg2, typename Fn>
ComPtr<Interface> MakeCallback2(Fn&& fn) {
    ComPtr<Interface> ptr;
    ptr.Attach(new ComCallback2<Interface, Arg1, Arg2, std::decay_t<Fn>>(std::forward<Fn>(fn)));
    return ptr;
}

// ---------------------------------------------------------------------------
// Minimal RFC 8259 UTF-8 JSON parser & serializer
// ---------------------------------------------------------------------------
struct JsonValue {
    enum Type { Null, Bool, Number, String, Object, Array } type = Null;
    bool boolVal = false;
    double numVal = 0.0;
    std::string strVal;
    std::map<std::string, JsonValue> objVal;
    std::vector<JsonValue> arrVal;

    const JsonValue* get(const std::string& key) const {
        if (type != Object) return nullptr;
        auto it = objVal.find(key);
        return it == objVal.end() ? nullptr : &it->second;
    }

    std::string asString(const std::string& fallback = "") const {
        return type == String ? strVal : fallback;
    }

    bool asBool(bool fallback = false) const {
        return type == Bool ? boolVal : fallback;
    }
};

void AppendUtf8(std::string& out, uint32_t cp) {
    if (cp <= 0x7F) {
        out.push_back(static_cast<char>(cp));
    } else if (cp <= 0x7FF) {
        out.push_back(static_cast<char>(0xC0 | (cp >> 6)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0xFFFF) {
        out.push_back(static_cast<char>(0xE0 | (cp >> 12)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0x10FFFF) {
        out.push_back(static_cast<char>(0xF0 | (cp >> 18)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 12) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    }
}

struct JsonParser {
    const char* p;
    const char* end;

    void skipWs() {
        while (p < end && (*p == ' ' || *p == '\t' || *p == '\r' || *p == '\n')) ++p;
    }

    bool parseHex4(uint32_t& out) {
        if (end - p < 4) return false;
        out = 0;
        for (int i = 0; i < 4; ++i) {
            char c = *p++;
            out <<= 4;
            if (c >= '0' && c <= '9') out |= static_cast<uint32_t>(c - '0');
            else if (c >= 'a' && c <= 'f') out |= static_cast<uint32_t>(c - 'a' + 10);
            else if (c >= 'A' && c <= 'F') out |= static_cast<uint32_t>(c - 'A' + 10);
            else return false;
        }
        return true;
    }

    bool parseString(std::string& out) {
        if (p >= end || *p != '"') return false;
        ++p;
        out.clear();
        while (p < end) {
            char c = *p++;
            if (c == '"') return true;
            if (c == '\\') {
                if (p >= end) return false;
                char esc = *p++;
                switch (esc) {
                    case '"': out.push_back('"'); break;
                    case '\\': out.push_back('\\'); break;
                    case '/': out.push_back('/'); break;
                    case 'b': out.push_back('\b'); break;
                    case 'f': out.push_back('\f'); break;
                    case 'n': out.push_back('\n'); break;
                    case 'r': out.push_back('\r'); break;
                    case 't': out.push_back('\t'); break;
                    case 'u': {
                        uint32_t hi = 0;
                        if (!parseHex4(hi)) return false;
                        if (hi >= 0xD800 && hi <= 0xDBFF) {
                            if (end - p >= 2 && p[0] == '\\' && p[1] == 'u') {
                                p += 2;
                                uint32_t lo = 0;
                                if (!parseHex4(lo)) return false;
                                if (lo >= 0xDC00 && lo <= 0xDFFF) {
                                    uint32_t cp = 0x10000 + (((hi - 0xD800) << 10) | (lo - 0xDC00));
                                    AppendUtf8(out, cp);
                                    break;
                                }
                            }
                            AppendUtf8(out, 0xFFFD);
                        } else {
                            AppendUtf8(out, hi);
                        }
                        break;
                    }
                    default: return false;
                }
            } else {
                out.push_back(c);
            }
        }
        return false;
    }

    bool parseValue(JsonValue& out, int depth = 0) {
        if (depth > 32) return false;
        skipWs();
        if (p >= end) return false;
        char c = *p;
        if (c == '"') {
            out.type = JsonValue::String;
            return parseString(out.strVal);
        }
        if (c == '{') {
            out.type = JsonValue::Object;
            ++p;
            skipWs();
            if (p < end && *p == '}') { ++p; return true; }
            while (p < end) {
                skipWs();
                std::string k;
                if (!parseString(k)) return false;
                skipWs();
                if (p >= end || *p != ':') return false;
                ++p;
                JsonValue v;
                if (!parseValue(v, depth + 1)) return false;
                out.objVal[std::move(k)] = std::move(v);
                skipWs();
                if (p >= end) return false;
                if (*p == '}') { ++p; return true; }
                if (*p != ',') return false;
                ++p;
            }
            return false;
        }
        if (c == '[') {
            out.type = JsonValue::Array;
            ++p;
            skipWs();
            if (p < end && *p == ']') { ++p; return true; }
            while (p < end) {
                JsonValue v;
                if (!parseValue(v, depth + 1)) return false;
                out.arrVal.push_back(std::move(v));
                skipWs();
                if (p >= end) return false;
                if (*p == ']') { ++p; return true; }
                if (*p != ',') return false;
                ++p;
            }
            return false;
        }
        if (end - p >= 4 && std::memcmp(p, "true", 4) == 0) {
            p += 4; out.type = JsonValue::Bool; out.boolVal = true; return true;
        }
        if (end - p >= 5 && std::memcmp(p, "false", 5) == 0) {
            p += 5; out.type = JsonValue::Bool; out.boolVal = false; return true;
        }
        if (end - p >= 4 && std::memcmp(p, "null", 4) == 0) {
            p += 4; out.type = JsonValue::Null; return true;
        }
        char* numEnd = nullptr;
        std::string tmp(p, static_cast<size_t>(end - p));
        double d = std::strtod(tmp.c_str(), &numEnd);
        if (numEnd == tmp.c_str()) return false;
        p += (numEnd - tmp.c_str());
        out.type = JsonValue::Number;
        out.numVal = d;
        return true;
    }
};

bool ParseJson(const std::string& input, JsonValue& out) {
    JsonParser parser{input.data(), input.data() + input.size()};
    if (!parser.parseValue(out)) return false;
    parser.skipWs();
    return parser.p == parser.end;
}

std::string EscapeJsonString(const std::string& s) {
    std::string out;
    out.reserve(s.size() + 8);
    for (unsigned char c : s) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[8];
                    std::snprintf(buf, sizeof(buf), "\\u%04x", c);
                    out += buf;
                } else {
                    out.push_back(static_cast<char>(c));
                }
        }
    }
    return out;
}

std::mutex gStdoutMutex;
void EmitJsonLine(const std::string& json) {
    std::lock_guard<std::mutex> lk(gStdoutMutex);
    std::fwrite(json.data(), 1, json.size(), stdout);
    std::fputc('\n', stdout);
    std::fflush(stdout);
}

void EmitSimpleEvent(const char* type) {
    EmitJsonLine(std::string("{\"type\":\"") + type + "\"}");
}

void EmitUrlEvent(const char* type, const std::string& url) {
    EmitJsonLine(std::string("{\"type\":\"") + type + "\",\"url\":\"" + EscapeJsonString(url) + "\"}");
}

// ---------------------------------------------------------------------------
// UTF-8 / UTF-16 & URL Helpers
// ---------------------------------------------------------------------------
std::wstring Utf8ToWide(const std::string& s) {
    if (s.empty()) return L"";
    int n = MultiByteToWideChar(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0);
    if (n <= 0) return L"";
    std::wstring out(static_cast<size_t>(n), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), out.data(), n);
    return out;
}

std::string WideToUtf8(const std::wstring& s) {
    if (s.empty()) return "";
    int n = WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0, nullptr, nullptr);
    if (n <= 0) return "";
    std::string out(static_cast<size_t>(n), '\0');
    WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), out.data(), n, nullptr, nullptr);
    return out;
}

std::string ToLowerAscii(std::string s) {
    std::transform(s.begin(), s.end(), s.begin(), [](unsigned char c) {
        return static_cast<char>(std::tolower(c));
    });
    return s;
}

bool StartsWithI(const std::string& s, const char* prefix) {
    size_t len = std::strlen(prefix);
    if (s.size() < len) return false;
    for (size_t i = 0; i < len; ++i) {
        if (std::tolower(static_cast<unsigned char>(s[i])) != std::tolower(static_cast<unsigned char>(prefix[i]))) {
            return false;
        }
    }
    return true;
}

bool IsSourceScheme(const std::string& url) {
    return StartsWithI(url, "legado://") || StartsWithI(url, "yuedu://");
}

bool IsHttpUrl(const std::string& url) {
    return StartsWithI(url, "http://") || StartsWithI(url, "https://");
}

bool IsJsonUrl(const std::string& url) {
    if (!IsHttpUrl(url)) return false;
    std::string lower = ToLowerAscii(url);
    auto q = lower.find('?');
    if (q != std::string::npos) lower.resize(q);
    auto h = lower.find('#');
    if (h != std::string::npos) lower.resize(h);
    return lower.size() >= 5 && lower.compare(lower.size() - 5, 5, ".json") == 0;
}

bool IsSystemDarkMode() {
    DWORD val = 1;
    DWORD sz = sizeof(val);
    LONG rc = RegGetValueW(
        HKEY_CURRENT_USER,
        L"Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
        L"AppsUseLightTheme",
        RRF_RT_REG_DWORD,
        nullptr,
        &val,
        &sz);
    return rc == ERROR_SUCCESS && val == 0;
}

std::wstring ResolveUserDataFolder(const std::wstring& fallbackParent) {
    PWSTR localAppData = nullptr;
    std::wstring base;
    if (SUCCEEDED(SHGetKnownFolderPath(FOLDERID_LocalAppData, 0, nullptr, &localAppData)) && localAppData) {
        base = localAppData;
        CoTaskMemFree(localAppData);
        base += L"\\ListenTime\\Cache\\webview2-data";
    } else {
        base = fallbackParent + L"\\webview2-data";
    }
    // Ensure parent directories exist best-effort.
    SHCreateDirectoryExW(nullptr, base.c_str(), nullptr);
    return base;
}

std::string ReadWholeFileUtf8(const std::wstring& path) {
    HANDLE h = CreateFileW(path.c_str(), GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_DELETE, nullptr, OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, nullptr);
    if (h == INVALID_HANDLE_VALUE) return "";
    LARGE_INTEGER sz{};
    if (!GetFileSizeEx(h, &sz) || sz.QuadPart <= 0 || sz.QuadPart > 64 * 1024 * 1024) {
        CloseHandle(h);
        return "";
    }
    std::string data(static_cast<size_t>(sz.QuadPart), '\0');
    DWORD total = 0;
    while (total < static_cast<DWORD>(data.size())) {
        DWORD read = 0;
        if (!ReadFile(h, data.data() + total, static_cast<DWORD>(data.size()) - total, &read, nullptr) || read == 0) {
            break;
        }
        total += read;
    }
    CloseHandle(h);
    data.resize(total);
    return data;
}

// ---------------------------------------------------------------------------
// App State & Messages
// ---------------------------------------------------------------------------
constexpr UINT WM_APP_TOAST = WM_APP + 1;
constexpr UINT WM_APP_FAVORITE = WM_APP + 2;
constexpr UINT WM_APP_CLOSE = WM_APP + 3;
constexpr UINT_PTR TIMER_TOAST_HIDE = 1;
constexpr UINT_PTR TIMER_PROGRESS_PULSE = 2;

constexpr int IDC_BACK = 101;
constexpr int IDC_FORWARD = 102;
constexpr int IDC_RELOAD = 103;
constexpr int IDC_FAVORITE = 104;
constexpr int IDC_BROWSER = 105;

struct ToastMessage {
    std::wstring text;
    bool isError = false;
    bool sticky = false;
};

struct AppState {
    HWND hwnd = nullptr;
    HWND btnBack = nullptr;
    HWND btnForward = nullptr;
    HWND btnReload = nullptr;
    HWND btnFavorite = nullptr;
    HWND btnBrowser = nullptr;
    HFONT fontTitle = nullptr;
    HFONT fontSub = nullptr;
    HFONT fontBtn = nullptr;
    HFONT fontToast = nullptr;

    bool darkMode = false;
    int dpi = 96;

    std::string initialTitle;
    std::string initialUrl;
    std::string initialHtml;
    std::string baseUrl;
    std::string injectJs;
    std::string userAgent;
    std::vector<std::pair<std::string, std::string>> headers;
    bool enableJs = true;
    bool favorite = false;
    bool canFavorite = true;
    bool recordedRead = false;
    bool isLoading = false;
    int progressStep = 0;

    std::string lblBack = "Back";
    std::string lblForward = "Forward";
    std::string lblRefresh = "Refresh";
    std::string lblFavorite = "Favorite";
    std::string lblUnstar = "Unstar";
    std::string lblOpenBrowser = "Open in browser";
    std::string lblLoadFailed = "Failed to load page";

    std::wstring displayTitle;
    std::wstring displayUrl;
    std::wstring toastText;
    bool toastVisible = false;
    bool toastError = false;
    std::wstring userDataFolder;

    ComPtr<ICoreWebView2Controller> controller;
    ComPtr<ICoreWebView2> webView;
    ComPtr<ICoreWebView2Environment> environment;
};

AppState* gApp = nullptr;

int S(int px) {
    return MulDiv(px, gApp ? gApp->dpi : 96, 96);
}

void UpdateNavButtons() {
    if (!gApp) return;
    BOOL canBack = FALSE, canFwd = FALSE;
    if (gApp->webView) {
        gApp->webView->get_CanGoBack(&canBack);
        gApp->webView->get_CanGoForward(&canFwd);
    }
    if (gApp->btnBack) EnableWindow(gApp->btnBack, canBack);
    if (gApp->btnForward) EnableWindow(gApp->btnForward, canFwd);
    if (gApp->btnFavorite) {
        SetWindowTextW(gApp->btnFavorite, gApp->favorite ? L"\u2605" : L"\u2606");
    }
    bool hasHttp = IsHttpUrl(WideToUtf8(gApp->displayUrl)) || IsHttpUrl(gApp->initialUrl);
    if (gApp->btnBrowser) EnableWindow(gApp->btnBrowser, hasHttp);
    if (gApp->hwnd) {
        RECT r{};
        GetClientRect(gApp->hwnd, &r);
        r.bottom = S(50);
        InvalidateRect(gApp->hwnd, &r, TRUE);
    }
}

void ShowToast(const std::wstring& msg, bool isError, bool sticky) {
    if (!gApp || !gApp->hwnd) return;
    KillTimer(gApp->hwnd, TIMER_TOAST_HIDE);
    if (msg.empty()) {
        gApp->toastVisible = false;
        gApp->toastText.clear();
    } else {
        gApp->toastText = msg;
        gApp->toastError = isError;
        gApp->toastVisible = true;
        if (!sticky) {
            SetTimer(gApp->hwnd, TIMER_TOAST_HIDE, 3200, nullptr);
        }
    }
    RECT rc{};
    GetClientRect(gApp->hwnd, &rc);
    if (gApp->controller) {
        int topH = S(48);
        int bottomH = gApp->toastVisible ? S(38) : 0;
        RECT bounds{0, topH, rc.right, std::max(topH, static_cast<int>(rc.bottom) - bottomH)};
        gApp->controller->put_Bounds(bounds);
    }
    InvalidateRect(gApp->hwnd, nullptr, TRUE);
}

void LayoutControls() {
    if (!gApp || !gApp->hwnd) return;
    RECT rc{};
    GetClientRect(gApp->hwnd, &rc);
    int w = rc.right - rc.left;
    int h = rc.bottom - rc.top;
    int padX = S(10);
    int btnW = S(32);
    int btnH = S(30);
    int btnY = S(8);
    int gap = S(4);

    if (gApp->btnBack) MoveWindow(gApp->btnBack, padX, btnY, btnW, btnH, TRUE);
    if (gApp->btnForward) MoveWindow(gApp->btnForward, padX + (btnW + gap), btnY, btnW, btnH, TRUE);
    if (gApp->btnReload) MoveWindow(gApp->btnReload, padX + 2 * (btnW + gap), btnY, btnW, btnH, TRUE);

    int rightX = w - padX - btnW;
    if (gApp->btnBrowser) MoveWindow(gApp->btnBrowser, rightX, btnY, btnW, btnH, TRUE);
    if (gApp->btnFavorite) {
        rightX -= (btnW + gap);
        MoveWindow(gApp->btnFavorite, rightX, btnY, btnW, btnH, TRUE);
    }

    int topH = S(48);
    int bottomH = gApp->toastVisible ? S(38) : 0;
    if (gApp->controller) {
        RECT bounds{0, topH, w, std::max(topH, h - bottomH)};
        gApp->controller->put_Bounds(bounds);
    }
    InvalidateRect(gApp->hwnd, nullptr, TRUE);
}

void LoadInitialContent() {
    if (!gApp || !gApp->webView) return;
    if (!gApp->initialHtml.empty()) {
        gApp->webView->NavigateToString(Utf8ToWide(gApp->initialHtml).c_str());
        return;
    }
    if (!IsHttpUrl(gApp->initialUrl)) {
        ShowToast(Utf8ToWide(gApp->lblLoadFailed), true, true);
        return;
    }
    std::wstring wUrl = Utf8ToWide(gApp->initialUrl);
    if (!gApp->headers.empty() && gApp->environment) {
        ComPtr<ICoreWebView2Environment2> env2;
        ComPtr<ICoreWebView2_2> wv2;
        if (SUCCEEDED(gApp->environment.As(&env2)) && SUCCEEDED(gApp->webView.As(&wv2))) {
            std::wstring hdrBlock;
            for (const auto& kv : gApp->headers) {
                hdrBlock += Utf8ToWide(kv.first) + L": " + Utf8ToWide(kv.second) + L"\r\n";
            }
            ComPtr<ICoreWebView2WebResourceRequest> req;
            if (SUCCEEDED(env2->CreateWebResourceRequest(wUrl.c_str(), L"GET", nullptr, hdrBlock.c_str(), req.ReleaseAndGetAddressOf())) && req) {
                wv2->NavigateWithWebResourceRequest(req.Get());
                return;
            }
        }
    }
    gApp->webView->Navigate(wUrl.c_str());
}

void InitializeWebView2() {
    if (!gApp || !gApp->hwnd) return;
    HRESULT hr = CreateCoreWebView2EnvironmentWithOptions(
        nullptr,
        gApp->userDataFolder.c_str(),
        nullptr,
        MakeCallback2<ICoreWebView2CreateCoreWebView2EnvironmentCompletedHandler, HRESULT, ICoreWebView2Environment*>(
            [](HRESULT envResult, ICoreWebView2Environment* env) -> HRESULT {
                if (FAILED(envResult) || !env) {
                    EmitSimpleEvent("unavailable");
                    PostQuitMessage(10);
                    return S_OK;
                }
                gApp->environment = env;
                return env->CreateCoreWebView2Controller(
                    gApp->hwnd,
                    MakeCallback2<ICoreWebView2CreateCoreWebView2ControllerCompletedHandler, HRESULT, ICoreWebView2Controller*>(
                        [](HRESULT ctrlResult, ICoreWebView2Controller* controller) -> HRESULT {
                            if (FAILED(ctrlResult) || !controller) {
                                EmitSimpleEvent("unavailable");
                                PostQuitMessage(10);
                                return S_OK;
                            }
                            gApp->controller = controller;
                            controller->get_CoreWebView2(gApp->webView.ReleaseAndGetAddressOf());
                            if (!gApp->webView) {
                                EmitSimpleEvent("unavailable");
                                PostQuitMessage(10);
                                return S_OK;
                            }

                            ComPtr<ICoreWebView2Settings> settings;
                            if (SUCCEEDED(gApp->webView->get_Settings(settings.ReleaseAndGetAddressOf())) && settings) {
                                settings->put_IsScriptEnabled(gApp->enableJs ? TRUE : FALSE);
                                settings->put_AreDefaultScriptDialogsEnabled(TRUE);
                                ComPtr<ICoreWebView2Settings2> settings2;
                                if (!gApp->userAgent.empty() && SUCCEEDED(settings.As(&settings2)) && settings2) {
                                    settings2->put_UserAgent(Utf8ToWide(gApp->userAgent).c_str());
                                }
                            }

                            // Intercept legado:// & yuedu:// clicks and window.open calls.
                            const wchar_t* bridgeJs =
                                L"(function(){"
                                L"function isImp(u){if(!u)return false;var l=String(u).trim().toLowerCase();"
                                L"return l.indexOf('legado://')===0||l.indexOf('yuedu://')===0;}"
                                L"var origOpen=window.open;"
                                L"window.open=function(u){if(isImp(u)){try{window.chrome.webview.postMessage(JSON.stringify({type:'import',url:String(u)}));}catch(e){}return null;}"
                                L"if(u){location.href=u;return null;}return origOpen?origOpen.apply(this,arguments):null;};"
                                L"document.addEventListener('click',function(ev){"
                                L"var a=ev.target&&ev.target.closest?ev.target.closest('a[href]'):null;"
                                L"if(!a)return;var href=a.getAttribute('href')||'';"
                                L"if(isImp(href)){ev.preventDefault();try{window.chrome.webview.postMessage(JSON.stringify({type:'import',url:href}));}catch(e){}}"
                                L"},true);"
                                L"})();";
                            gApp->webView->AddScriptToExecuteOnDocumentCreated(bridgeJs, nullptr);

                            EventRegistrationToken tok{};
                            gApp->webView->add_WebMessageReceived(
                                MakeCallback2<ICoreWebView2WebMessageReceivedEventHandler, ICoreWebView2*, ICoreWebView2WebMessageReceivedEventArgs*>(
                                    [](ICoreWebView2*, ICoreWebView2WebMessageReceivedEventArgs* args) -> HRESULT {
                                        LPWSTR raw = nullptr;
                                        if (SUCCEEDED(args->TryGetWebMessageAsString(&raw)) && raw) {
                                            std::string msg = WideToUtf8(raw);
                                            CoTaskMemFree(raw);
                                            JsonValue v;
                                            if (ParseJson(msg, v)) {
                                                auto* t = v.get("type");
                                                auto* u = v.get("url");
                                                if (t && t->asString() == "import" && u && !u->asString().empty()) {
                                                    EmitUrlEvent("import", u->asString());
                                                }
                                            }
                                        }
                                        return S_OK;
                                    }).Get(),
                                &tok);

                            gApp->webView->add_NavigationStarting(
                                MakeCallback2<ICoreWebView2NavigationStartingEventHandler, ICoreWebView2*, ICoreWebView2NavigationStartingEventArgs*>(
                                    [](ICoreWebView2*, ICoreWebView2NavigationStartingEventArgs* args) -> HRESULT {
                                        LPWSTR uriW = nullptr;
                                        std::string uri;
                                        if (SUCCEEDED(args->get_Uri(&uriW)) && uriW) {
                                            uri = WideToUtf8(uriW);
                                            CoTaskMemFree(uriW);
                                        }
                                        BOOL isUser = FALSE;
                                        args->get_IsUserInitiated(&isUser);
                                        if (IsSourceScheme(uri) || (isUser && IsJsonUrl(uri))) {
                                            EmitUrlEvent("import", uri);
                                            args->put_Cancel(TRUE);
                                            return S_OK;
                                        }
                                        if (!uri.empty() && !IsHttpUrl(uri) &&
                                            !StartsWithI(uri, "about:") && !StartsWithI(uri, "data:") && !StartsWithI(uri, "blob:")) {
                                            args->put_Cancel(TRUE);
                                            return S_OK;
                                        }
                                        gApp->isLoading = true;
                                        gApp->progressStep = 10;
                                        SetTimer(gApp->hwnd, TIMER_PROGRESS_PULSE, 80, nullptr);
                                        if (IsHttpUrl(uri)) {
                                            gApp->displayUrl = Utf8ToWide(uri);
                                        }
                                        UpdateNavButtons();
                                        return S_OK;
                                    }).Get(),
                                &tok);

                            gApp->webView->add_NewWindowRequested(
                                MakeCallback2<ICoreWebView2NewWindowRequestedEventHandler, ICoreWebView2*, ICoreWebView2NewWindowRequestedEventArgs*>(
                                    [](ICoreWebView2* sender, ICoreWebView2NewWindowRequestedEventArgs* args) -> HRESULT {
                                        args->put_Handled(TRUE);
                                        LPWSTR uriW = nullptr;
                                        if (SUCCEEDED(args->get_Uri(&uriW)) && uriW) {
                                            std::string uri = WideToUtf8(uriW);
                                            if (IsSourceScheme(uri) || IsJsonUrl(uri)) {
                                                EmitUrlEvent("import", uri);
                                            } else if (IsHttpUrl(uri)) {
                                                sender->Navigate(uriW);
                                            }
                                            CoTaskMemFree(uriW);
                                        }
                                        return S_OK;
                                    }).Get(),
                                &tok);

                            gApp->webView->add_DocumentTitleChanged(
                                MakeCallback2<ICoreWebView2DocumentTitleChangedEventHandler, ICoreWebView2*, IUnknown*>(
                                    [](ICoreWebView2* sender, IUnknown*) -> HRESULT {
                                        LPWSTR tW = nullptr;
                                        if (SUCCEEDED(sender->get_DocumentTitle(&tW)) && tW) {
                                            if (tW[0] != L'\0') {
                                                gApp->displayTitle = tW;
                                                SetWindowTextW(gApp->hwnd, tW);
                                            }
                                            CoTaskMemFree(tW);
                                            UpdateNavButtons();
                                        }
                                        return S_OK;
                                    }).Get(),
                                &tok);

                            gApp->webView->add_NavigationCompleted(
                                MakeCallback2<ICoreWebView2NavigationCompletedEventHandler, ICoreWebView2*, ICoreWebView2NavigationCompletedEventArgs*>(
                                    [](ICoreWebView2* sender, ICoreWebView2NavigationCompletedEventArgs* args) -> HRESULT {
                                        gApp->isLoading = false;
                                        KillTimer(gApp->hwnd, TIMER_PROGRESS_PULSE);
                                        BOOL ok = FALSE;
                                        args->get_IsSuccess(&ok);
                                        LPWSTR srcW = nullptr;
                                        if (SUCCEEDED(sender->get_Source(&srcW)) && srcW) {
                                            std::string src = WideToUtf8(srcW);
                                            if (IsHttpUrl(src)) gApp->displayUrl = srcW;
                                            CoTaskMemFree(srcW);
                                        }
                                        if (ok) {
                                            if (!gApp->recordedRead) {
                                                gApp->recordedRead = true;
                                                EmitSimpleEvent("read");
                                            }
                                            if (gApp->enableJs && gApp->initialHtml.empty() && !gApp->injectJs.empty()) {
                                                sender->ExecuteScript(Utf8ToWide(gApp->injectJs).c_str(), nullptr);
                                            }
                                        } else {
                                            ShowToast(Utf8ToWide(gApp->lblLoadFailed), true, false);
                                        }
                                        UpdateNavButtons();
                                        return S_OK;
                                    }).Get(),
                                &tok);

                            LayoutControls();
                            LoadInitialContent();
                            EmitSimpleEvent("ready");
                            return S_OK;
                        }).Get());
                return S_OK;
            }).Get());
    if (FAILED(hr)) {
        EmitSimpleEvent("unavailable");
        PostQuitMessage(10);
    }
}

void StartStdinThread() {
    std::thread([]() {
        std::string pending;
        char buf[4096];
        while (true) {
            size_t n = std::fread(buf, 1, sizeof(buf), stdin);
            if (n == 0) {
                if (gApp && gApp->hwnd) PostMessageW(gApp->hwnd, WM_APP_CLOSE, 0, 0);
                break;
            }
            pending.append(buf, n);
            size_t nl = 0;
            while ((nl = pending.find('\n')) != std::string::npos) {
                std::string line = pending.substr(0, nl);
                pending.erase(0, nl + 1);
                if (!line.empty() && line.back() == '\r') line.pop_back();
                if (line.empty()) continue;
                JsonValue cmd;
                if (!ParseJson(line, cmd)) continue;
                auto* tVal = cmd.get("type");
                if (!tVal) continue;
                std::string type = tVal->asString();
                if (type == "toast") {
                    auto* tm = new ToastMessage();
                    if (auto* m = cmd.get("message")) tm->text = Utf8ToWide(m->asString());
                    if (auto* e = cmd.get("isError")) tm->isError = e->asBool();
                    if (auto* s = cmd.get("sticky")) tm->sticky = s->asBool();
                    if (gApp && gApp->hwnd) PostMessageW(gApp->hwnd, WM_APP_TOAST, 0, reinterpret_cast<LPARAM>(tm));
                    else delete tm;
                } else if (type == "favorite") {
                    if (auto* v = cmd.get("value")) {
                        if (gApp && gApp->hwnd) PostMessageW(gApp->hwnd, WM_APP_FAVORITE, v->asBool() ? 1 : 0, 0);
                    }
                } else if (type == "close") {
                    if (gApp && gApp->hwnd) PostMessageW(gApp->hwnd, WM_APP_CLOSE, 0, 0);
                }
            }
        }
    }).detach();
}

LRESULT CALLBACK WndProc(HWND hwnd, UINT msg, WPARAM wp, LPARAM lp) {
    switch (msg) {
        case WM_GETMINMAXINFO: {
            auto* mmi = reinterpret_cast<MINMAXINFO*>(lp);
            mmi->ptMinTrackSize.x = S(560);
            mmi->ptMinTrackSize.y = S(420);
            return 0;
        }
        case WM_SIZE:
            LayoutControls();
            return 0;
        case WM_DPICHANGED: {
            if (gApp) {
                gApp->dpi = HIWORD(wp);
                auto* suggested = reinterpret_cast<RECT*>(lp);
                SetWindowPos(hwnd, nullptr, suggested->left, suggested->top,
                             suggested->right - suggested->left,
                             suggested->bottom - suggested->top,
                             SWP_NOZORDER | SWP_NOACTIVATE);
                LayoutControls();
            }
            return 0;
        }
        case WM_COMMAND: {
            if (!gApp) break;
            switch (LOWORD(wp)) {
                case IDC_BACK:
                    if (gApp->webView) gApp->webView->GoBack();
                    return 0;
                case IDC_FORWARD:
                    if (gApp->webView) gApp->webView->GoForward();
                    return 0;
                case IDC_RELOAD:
                    if (gApp->webView) {
                        LPWSTR srcW = nullptr;
                        std::string src;
                        if (SUCCEEDED(gApp->webView->get_Source(&srcW)) && srcW) {
                            src = WideToUtf8(srcW);
                            CoTaskMemFree(srcW);
                        }
                        if (IsHttpUrl(src)) gApp->webView->Reload();
                        else LoadInitialContent();
                    }
                    return 0;
                case IDC_FAVORITE:
                    EmitSimpleEvent("favorite");
                    return 0;
                case IDC_BROWSER: {
                    std::string u = WideToUtf8(gApp->displayUrl);
                    if (!IsHttpUrl(u)) u = gApp->initialUrl;
                    if (IsHttpUrl(u)) EmitUrlEvent("openBrowser", u);
                    return 0;
                }
            }
            break;
        }
        case WM_TIMER: {
            if (wp == TIMER_TOAST_HIDE && gApp) {
                KillTimer(hwnd, TIMER_TOAST_HIDE);
                ShowToast(L"", false, false);
                return 0;
            }
            if (wp == TIMER_PROGRESS_PULSE && gApp) {
                gApp->progressStep = std::min(92, gApp->progressStep + 6);
                RECT r{0, S(46), 32767, S(49)};
                InvalidateRect(hwnd, &r, FALSE);
                return 0;
            }
            break;
        }
        case WM_APP_TOAST: {
            auto* tm = reinterpret_cast<ToastMessage*>(lp);
            if (tm) {
                ShowToast(tm->text, tm->isError, tm->sticky);
                delete tm;
            }
            return 0;
        }
        case WM_APP_FAVORITE: {
            if (gApp) {
                gApp->favorite = (wp != 0);
                UpdateNavButtons();
            }
            return 0;
        }
        case WM_APP_CLOSE:
            DestroyWindow(hwnd);
            return 0;
        case WM_PAINT: {
            PAINTSTRUCT ps{};
            HDC hdc = BeginPaint(hwnd, &ps);
            if (gApp) {
                RECT rc{};
                GetClientRect(hwnd, &rc);
                COLORREF bg = gApp->darkMode ? RGB(24, 26, 30) : RGB(249, 250, 252);
                COLORREF sep = gApp->darkMode ? RGB(52, 56, 62) : RGB(224, 228, 234);
                COLORREF textMain = gApp->darkMode ? RGB(242, 244, 248) : RGB(24, 28, 34);
                COLORREF textSub = gApp->darkMode ? RGB(154, 162, 174) : RGB(104, 112, 124);

                HBRUSH bgBrush = CreateSolidBrush(bg);
                RECT headerRect{0, 0, rc.right, S(46)};
                FillRect(hdc, &headerRect, bgBrush);

                HBRUSH sepBrush = CreateSolidBrush(sep);
                RECT divRect{0, S(46), rc.right, S(48)};
                FillRect(hdc, &divRect, sepBrush);
                DeleteObject(sepBrush);

                if (gApp->isLoading) {
                    HBRUSH accBrush = CreateSolidBrush(RGB(47, 122, 103));
                    int fillW = static_cast<int>((static_cast<long long>(rc.right) * gApp->progressStep) / 100);
                    RECT pRect{0, S(45), std::max(S(16), fillW), S(48)};
                    FillRect(hdc, &pRect, accBrush);
                    DeleteObject(accBrush);
                }

                SetBkMode(hdc, TRANSPARENT);
                int leftX = S(124);
                int rightMargin = gApp->canFavorite ? S(92) : S(52);
                int textRight = std::max(leftX + S(40), static_cast<int>(rc.right) - rightMargin);

                HGDIOBJ oldFont = SelectObject(hdc, gApp->fontTitle);
                SetTextColor(hdc, textMain);
                RECT titleRc{leftX, S(6), textRight, S(26)};
                DrawTextW(hdc, gApp->displayTitle.c_str(), -1, &titleRc, DT_LEFT | DT_SINGLELINE | DT_END_ELLIPSIS | DT_VCENTER);

                SelectObject(hdc, gApp->fontSub);
                SetTextColor(hdc, textSub);
                RECT subRc{leftX, S(25), textRight, S(42)};
                DrawTextW(hdc, gApp->displayUrl.c_str(), -1, &subRc, DT_LEFT | DT_SINGLELINE | DT_END_ELLIPSIS | DT_VCENTER);
                SelectObject(hdc, oldFont);

                if (gApp->toastVisible && !gApp->toastText.empty()) {
                    int toastTop = std::max(S(48), static_cast<int>(rc.bottom) - S(38));
                    RECT toastRc{0, toastTop, rc.right, rc.bottom};
                    COLORREF tBg = gApp->toastError ? RGB(176, 40, 32) : (gApp->darkMode ? RGB(36, 40, 46) : RGB(238, 241, 245));
                    COLORREF tFg = gApp->toastError ? RGB(255, 255, 255) : textMain;
                    HBRUSH tBrush = CreateSolidBrush(tBg);
                    FillRect(hdc, &toastRc, tBrush);
                    DeleteObject(tBrush);
                    HGDIOBJ f = SelectObject(hdc, gApp->fontToast);
                    SetTextColor(hdc, tFg);
                    RECT txtRc{S(16), toastTop, rc.right - S(16), rc.bottom};
                    DrawTextW(hdc, gApp->toastText.c_str(), -1, &txtRc, DT_CENTER | DT_SINGLELINE | DT_END_ELLIPSIS | DT_VCENTER);
                    SelectObject(hdc, f);
                }
                DeleteObject(bgBrush);
            }
            EndPaint(hwnd, &ps);
            return 0;
        }
        case WM_DESTROY:
            if (gApp && gApp->controller) {
                gApp->controller->Close();
                gApp->controller = nullptr;
            }
            EmitSimpleEvent("closed");
            PostQuitMessage(0);
            return 0;
    }
    return DefWindowProcW(hwnd, msg, wp, lp);
}

} // namespace

int main() {
    _setmode(_fileno(stdin), _O_BINARY);
    _setmode(_fileno(stdout), _O_BINARY);
    SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);

    int argcW = 0;
    LPWSTR* argvW = CommandLineToArgvW(GetCommandLineW(), &argcW);
    if (!argvW || argcW < 2) {
        if (argvW) LocalFree(argvW);
        return 2;
    }
    std::wstring configPath = argvW[1];
    LocalFree(argvW);

    std::string cfgText = ReadWholeFileUtf8(configPath);
    DeleteFileW(configPath.c_str());
    if (cfgText.empty()) return 3;

    JsonValue cfg;
    if (!ParseJson(cfgText, cfg) || cfg.type != JsonValue::Object) return 4;

    // Fast availability check before spinning up UI window.
    LPWSTR ver = nullptr;
    HRESULT verHr = GetAvailableCoreWebView2BrowserVersionString(nullptr, &ver);
    if (ver) CoTaskMemFree(ver);
    if (FAILED(verHr)) {
        EmitSimpleEvent("unavailable");
        return 10;
    }

    HRESULT coHr = CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);

    AppState app;
    gApp = &app;
    app.darkMode = IsSystemDarkMode();

    size_t slashPos = configPath.find_last_of(L"\\/");
    std::wstring cfgParent = (slashPos == std::wstring::npos) ? L"." : configPath.substr(0, slashPos);
    app.userDataFolder = ResolveUserDataFolder(cfgParent);

    if (auto* v = cfg.get("title")) app.initialTitle = v->asString("Listen Time");
    if (app.initialTitle.empty()) app.initialTitle = "Listen Time";
    if (auto* v = cfg.get("url")) app.initialUrl = v->asString();
    if (auto* v = cfg.get("html")) app.initialHtml = v->asString();
    if (auto* v = cfg.get("baseUrl")) app.baseUrl = v->asString();
    if (auto* v = cfg.get("injectJs")) app.injectJs = v->asString();
    if (auto* v = cfg.get("userAgent")) app.userAgent = v->asString();
    if (auto* v = cfg.get("enableJs")) app.enableJs = v->asBool(true);
    if (auto* v = cfg.get("favorite")) app.favorite = v->asBool(false);
    if (auto* v = cfg.get("canFavorite")) app.canFavorite = v->asBool(true);
    if (auto* hdrs = cfg.get("headers"); hdrs && hdrs->type == JsonValue::Object) {
        for (const auto& kv : hdrs->objVal) {
            if (kv.second.type == JsonValue::String) {
                app.headers.emplace_back(kv.first, kv.second.strVal);
            }
        }
    }
    if (auto* lbl = cfg.get("labels"); lbl && lbl->type == JsonValue::Object) {
        if (auto* v = lbl->get("back")) app.lblBack = v->asString(app.lblBack);
        if (auto* v = lbl->get("forward")) app.lblForward = v->asString(app.lblForward);
        if (auto* v = lbl->get("refresh")) app.lblRefresh = v->asString(app.lblRefresh);
        if (auto* v = lbl->get("favorite")) app.lblFavorite = v->asString(app.lblFavorite);
        if (auto* v = lbl->get("unstar")) app.lblUnstar = v->asString(app.lblUnstar);
        if (auto* v = lbl->get("openBrowser")) app.lblOpenBrowser = v->asString(app.lblOpenBrowser);
        if (auto* v = lbl->get("loadFailed")) app.lblLoadFailed = v->asString(app.lblLoadFailed);
    }

    app.displayTitle = Utf8ToWide(app.initialTitle);
    app.displayUrl = IsHttpUrl(app.initialUrl) ? Utf8ToWide(app.initialUrl) : L"";

    WNDCLASSEXW wc{};
    wc.cbSize = sizeof(wc);
    wc.lpfnWndProc = WndProc;
    wc.hInstance = GetModuleHandleW(nullptr);
    wc.hCursor = LoadCursorW(nullptr, MAKEINTRESOURCEW(32512));
    wc.hbrBackground = reinterpret_cast<HBRUSH>(COLOR_WINDOW + 1);
    wc.lpszClassName = L"ListenTimeRssWebViewWindow";
    RegisterClassExW(&wc);

    HWND hwnd = CreateWindowExW(
        0,
        wc.lpszClassName,
        app.displayTitle.c_str(),
        WS_OVERLAPPEDWINDOW,
        CW_USEDEFAULT, CW_USEDEFAULT, 1060, 760,
        nullptr, nullptr, wc.hInstance, nullptr);
    if (!hwnd) {
        if (SUCCEEDED(coHr)) CoUninitialize();
        EmitSimpleEvent("unavailable");
        return 11;
    }
    app.hwnd = hwnd;
    app.dpi = GetDpiForWindow(hwnd);
    SetWindowPos(hwnd, nullptr, 0, 0, S(1060), S(760), SWP_NOMOVE | SWP_NOZORDER);

    BOOL darkAttr = app.darkMode ? TRUE : FALSE;
    DwmSetWindowAttribute(hwnd, 20 /* DWMWA_USE_IMMERSIVE_DARK_MODE */, &darkAttr, sizeof(darkAttr));

    app.fontTitle = CreateFontW(-S(13), 0, 0, 0, FW_SEMIBOLD, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");
    app.fontSub = CreateFontW(-S(11), 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");
    app.fontBtn = CreateFontW(-S(14), 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI Symbol");
    app.fontToast = CreateFontW(-S(12), 0, 0, 0, FW_MEDIUM, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");

    auto makeBtn = [&](const wchar_t* text, int id) -> HWND {
        HWND b = CreateWindowW(L"BUTTON", text, WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON, 0, 0, S(32), S(30), hwnd, reinterpret_cast<HMENU>(static_cast<INT_PTR>(id)), wc.hInstance, nullptr);
        SendMessageW(b, WM_SETFONT, reinterpret_cast<WPARAM>(app.fontBtn), TRUE);
        return b;
    };
    app.btnBack = makeBtn(L"\u2039", IDC_BACK);
    app.btnForward = makeBtn(L"\u203A", IDC_FORWARD);
    app.btnReload = makeBtn(L"\u21BB", IDC_RELOAD);
    if (app.canFavorite) app.btnFavorite = makeBtn(app.favorite ? L"\u2605" : L"\u2606", IDC_FAVORITE);
    app.btnBrowser = makeBtn(L"\u2197", IDC_BROWSER);

    UpdateNavButtons();
    LayoutControls();
    ShowWindow(hwnd, SW_SHOW);
    UpdateWindow(hwnd);

    StartStdinThread();
    InitializeWebView2();

    MSG msg{};
    while (GetMessageW(&msg, nullptr, 0, 0) > 0) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }

    DeleteObject(app.fontTitle);
    DeleteObject(app.fontSub);
    DeleteObject(app.fontBtn);
    DeleteObject(app.fontToast);
    gApp = nullptr;
    if (SUCCEEDED(coHr)) CoUninitialize();
    return 0;
}
