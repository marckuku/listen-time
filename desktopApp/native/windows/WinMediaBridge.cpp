#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0A00
#endif
#define WIN32_LEAN_AND_MEAN
#define NOMINMAX
#include <windows.h>
#include <windowsx.h>
#include <commctrl.h>
#include <dwmapi.h>
#include <unknwn.h>
#include <objbase.h>
#include <mfapi.h>
#include <mfidl.h>
#include <mfreadwrite.h>

#include <cstdio>
#include <cstring>

#include <winrt/Windows.Foundation.h>
#include <winrt/Windows.Foundation.Collections.h>
#include <winrt/Windows.Media.h>
#include <winrt/Windows.Media.Core.h>
#include <winrt/Windows.Media.Playback.h>
#include <winrt/Windows.Media.SpeechSynthesis.h>
#include <winrt/Windows.Storage.h>
#include <winrt/Windows.Storage.Streams.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <cmath>
#include <condition_variable>
#include <cstdint>
#include <deque>
#include <functional>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

using namespace winrt;
using namespace Windows::Foundation;
using namespace Windows::Media::Core;
using namespace Windows::Media::Playback;
using namespace Windows::Storage;

namespace {

enum Phase : int {
    PhasePreparing = 0,
    PhaseBuffering = 1,
    PhasePlaying = 2,
    PhasePaused = 3,
    PhaseEnded = 4,
    PhaseFailed = 5,
};

enum SmtcCommand : int {
    SmtcCmdNone = 0,
    SmtcCmdPlay = 1,
    SmtcCmdPause = 2,
    SmtcCmdNext = 3,
    SmtcCmdPrevious = 4,
};

template <typename T>
struct ComGuard {
    T* ptr = nullptr;
    ~ComGuard() {
        if (ptr) {
            ptr->Release();
            ptr = nullptr;
        }
    }
    T** put() {
        if (ptr) {
            ptr->Release();
            ptr = nullptr;
        }
        return &ptr;
    }
    T* operator->() const { return ptr; }
    explicit operator bool() const { return ptr != nullptr; }
};

std::wstring Utf8ToWide(const char* s) {
    if (!s || !*s) return L"";
    int needed = MultiByteToWideChar(CP_UTF8, 0, s, -1, nullptr, 0);
    if (needed <= 1) return L"";
    std::wstring out(static_cast<size_t>(needed - 1), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, s, -1, out.data(), needed);
    return out;
}

std::string WideToUtf8(const std::wstring& s) {
    if (s.empty()) return "";
    int needed = WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0, nullptr, nullptr);
    if (needed <= 0) return "";
    std::string out(static_cast<size_t>(needed), '\0');
    WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), out.data(), needed, nullptr, nullptr);
    return out;
}

void EnsureMta() {
    try {
        winrt::init_apartment(winrt::apartment_type::multi_threaded);
    } catch (...) {
        // Apartment may already be initialized on this thread.
    }
}

bool StartsWithHttp(const std::wstring& s) {
    if (s.size() < 7) return false;
    auto eq = [](wchar_t a, wchar_t b) {
        if (a >= L'A' && a <= L'Z') a = static_cast<wchar_t>(a + 32);
        return a == b;
    };
    bool http = eq(s[0], L'h') && eq(s[1], L't') && eq(s[2], L't') && eq(s[3], L'p') &&
        s[4] == L':' && s[5] == L'/' && s[6] == L'/';
    if (http) return true;
    return s.size() >= 8 && eq(s[0], L'h') && eq(s[1], L't') && eq(s[2], L't') && eq(s[3], L'p') &&
        eq(s[4], L's') && s[5] == L':' && s[6] == L'/' && s[7] == L'/';
}

// ---------------------------------------------------------------------------
// Main Audio Engine Context (WinRT MediaPlayer)
// ---------------------------------------------------------------------------
struct WinMediaContext {
    std::mutex queueMutex;
    std::condition_variable cv;
    std::deque<std::function<void()>> tasks;
    bool stopping = false;

    std::atomic<uint64_t> generation{0};
    std::atomic<int> phase{PhasePaused};
    std::atomic<long long> posMs{0};
    std::atomic<long long> durMs{0};
    std::atomic<double> desiredRate{1.0};
    std::atomic<double> desiredVolume{1.0};
    std::atomic<bool> playWhenReady{false};
    std::atomic<bool> ready{false};

    // Accessed exclusively on the dedicated MTA worker thread.
    MediaPlayer player{nullptr};
    MediaSource activeSource{nullptr};
    event_token openedToken{};
    event_token endedToken{};
    event_token failedToken{};
    event_token stateToken{};

    std::thread worker;
    std::condition_variable initCv;
    std::mutex initMutex;
    bool initDone = false;

    WinMediaContext() {
        worker = std::thread([this]() { WorkerMain(); });
        std::unique_lock<std::mutex> lk(initMutex);
        initCv.wait(lk, [this]() { return initDone; });
    }

    ~WinMediaContext() {
        {
            std::lock_guard<std::mutex> lk(queueMutex);
            stopping = true;
        }
        cv.notify_all();
        if (worker.joinable()) {
            worker.join();
        }
    }

    void Enqueue(std::function<void()> fn) {
        {
            std::lock_guard<std::mutex> lk(queueMutex);
            if (stopping) return;
            tasks.push_back(std::move(fn));
        }
        cv.notify_all();
    }

    void ClearCurrentSourceLockedOnWorker() {
        try {
            if (player) {
                player.Pause();
                player.Source(nullptr);
            }
        } catch (...) {}
        if (activeSource) {
            try { activeSource.Close(); } catch (...) {}
            activeSource = nullptr;
        }
    }

    void PollMetricsOnWorker() {
        if (!player) return;
        try {
            auto session = player.PlaybackSession();
            if (!session) return;
            auto pos = session.Position();
            auto dur = session.NaturalDuration();
            long long pMs = std::chrono::duration_cast<std::chrono::milliseconds>(pos).count();
            long long dMs = std::chrono::duration_cast<std::chrono::milliseconds>(dur).count();
            if (pMs >= 0) posMs.store(pMs);
            if (dMs > 0 && dMs < 3600LL * 24LL * 1000LL) durMs.store(dMs);
            if (playWhenReady.load() && session.PlaybackState() == MediaPlaybackState::Playing) {
                double wantRate = desiredRate.load();
                double curRate = session.PlaybackRate();
                if (std::abs(curRate - wantRate) > 0.03) {
                    session.PlaybackRate(wantRate);
                }
            }
        } catch (...) {}
    }

    void InitPlayerOnWorker() {
        EnsureMta();
        try {
            player = MediaPlayer();
            player.CommandManager().IsEnabled(false);
            player.AutoPlay(false);
            player.Volume(desiredVolume.load());

            openedToken = player.MediaOpened([this](MediaPlayer const&, IInspectable const&) {
                try {
                    auto session = player.PlaybackSession();
                    if (session) {
                        auto dur = session.NaturalDuration();
                        long long dMs = std::chrono::duration_cast<std::chrono::milliseconds>(dur).count();
                        if (dMs > 0 && dMs < 3600LL * 24LL * 1000LL) durMs.store(dMs);
                    }
                } catch (...) {}
            });
            endedToken = player.MediaEnded([this](MediaPlayer const&, IInspectable const&) {
                playWhenReady.store(false);
                phase.store(PhaseEnded);
                cv.notify_all();
            });
            failedToken = player.MediaFailed([this](MediaPlayer const&, MediaPlayerFailedEventArgs const&) {
                playWhenReady.store(false);
                phase.store(PhaseFailed);
                cv.notify_all();
            });
            stateToken = player.PlaybackSession().PlaybackStateChanged(
                [this](MediaPlaybackSession const& session, IInspectable const&) {
                    auto st = session.PlaybackState();
                    if (phase.load() == PhaseFailed || phase.load() == PhaseEnded) return;
                    switch (st) {
                        case MediaPlaybackState::Opening:
                        case MediaPlaybackState::Buffering:
                            if (playWhenReady.load()) phase.store(PhaseBuffering);
                            break;
                        case MediaPlaybackState::Playing:
                            phase.store(PhasePlaying);
                            break;
                        case MediaPlaybackState::Paused:
                            if (!playWhenReady.load()) phase.store(PhasePaused);
                            break;
                        default:
                            break;
                    }
                    cv.notify_all();
                });
            ready.store(true);
        } catch (...) {
            player = nullptr;
            ready.store(false);
        }
        {
            std::lock_guard<std::mutex> lk(initMutex);
            initDone = true;
        }
        initCv.notify_all();
    }

    void WorkerMain() {
        InitPlayerOnWorker();
        while (true) {
            std::function<void()> fn;
            {
                std::unique_lock<std::mutex> lk(queueMutex);
                if (tasks.empty() && !stopping) {
                    if (playWhenReady.load()) {
                        cv.wait_for(lk, std::chrono::milliseconds(100));
                    } else {
                        cv.wait(lk);
                    }
                }
                if (stopping && tasks.empty()) break;
                if (!tasks.empty()) {
                    fn = std::move(tasks.front());
                    tasks.pop_front();
                }
            }
            if (fn) {
                try { fn(); } catch (...) {}
            } else if (playWhenReady.load()) {
                PollMetricsOnWorker();
            }
        }
        if (player) {
            try {
                player.MediaOpened(openedToken);
                player.MediaEnded(endedToken);
                player.MediaFailed(failedToken);
                player.PlaybackSession().PlaybackStateChanged(stateToken);
            } catch (...) {}
            ClearCurrentSourceLockedOnWorker();
            try { player.Close(); } catch (...) {}
            player = nullptr;
        }
    }

    void LoadImpl(uint64_t myGen, std::wstring uri, bool isLocalFile, long long startPosMs, bool autoPlay) {
        if (!player || myGen != generation.load()) return;
        ClearCurrentSourceLockedOnWorker();
        if (myGen != generation.load()) return;

        try {
            MediaSource source{nullptr};
            if (isLocalFile) {
                std::replace(uri.begin(), uri.end(), L'/', L'\\');
                StorageFile file = StorageFile::GetFileFromPathAsync(uri).get();
                if (myGen != generation.load()) return;
                source = MediaSource::CreateFromStorageFile(file);
            } else {
                source = MediaSource::CreateFromUri(Uri(uri));
            }

            if (myGen != generation.load()) {
                try { source.Close(); } catch (...) {}
                return;
            }

            activeSource = source;
            player.Source(source);
            player.Volume(desiredVolume.load());
            if (startPosMs > 0) {
                player.PlaybackSession().Position(std::chrono::milliseconds(startPosMs));
            }
            if (autoPlay) {
                phase.store(PhaseBuffering);
                playWhenReady.store(true);
                player.Play();
                double rate = desiredRate.load();
                if (std::abs(rate - 1.0) > 0.01) {
                    try { player.PlaybackSession().PlaybackRate(rate); } catch (...) {}
                }
            } else {
                playWhenReady.store(false);
                phase.store(PhasePaused);
            }
        } catch (...) {
            if (myGen == generation.load()) {
                ClearCurrentSourceLockedOnWorker();
                playWhenReady.store(false);
                phase.store(PhaseFailed);
            }
        }
    }
};

// ---------------------------------------------------------------------------
// Isolated Blocking MediaPlayer Runner (shared by WinRT TTS & HTTP TTS clips)
// ---------------------------------------------------------------------------
struct WinBlockingClipRunner {
    std::mutex mutex;
    std::condition_variable cv;
    std::atomic<uint64_t> gen{0};
    bool finished = false;
    bool failed = false;
    bool initialized = false;

    MediaPlayer player{nullptr};
    event_token endedToken{};
    event_token failedToken{};

    WinBlockingClipRunner() {
        EnsureMta();
        try {
            player = MediaPlayer();
            player.CommandManager().IsEnabled(false);
            player.AutoPlay(false);
            endedToken = player.MediaEnded([this](MediaPlayer const&, IInspectable const&) {
                {
                    std::lock_guard<std::mutex> lk(mutex);
                    finished = true;
                }
                cv.notify_all();
            });
            failedToken = player.MediaFailed([this](MediaPlayer const&, MediaPlayerFailedEventArgs const&) {
                {
                    std::lock_guard<std::mutex> lk(mutex);
                    failed = true;
                }
                cv.notify_all();
            });
            initialized = true;
        } catch (...) {
            player = nullptr;
            initialized = false;
        }
    }

    ~WinBlockingClipRunner() {
        Stop();
        if (player) {
            try {
                player.MediaEnded(endedToken);
                player.MediaFailed(failedToken);
                player.Source(nullptr);
                player.Close();
            } catch (...) {}
            player = nullptr;
        }
    }

    void Stop() {
        gen.fetch_add(1);
        {
            std::lock_guard<std::mutex> lk(mutex);
            finished = true;
            if (player) {
                try {
                    player.Pause();
                    player.Source(nullptr);
                } catch (...) {}
            }
        }
        cv.notify_all();
    }

    // Returns 0 on completion, 1 if stopped externally, -1 on playback error.
    int PlaySourceBlocking(MediaSource const& source, uint64_t myGen) {
        if (!initialized || !player) {
            try { source.Close(); } catch (...) {}
            return -1;
        }
        if (myGen != gen.load()) {
            try { source.Close(); } catch (...) {}
            return 1;
        }
        {
            std::lock_guard<std::mutex> lk(mutex);
            finished = false;
            failed = false;
            try {
                player.Pause();
                player.Source(source);
                player.Play();
            } catch (...) {
                try { player.Source(nullptr); } catch (...) {}
                try { source.Close(); } catch (...) {}
                return -1;
            }
        }

        int rc = 0;
        {
            std::unique_lock<std::mutex> lk(mutex);
            while (myGen == gen.load() && !finished && !failed) {
                cv.wait_for(lk, std::chrono::milliseconds(250));
            }
            if (myGen != gen.load()) {
                rc = 1;
            } else if (failed) {
                rc = -1;
            } else {
                rc = 0;
            }
            if (myGen == gen.load()) {
                try {
                    player.Pause();
                    player.Source(nullptr);
                } catch (...) {}
            }
        }
        try { source.Close(); } catch (...) {}
        return rc;
    }
};

struct WinTtsContext {
    WinBlockingClipRunner runner;
    winrt::Windows::Media::SpeechSynthesis::SpeechSynthesizer synth{nullptr};
    bool ready = false;

    WinTtsContext() {
        EnsureMta();
        try {
            if (runner.initialized) {
                synth = winrt::Windows::Media::SpeechSynthesis::SpeechSynthesizer();
                ready = true;
            }
        } catch (...) {
            synth = nullptr;
            ready = false;
        }
    }

    ~WinTtsContext() {
        runner.Stop();
        if (synth) {
            try { synth.Close(); } catch (...) {}
            synth = nullptr;
        }
    }
};

struct WinClipContext {
    WinBlockingClipRunner runner;
};

// ---------------------------------------------------------------------------
// Windows System Media Transport Controls (SMTC)
// ---------------------------------------------------------------------------
struct WinSmtcContext {
    std::mutex mutex;
    std::condition_variable cv;
    std::condition_variable destroyCv;
    std::deque<int> commands;
    bool stopping = false;
    int activeWaiters = 0;

    MediaPlayer player{nullptr};
    winrt::Windows::Media::SystemMediaTransportControls smtc{nullptr};
    event_token buttonToken{};
    bool ready = false;

    std::string lastTitle;
    std::string lastArtist;
    std::string lastAlbum;
    std::string lastArt;

    WinSmtcContext() {
        EnsureMta();
        try {
            player = MediaPlayer();
            player.CommandManager().IsEnabled(false);
            smtc = player.SystemMediaTransportControls();
            smtc.IsEnabled(false);
            smtc.IsPlayEnabled(true);
            smtc.IsPauseEnabled(true);
            smtc.IsNextEnabled(true);
            smtc.IsPreviousEnabled(true);
            buttonToken = smtc.ButtonPressed(
                [this](winrt::Windows::Media::SystemMediaTransportControls const&,
                       winrt::Windows::Media::SystemMediaTransportControlsButtonPressedEventArgs const& args) {
                    int cmd = SmtcCmdNone;
                    switch (args.Button()) {
                        case winrt::Windows::Media::SystemMediaTransportControlsButton::Play:
                            cmd = SmtcCmdPlay;
                            break;
                        case winrt::Windows::Media::SystemMediaTransportControlsButton::Pause:
                        case winrt::Windows::Media::SystemMediaTransportControlsButton::Stop:
                            cmd = SmtcCmdPause;
                            break;
                        case winrt::Windows::Media::SystemMediaTransportControlsButton::Next:
                            cmd = SmtcCmdNext;
                            break;
                        case winrt::Windows::Media::SystemMediaTransportControlsButton::Previous:
                            cmd = SmtcCmdPrevious;
                            break;
                        default:
                            break;
                    }
                    if (cmd != SmtcCmdNone) {
                        std::lock_guard<std::mutex> lk(mutex);
                        if (!stopping) {
                            commands.push_back(cmd);
                            cv.notify_all();
                        }
                    }
                });
            ready = true;
        } catch (...) {
            smtc = nullptr;
            player = nullptr;
            ready = false;
        }
    }

    ~WinSmtcContext() {
        {
            std::unique_lock<std::mutex> lk(mutex);
            stopping = true;
            cv.notify_all();
            destroyCv.wait(lk, [this]() { return activeWaiters == 0; });
        }
        try {
            if (smtc) {
                smtc.ButtonPressed(buttonToken);
                smtc.PlaybackStatus(winrt::Windows::Media::MediaPlaybackStatus::Closed);
                smtc.IsEnabled(false);
                smtc = nullptr;
            }
            if (player) {
                player.Close();
                player = nullptr;
            }
        } catch (...) {}
    }
};

// ---------------------------------------------------------------------------
// Media Foundation 16 kHz Mono Float32 WAV Transcoder
// ---------------------------------------------------------------------------
void WriteLe16(uint8_t* dst, uint16_t v) {
    dst[0] = static_cast<uint8_t>(v & 0xFFu);
    dst[1] = static_cast<uint8_t>((v >> 8) & 0xFFu);
}

void WriteLe32(uint8_t* dst, uint32_t v) {
    dst[0] = static_cast<uint8_t>(v & 0xFFu);
    dst[1] = static_cast<uint8_t>((v >> 8) & 0xFFu);
    dst[2] = static_cast<uint8_t>((v >> 16) & 0xFFu);
    dst[3] = static_cast<uint8_t>((v >> 24) & 0xFFu);
}

void WriteWavHeader(FILE* fp, uint32_t sampleRate, uint32_t dataBytes) {
    uint8_t hdr[44];
    std::memcpy(hdr + 0, "RIFF", 4);
    WriteLe32(hdr + 4, 36u + dataBytes);
    std::memcpy(hdr + 8, "WAVE", 4);
    std::memcpy(hdr + 12, "fmt ", 4);
    WriteLe32(hdr + 16, 16u);
    WriteLe16(hdr + 20, 3u); // IEEE Float32
    WriteLe16(hdr + 22, 1u); // Mono
    WriteLe32(hdr + 24, sampleRate);
    WriteLe32(hdr + 28, sampleRate * 4u);
    WriteLe16(hdr + 32, 4u);
    WriteLe16(hdr + 34, 32u);
    std::memcpy(hdr + 36, "data", 4);
    WriteLe32(hdr + 40, dataBytes);
    std::fwrite(hdr, 1, sizeof(hdr), fp);
}

float ReadSampleAsFloat(const uint8_t* p, bool isFloat, uint32_t bits) {
    if (isFloat && bits == 32u) {
        float f = 0.0f;
        std::memcpy(&f, p, 4);
        if (!std::isfinite(f)) return 0.0f;
        return std::max(-1.0f, std::min(1.0f, f));
    }
    switch (bits) {
        case 8u:
            return (static_cast<float>(p[0]) - 128.0f) / 128.0f;
        case 16u: {
            int16_t s = 0;
            std::memcpy(&s, p, 2);
            return static_cast<float>(s) / 32768.0f;
        }
        case 24u: {
            int32_t s = (static_cast<int32_t>(p[0]) << 8) |
                        (static_cast<int32_t>(p[1]) << 16) |
                        (static_cast<int32_t>(p[2]) << 24);
            return static_cast<float>(s) / 2147483648.0f;
        }
        case 32u: {
            int32_t s = 0;
            std::memcpy(&s, p, 4);
            return static_cast<float>(s) / 2147483648.0f;
        }
        default:
            return 0.0f;
    }
}

} // namespace

extern "C" {

__declspec(dllexport) void* lt_winmedia_create() {
    try {
        auto* ctx = new WinMediaContext();
        if (!ctx->ready.load()) {
            delete ctx;
            return nullptr;
        }
        return ctx;
    } catch (...) {
        return nullptr;
    }
}

__declspec(dllexport) void lt_winmedia_destroy(void* ptr) {
    if (!ptr) return;
    delete static_cast<WinMediaContext*>(ptr);
}

__declspec(dllexport) void lt_winmedia_load(
    void* ptr,
    const char* uriUtf8,
    int isLocalFile,
    long long startPosMs,
    int autoPlay
) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    uint64_t myGen = ctx->generation.fetch_add(1) + 1;
    std::wstring uri = Utf8ToWide(uriUtf8);
    ctx->posMs.store(startPosMs > 0 ? startPosMs : 0);
    ctx->durMs.store(0);
    ctx->playWhenReady.store(autoPlay != 0);
    ctx->phase.store(PhasePreparing);
    ctx->Enqueue([ctx, myGen, uri = std::move(uri), isLocal = (isLocalFile != 0), startPosMs, autoPlayFlag = (autoPlay != 0)]() mutable {
        ctx->LoadImpl(myGen, std::move(uri), isLocal, startPosMs, autoPlayFlag);
    });
}

__declspec(dllexport) void lt_winmedia_play(void* ptr) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    ctx->playWhenReady.store(true);
    if (ctx->phase.load() == PhasePaused || ctx->phase.load() == PhaseEnded) {
        ctx->phase.store(PhaseBuffering);
    }
    ctx->Enqueue([ctx]() {
        if (!ctx->player) return;
        try {
            ctx->player.Play();
            double rate = ctx->desiredRate.load();
            if (std::abs(rate - 1.0) > 0.01) {
                ctx->player.PlaybackSession().PlaybackRate(rate);
            }
            ctx->phase.store(PhasePlaying);
        } catch (...) {}
    });
}

__declspec(dllexport) void lt_winmedia_pause(void* ptr) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    ctx->playWhenReady.store(false);
    ctx->phase.store(PhasePaused);
    ctx->Enqueue([ctx]() {
        if (!ctx->player) return;
        try { ctx->player.Pause(); } catch (...) {}
    });
}

__declspec(dllexport) void lt_winmedia_stop(void* ptr) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    ctx->generation.fetch_add(1);
    ctx->playWhenReady.store(false);
    ctx->phase.store(PhasePaused);
    ctx->posMs.store(0);
    ctx->durMs.store(0);
    ctx->Enqueue([ctx]() {
        ctx->ClearCurrentSourceLockedOnWorker();
    });
}

__declspec(dllexport) void lt_winmedia_seek_ms(void* ptr, long long posMs) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    long long clamped = posMs > 0 ? posMs : 0;
    ctx->posMs.store(clamped);
    ctx->Enqueue([ctx, clamped]() {
        if (!ctx->player) return;
        try {
            ctx->player.PlaybackSession().Position(std::chrono::milliseconds(clamped));
        } catch (...) {}
    });
}

__declspec(dllexport) void lt_winmedia_set_rate(void* ptr, double rate) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    double clamped = std::max(0.5, std::min(3.0, rate));
    ctx->desiredRate.store(clamped);
    ctx->Enqueue([ctx, clamped]() {
        if (!ctx->player) return;
        try {
            ctx->player.PlaybackSession().PlaybackRate(clamped);
        } catch (...) {}
    });
}

__declspec(dllexport) void lt_winmedia_set_volume(void* ptr, double volume) {
    if (!ptr) return;
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    double clamped = std::max(0.0, std::min(1.0, volume));
    ctx->desiredVolume.store(clamped);
    ctx->Enqueue([ctx, clamped]() {
        if (!ctx->player) return;
        try {
            ctx->player.Volume(clamped);
        } catch (...) {}
    });
}

__declspec(dllexport) int lt_winmedia_get_state(void* ptr, long long* outPosMs, long long* outDurMs) {
    if (!ptr) {
        if (outPosMs) *outPosMs = 0;
        if (outDurMs) *outDurMs = 0;
        return PhaseFailed;
    }
    auto* ctx = static_cast<WinMediaContext*>(ptr);
    if (outPosMs) *outPosMs = ctx->posMs.load();
    if (outDurMs) *outDurMs = ctx->durMs.load();
    return ctx->phase.load();
}

__declspec(dllexport) int lt_winmedia_decode_to_wav_16k(
    const char* inputPathUtf8,
    const char* outputWavUtf8,
    int targetSampleRate
) {
    std::wstring wInput = Utf8ToWide(inputPathUtf8);
    std::wstring wOutput = Utf8ToWide(outputWavUtf8);
    if (wInput.empty() || wOutput.empty()) return 0;
    std::replace(wInput.begin(), wInput.end(), L'/', L'\\');
    std::replace(wOutput.begin(), wOutput.end(), L'/', L'\\');

    HRESULT coHr = CoInitializeEx(nullptr, COINIT_MULTITHREADED);
    bool shouldCoUninit = (coHr == S_OK || coHr == S_FALSE);
    HRESULT mfHr = MFStartup(MF_VERSION, MFSTARTUP_LITE);
    if (FAILED(mfHr)) {
        if (shouldCoUninit) CoUninitialize();
        return 0;
    }

    int result = 0;
    FILE* fp = nullptr;
    {
        ComGuard<IMFSourceReader> reader;
        HRESULT hr = MFCreateSourceReaderFromURL(wInput.c_str(), nullptr, reader.put());
        if (SUCCEEDED(hr) && reader) {
            reader->SetStreamSelection(MF_SOURCE_READER_ALL_STREAMS, FALSE);
            hr = reader->SetStreamSelection(MF_SOURCE_READER_FIRST_AUDIO_STREAM, TRUE);
        }

        if (SUCCEEDED(hr) && reader) {
            ComGuard<IMFMediaType> partial;
            hr = MFCreateMediaType(partial.put());
            if (SUCCEEDED(hr) && partial) {
                partial->SetGUID(MF_MT_MAJOR_TYPE, MFMediaType_Audio);
                partial->SetGUID(MF_MT_SUBTYPE, MFAudioFormat_Float);
                hr = reader->SetCurrentMediaType(MF_SOURCE_READER_FIRST_AUDIO_STREAM, nullptr, partial.ptr);
                if (FAILED(hr)) {
                    partial->SetGUID(MF_MT_SUBTYPE, MFAudioFormat_PCM);
                    hr = reader->SetCurrentMediaType(MF_SOURCE_READER_FIRST_AUDIO_STREAM, nullptr, partial.ptr);
                }
            }
        }

        ComGuard<IMFMediaType> actual;
        if (SUCCEEDED(hr) && reader) {
            hr = reader->GetCurrentMediaType(MF_SOURCE_READER_FIRST_AUDIO_STREAM, actual.put());
        }

        GUID subType{};
        UINT32 srcChannels = 0;
        UINT32 srcRate = 0;
        UINT32 bitsPerSample = 0;
        if (SUCCEEDED(hr) && actual) {
            actual->GetGUID(MF_MT_SUBTYPE, &subType);
            actual->GetUINT32(MF_MT_AUDIO_NUM_CHANNELS, &srcChannels);
            actual->GetUINT32(MF_MT_AUDIO_SAMPLES_PER_SECOND, &srcRate);
            actual->GetUINT32(MF_MT_AUDIO_BITS_PER_SAMPLE, &bitsPerSample);
        }

        bool isFloat = IsEqualGUID(subType, MFAudioFormat_Float) != 0;
        bool isPcm = IsEqualGUID(subType, MFAudioFormat_PCM) != 0;
        bool formatOk = SUCCEEDED(hr) && (isFloat || isPcm) && srcChannels > 0 && srcRate > 0 &&
            (isFloat ? bitsPerSample == 32u : (bitsPerSample == 8u || bitsPerSample == 16u || bitsPerSample == 24u || bitsPerSample == 32u));

        if (formatOk) {
            fp = _wfopen(wOutput.c_str(), L"wb");
        }
        if (formatOk && fp) {
            const uint32_t outRate = targetSampleRate > 0 ? static_cast<uint32_t>(targetSampleRate) : 16000u;
            const uint32_t bytesPerSample = bitsPerSample / 8u;
            const uint32_t frameBytes = bytesPerSample * srcChannels;
            WriteWavHeader(fp, outRate, 0u);

            std::vector<float> outBuf;
            outBuf.reserve(4096);
            uint64_t totalOutSamples = 0;
            const uint64_t maxOutSamples = 0x3FFFFFF0ULL; // < 4 GB RIFF cap

            auto flushBuf = [&]() -> bool {
                if (outBuf.empty()) return true;
                size_t wrote = std::fwrite(outBuf.data(), sizeof(float), outBuf.size(), fp);
                bool ok = wrote == outBuf.size();
                outBuf.clear();
                return ok;
            };

            bool writeOk = true;
            auto pushOut = [&](float s) {
                if (!writeOk || totalOutSamples >= maxOutSamples) return;
                outBuf.push_back(std::max(-1.0f, std::min(1.0f, s)));
                ++totalOutSamples;
                if (outBuf.size() >= 4096) {
                    writeOk = flushBuf();
                }
            };

            // Resampler state
            const double downStep = static_cast<double>(srcRate) / static_cast<double>(outRate);
            double acc = 0.0;
            double accW = 0.0;
            const double upRatio = static_cast<double>(srcRate) / static_cast<double>(outRate);
            double upPos = 0.0;
            float prevMono = 0.0f;
            bool hasPrev = false;

            while (writeOk) {
                DWORD streamIndex = 0;
                DWORD flags = 0;
                LONGLONG timestamp = 0;
                ComGuard<IMFSample> sample;
                hr = reader->ReadSample(
                    MF_SOURCE_READER_FIRST_AUDIO_STREAM,
                    0,
                    &streamIndex,
                    &flags,
                    &timestamp,
                    sample.put());
                if (FAILED(hr)) {
                    writeOk = false;
                    break;
                }
                if (flags & MF_SOURCE_READERF_ENDOFSTREAM) {
                    break;
                }
                if (!sample) continue;

                ComGuard<IMFMediaBuffer> buffer;
                hr = sample->ConvertToContiguousBuffer(buffer.put());
                if (FAILED(hr) || !buffer) {
                    writeOk = false;
                    break;
                }
                BYTE* raw = nullptr;
                DWORD maxLen = 0;
                DWORD curLen = 0;
                hr = buffer->Lock(&raw, &maxLen, &curLen);
                if (FAILED(hr) || !raw) {
                    writeOk = false;
                    break;
                }

                uint32_t frames = curLen / frameBytes;
                for (uint32_t f = 0; f < frames && writeOk; ++f) {
                    const uint8_t* framePtr = raw + static_cast<size_t>(f) * frameBytes;
                    float sum = 0.0f;
                    for (uint32_t c = 0; c < srcChannels; ++c) {
                        sum += ReadSampleAsFloat(framePtr + static_cast<size_t>(c) * bytesPerSample, isFloat, bitsPerSample);
                    }
                    float mono = sum / static_cast<float>(srcChannels);
                    if (srcRate == outRate) {
                        pushOut(mono);
                    } else if (srcRate > outRate) {
                        double rem = 1.0;
                        while (rem > 1e-12 && writeOk) {
                            double need = downStep - accW;
                            double take = std::min(rem, need);
                            acc += static_cast<double>(mono) * take;
                            accW += take;
                            rem -= take;
                            if (accW >= downStep - 1e-12) {
                                pushOut(static_cast<float>(acc / accW));
                                acc = 0.0;
                                accW = 0.0;
                            }
                        }
                    } else {
                        if (!hasPrev) {
                            prevMono = mono;
                            hasPrev = true;
                            pushOut(mono);
                            upPos = upRatio;
                        } else {
                            while (upPos <= 1.0 && writeOk) {
                                float interp = static_cast<float>(prevMono + (mono - prevMono) * upPos);
                                pushOut(interp);
                                upPos += upRatio;
                            }
                            upPos -= 1.0;
                            prevMono = mono;
                        }
                    }
                }
                buffer->Unlock();
            }

            if (writeOk) {
                writeOk = flushBuf();
            }
            if (writeOk && totalOutSamples > 0) {
                uint32_t dataBytes = static_cast<uint32_t>(totalOutSamples * 4ULL);
                if (std::fseek(fp, 0, SEEK_SET) == 0) {
                    WriteWavHeader(fp, outRate, dataBytes);
                    result = 1;
                }
            }
        }
    }

    if (fp) {
        std::fclose(fp);
    }
    MFShutdown();
    if (shouldCoUninit) CoUninitialize();
    return result;
}

__declspec(dllexport) int lt_wintts_list_voices(char* outUtf8, int cap) {
    EnsureMta();
    try {
        auto voices = winrt::Windows::Media::SpeechSynthesis::SpeechSynthesizer::AllVoices();
        std::string buf;
        for (auto const& v : voices) {
            buf += WideToUtf8(std::wstring(v.Id()));
            buf.push_back('\t');
            buf += WideToUtf8(std::wstring(v.DisplayName()));
            buf.push_back('\t');
            buf += WideToUtf8(std::wstring(v.Language()));
            buf.push_back('\n');
        }
        int needed = static_cast<int>(buf.size());
        if (!outUtf8 || cap <= 0) {
            return needed;
        }
        int copyLen = std::min(needed, cap - 1);
        if (copyLen > 0) {
            std::memcpy(outUtf8, buf.data(), static_cast<size_t>(copyLen));
        }
        outUtf8[copyLen] = '\0';
        return copyLen;
    } catch (...) {
        if (outUtf8 && cap > 0) outUtf8[0] = '\0';
        return 0;
    }
}

__declspec(dllexport) void* lt_wintts_create() {
    try {
        auto* ctx = new WinTtsContext();
        if (!ctx->ready) {
            delete ctx;
            return nullptr;
        }
        return ctx;
    } catch (...) {
        return nullptr;
    }
}

__declspec(dllexport) void lt_wintts_destroy(void* ptr) {
    if (!ptr) return;
    delete static_cast<WinTtsContext*>(ptr);
}

__declspec(dllexport) int lt_wintts_speak_blocking(
    void* ptr,
    const char* textUtf8,
    const char* voiceKeyUtf8,
    double rate,
    double pitch
) {
    if (!ptr || !textUtf8 || !*textUtf8) return -1;
    EnsureMta();
    auto* ctx = static_cast<WinTtsContext*>(ptr);
    if (!ctx->ready || !ctx->synth) return -1;

    uint64_t myGen = ctx->runner.gen.fetch_add(1) + 1;
    std::wstring wText = Utf8ToWide(textUtf8);
    std::wstring wVoice = Utf8ToWide(voiceKeyUtf8);
    if (wText.empty()) return 0;

    try {
        if (!wVoice.empty()) {
            auto voices = winrt::Windows::Media::SpeechSynthesis::SpeechSynthesizer::AllVoices();
            for (auto const& v : voices) {
                if (std::wstring(v.Id()) == wVoice || std::wstring(v.DisplayName()) == wVoice) {
                    ctx->synth.Voice(v);
                    break;
                }
            }
        }
        try {
            ctx->synth.Options().SpeakingRate(std::max(0.5, std::min(3.0, rate)));
        } catch (...) {}
        try {
            ctx->synth.Options().AudioPitch(std::max(0.5, std::min(2.0, pitch)));
        } catch (...) {}

        auto stream = ctx->synth.SynthesizeTextToStreamAsync(wText).get();
        if (myGen != ctx->runner.gen.load()) return 1;
        auto source = MediaSource::CreateFromStream(stream, stream.ContentType());
        return ctx->runner.PlaySourceBlocking(source, myGen);
    } catch (...) {
        return -1;
    }
}

__declspec(dllexport) void lt_wintts_stop(void* ptr) {
    if (!ptr) return;
    static_cast<WinTtsContext*>(ptr)->runner.Stop();
}

__declspec(dllexport) void* lt_winclip_create() {
    try {
        auto* ctx = new WinClipContext();
        if (!ctx->runner.initialized) {
            delete ctx;
            return nullptr;
        }
        return ctx;
    } catch (...) {
        return nullptr;
    }
}

__declspec(dllexport) void lt_winclip_destroy(void* ptr) {
    if (!ptr) return;
    delete static_cast<WinClipContext*>(ptr);
}

__declspec(dllexport) int lt_winclip_play_file_blocking(void* ptr, const char* filePathUtf8) {
    if (!ptr || !filePathUtf8 || !*filePathUtf8) return -1;
    EnsureMta();
    auto* ctx = static_cast<WinClipContext*>(ptr);
    if (!ctx->runner.initialized) return -1;

    uint64_t myGen = ctx->runner.gen.fetch_add(1) + 1;
    std::wstring wPath = Utf8ToWide(filePathUtf8);
    std::replace(wPath.begin(), wPath.end(), L'/', L'\\');
    try {
        StorageFile file = StorageFile::GetFileFromPathAsync(wPath).get();
        if (myGen != ctx->runner.gen.load()) return 1;
        auto source = MediaSource::CreateFromStorageFile(file);
        return ctx->runner.PlaySourceBlocking(source, myGen);
    } catch (...) {
        return -1;
    }
}

__declspec(dllexport) void lt_winclip_stop(void* ptr) {
    if (!ptr) return;
    static_cast<WinClipContext*>(ptr)->runner.Stop();
}

__declspec(dllexport) void* lt_winsmtc_create() {
    try {
        auto* ctx = new WinSmtcContext();
        if (!ctx->ready) {
            delete ctx;
            return nullptr;
        }
        return ctx;
    } catch (...) {
        return nullptr;
    }
}

__declspec(dllexport) void lt_winsmtc_destroy(void* ptr) {
    if (!ptr) return;
    delete static_cast<WinSmtcContext*>(ptr);
}

__declspec(dllexport) void lt_winsmtc_update(
    void* ptr,
    const char* titleUtf8,
    const char* artistUtf8,
    const char* albumUtf8,
    const char* artworkUrlUtf8,
    int isPlaying
) {
    if (!ptr) return;
    auto* ctx = static_cast<WinSmtcContext*>(ptr);
    if (!ctx->ready || !ctx->smtc) return;

    std::string title = titleUtf8 ? titleUtf8 : "";
    std::string artist = artistUtf8 ? artistUtf8 : "";
    std::string album = albumUtf8 ? albumUtf8 : "";
    std::string art = artworkUrlUtf8 ? artworkUrlUtf8 : "";

    std::lock_guard<std::mutex> lk(ctx->mutex);
    if (ctx->stopping) return;
    try {
        ctx->smtc.IsEnabled(true);
        ctx->smtc.PlaybackStatus(
            isPlaying ? winrt::Windows::Media::MediaPlaybackStatus::Playing
                      : winrt::Windows::Media::MediaPlaybackStatus::Paused);
        if (title != ctx->lastTitle || artist != ctx->lastArtist || album != ctx->lastAlbum || art != ctx->lastArt) {
            ctx->lastTitle = title;
            ctx->lastArtist = artist;
            ctx->lastAlbum = album;
            ctx->lastArt = art;

            auto updater = ctx->smtc.DisplayUpdater();
            updater.ClearAll();
            updater.Type(winrt::Windows::Media::MediaPlaybackType::Music);
            auto props = updater.MusicProperties();
            props.Title(Utf8ToWide(title.c_str()));
            if (!artist.empty()) props.Artist(Utf8ToWide(artist.c_str()));
            if (!album.empty()) props.AlbumTitle(Utf8ToWide(album.c_str()));
            if (!art.empty()) {
                std::wstring wArt = Utf8ToWide(art.c_str());
                if (StartsWithHttp(wArt)) {
                    try {
                        updater.Thumbnail(
                            winrt::Windows::Storage::Streams::RandomAccessStreamReference::CreateFromUri(Uri(wArt)));
                    } catch (...) {}
                }
            }
            updater.Update();
        }
    } catch (...) {}
}

__declspec(dllexport) void lt_winsmtc_clear(void* ptr) {
    if (!ptr) return;
    auto* ctx = static_cast<WinSmtcContext*>(ptr);
    if (!ctx->ready || !ctx->smtc) return;
    std::lock_guard<std::mutex> lk(ctx->mutex);
    if (ctx->stopping) return;
    ctx->lastTitle.clear();
    ctx->lastArtist.clear();
    ctx->lastAlbum.clear();
    ctx->lastArt.clear();
    try {
        ctx->smtc.PlaybackStatus(winrt::Windows::Media::MediaPlaybackStatus::Closed);
        ctx->smtc.IsEnabled(false);
    } catch (...) {}
}

__declspec(dllexport) int lt_winsmtc_wait_command(void* ptr) {
    if (!ptr) return SmtcCmdNone;
    auto* ctx = static_cast<WinSmtcContext*>(ptr);
    std::unique_lock<std::mutex> lk(ctx->mutex);
    if (ctx->stopping) return SmtcCmdNone;
    ++ctx->activeWaiters;
    ctx->cv.wait(lk, [ctx]() { return ctx->stopping || !ctx->commands.empty(); });
    int cmd = SmtcCmdNone;
    if (!ctx->stopping && !ctx->commands.empty()) {
        cmd = ctx->commands.front();
        ctx->commands.pop_front();
    }
    --ctx->activeWaiters;
    if (ctx->stopping && ctx->activeWaiters == 0) {
        ctx->destroyCv.notify_all();
    }
    return cmd;
}

// ---------------------------------------------------------------------------
// Native Windows 11 Frameless Window Subclass (WM_NCCALCSIZE + WM_NCHITTEST)
// Restores native Snap Layouts (HTMAXBUTTON), Aero Snap, double-click maximize
// (HTCAPTION), 8-direction border resizing, native DWM shadow & rounded corners.
// ---------------------------------------------------------------------------

namespace {

constexpr UINT_PTR kWinFrameSubclassId = 0x4C544652u; // 'LTFR'

struct WinFrameState {
    HWND hwnd = nullptr;
    std::atomic<int> titleBarHeightDp{38};
    std::atomic<int> minWidthDp{760};
    std::atomic<int> minHeightDp{540};
    std::atomic<int> dragLeftDp{0};
    std::atomic<int> dragRightDp{0}; // <= 0 means auto (width - 144)
    std::atomic<int> minL{0}, minT{0}, minR{0}, minB{0};
    std::atomic<int> maxL{0}, maxT{0}, maxR{0}, maxB{0};
    std::atomic<int> closeL{0}, closeT{0}, closeR{0}, closeB{0};
    std::atomic<bool> maxBtnPressed{false};
};

static UINT QueryWindowDpi(HWND hwnd) {
    using GetDpiForWindowFn = UINT(WINAPI*)(HWND);
    static GetDpiForWindowFn fn = reinterpret_cast<GetDpiForWindowFn>(
        GetProcAddress(GetModuleHandleW(L"user32.dll"), "GetDpiForWindow"));
    if (fn) {
        UINT d = fn(hwnd);
        if (d >= 96) return d;
    }
    return 96;
}

static int QuerySystemMetricForDpi(int index, UINT dpi) {
    using GetSystemMetricsForDpiFn = int(WINAPI*)(int, UINT);
    static GetSystemMetricsForDpiFn fn = reinterpret_cast<GetSystemMetricsForDpiFn>(
        GetProcAddress(GetModuleHandleW(L"user32.dll"), "GetSystemMetricsForDpi"));
    if (fn) return fn(index, dpi);
    return GetSystemMetrics(index);
}

static bool InRectDp(int x, int y, int l, int t, int r, int b) {
    return r > l && b > t && x >= l && x < r && y >= t && y < b;
}

struct FindOwnedWindowParam {
    DWORD pid;
    std::wstring title;
    HWND found;
};

static BOOL CALLBACK FindOwnedWindowProc(HWND hwnd, LPARAM lParam) {
    auto* p = reinterpret_cast<FindOwnedWindowParam*>(lParam);
    if (!IsWindowVisible(hwnd)) return TRUE;
    DWORD wpid = 0;
    GetWindowThreadProcessId(hwnd, &wpid);
    if (wpid != p->pid) return TRUE;
    wchar_t buf[512] = {};
    int len = GetWindowTextW(hwnd, buf, 512);
    if (len > 0 && p->title == buf) {
        p->found = hwnd;
        return FALSE;
    }
    return TRUE;
}

static LRESULT CALLBACK WinFrameSubclassProc(
    HWND hwnd,
    UINT uMsg,
    WPARAM wParam,
    LPARAM lParam,
    UINT_PTR uIdSubclass,
    DWORD_PTR dwRefData
) {
    auto* state = reinterpret_cast<WinFrameState*>(dwRefData);
    if (!state) return DefSubclassProc(hwnd, uMsg, wParam, lParam);

    switch (uMsg) {
        case WM_NCCALCSIZE: {
            if (wParam == TRUE) {
                auto* params = reinterpret_cast<NCCALCSIZE_PARAMS*>(lParam);
                if (IsZoomed(hwnd)) {
                    UINT dpi = QueryWindowDpi(hwnd);
                    int frameX = QuerySystemMetricForDpi(SM_CXSIZEFRAME, dpi) +
                        QuerySystemMetricForDpi(SM_CXPADDEDBORDER, dpi);
                    int frameY = QuerySystemMetricForDpi(SM_CYSIZEFRAME, dpi) +
                        QuerySystemMetricForDpi(SM_CXPADDEDBORDER, dpi);
                    params->rgrc[0].left += frameX;
                    params->rgrc[0].right -= frameX;
                    params->rgrc[0].top += frameY;
                    params->rgrc[0].bottom -= frameY;
                }
                return 0;
            }
            return 0;
        }

        case WM_GETMINMAXINFO: {
            LRESULT res = DefSubclassProc(hwnd, uMsg, wParam, lParam);
            auto* mmi = reinterpret_cast<MINMAXINFO*>(lParam);
            if (mmi) {
                UINT dpi = QueryWindowDpi(hwnd);
                int minW = MulDiv(state->minWidthDp.load(std::memory_order_relaxed), static_cast<int>(dpi), 96);
                int minH = MulDiv(state->minHeightDp.load(std::memory_order_relaxed), static_cast<int>(dpi), 96);
                if (mmi->ptMinTrackSize.x < minW) mmi->ptMinTrackSize.x = minW;
                if (mmi->ptMinTrackSize.y < minH) mmi->ptMinTrackSize.y = minH;
            }
            return res;
        }

        case WM_NCHITTEST: {
            RECT wr{};
            if (!GetWindowRect(hwnd, &wr)) break;
            UINT dpi = QueryWindowDpi(hwnd);
            const double scale = static_cast<double>(dpi) / 96.0;
            const int sx = GET_X_LPARAM(lParam);
            const int sy = GET_Y_LPARAM(lParam);
            const int localX = static_cast<int>(std::floor((sx - wr.left) / scale));
            const int localY = static_cast<int>(std::floor((sy - wr.top) / scale));
            const int widthDp = static_cast<int>(std::floor((wr.right - wr.left) / scale));
            const int heightDp = static_cast<int>(std::floor((wr.bottom - wr.top) / scale));

            const bool zoomed = IsZoomed(hwnd) != FALSE;
            if (!zoomed) {
                constexpr int kBorder = 6;
                constexpr int kCorner = 12;
                const bool nearLeft = localX >= 0 && localX < kBorder;
                const bool nearRight = localX >= (widthDp - kBorder) && localX <= widthDp;
                const bool nearTop = localY >= 0 && localY < kBorder;
                const bool nearBottom = localY >= (heightDp - kBorder) && localY <= heightDp;
                const bool cornerL = localX >= 0 && localX < kCorner;
                const bool cornerR = localX >= (widthDp - kCorner) && localX <= widthDp;
                const bool cornerT = localY >= 0 && localY < kCorner;
                const bool cornerB = localY >= (heightDp - kCorner) && localY <= heightDp;

                if (cornerT && cornerL && (nearTop || nearLeft)) return HTTOPLEFT;
                if (cornerT && cornerR && (nearTop || nearRight)) return HTTOPRIGHT;
                if (cornerB && cornerL && (nearBottom || nearLeft)) return HTBOTTOMLEFT;
                if (cornerB && cornerR && (nearBottom || nearRight)) return HTBOTTOMRIGHT;
                if (nearLeft) return HTLEFT;
                if (nearRight) return HTRIGHT;
                if (nearTop) return HTTOP;
                if (nearBottom) return HTBOTTOM;
            }

            // Maximize button -> HTMAXBUTTON triggers native Windows 11 Snap Layouts flyout on hover.
            const int mL = state->maxL.load(std::memory_order_relaxed);
            const int mT = state->maxT.load(std::memory_order_relaxed);
            const int mR = state->maxR.load(std::memory_order_relaxed);
            const int mB = state->maxB.load(std::memory_order_relaxed);
            if (InRectDp(localX, localY, mL, mT, mR, mB)) {
                return HTMAXBUTTON;
            }

            // Minimize & Close buttons stay HTCLIENT so Compose handles hover & click styling cleanly.
            if (InRectDp(localX, localY,
                    state->minL.load(std::memory_order_relaxed),
                    state->minT.load(std::memory_order_relaxed),
                    state->minR.load(std::memory_order_relaxed),
                    state->minB.load(std::memory_order_relaxed)) ||
                InRectDp(localX, localY,
                    state->closeL.load(std::memory_order_relaxed),
                    state->closeT.load(std::memory_order_relaxed),
                    state->closeR.load(std::memory_order_relaxed),
                    state->closeB.load(std::memory_order_relaxed))) {
                return HTCLIENT;
            }

            // Draggable top titlebar strip -> HTCAPTION restores native drag, double-click maximize & Aero Snap.
            const int tbH = state->titleBarHeightDp.load(std::memory_order_relaxed);
            if (localY >= 0 && localY < tbH) {
                const int dLeft = state->dragLeftDp.load(std::memory_order_relaxed);
                int dRight = state->dragRightDp.load(std::memory_order_relaxed);
                if (dRight <= 0) dRight = (std::max)(dLeft, widthDp - 144);
                if (localX >= dLeft && localX < dRight) {
                    return HTCAPTION;
                }
            }
            return HTCLIENT;
        }

        case WM_NCLBUTTONDOWN: {
            if (wParam == HTMAXBUTTON) {
                state->maxBtnPressed.store(true, std::memory_order_relaxed);
                return 0;
            }
            break;
        }

        case WM_NCLBUTTONUP: {
            if (wParam == HTMAXBUTTON && state->maxBtnPressed.exchange(false, std::memory_order_relaxed)) {
                PostMessageW(hwnd, WM_SYSCOMMAND, IsZoomed(hwnd) ? SC_RESTORE : SC_MAXIMIZE, 0);
                return 0;
            }
            state->maxBtnPressed.store(false, std::memory_order_relaxed);
            break;
        }

        case WM_NCMOUSELEAVE:
        case WM_CAPTURECHANGED: {
            state->maxBtnPressed.store(false, std::memory_order_relaxed);
            break;
        }

        case WM_NCDESTROY: {
            RemoveWindowSubclass(hwnd, WinFrameSubclassProc, uIdSubclass);
            delete state;
            return DefSubclassProc(hwnd, uMsg, wParam, lParam);
        }
    }

    return DefSubclassProc(hwnd, uMsg, wParam, lParam);
}

} // namespace

__declspec(dllexport) void* lt_winframe_install(const char* titleUtf8, int minWidthDp, int minHeightDp) {
    if (!titleUtf8 || !*titleUtf8) return nullptr;
    std::wstring wTitle = Utf8ToWide(titleUtf8);
    if (wTitle.empty()) return nullptr;

    FindOwnedWindowParam search{GetCurrentProcessId(), wTitle, nullptr};
    EnumWindows(FindOwnedWindowProc, reinterpret_cast<LPARAM>(&search));
    HWND hwnd = search.found ? search.found : FindWindowW(nullptr, wTitle.c_str());
    if (!hwnd || !IsWindow(hwnd)) return nullptr;

    // Ensure native resizable + maximizable frame styles while keeping client area frameless via WM_NCCALCSIZE.
    LONG_PTR style = GetWindowLongPtrW(hwnd, GWL_STYLE);
    style &= ~static_cast<LONG_PTR>(WS_POPUP);
    style |= static_cast<LONG_PTR>(WS_CAPTION | WS_THICKFRAME | WS_MAXIMIZEBOX | WS_MINIMIZEBOX | WS_SYSMENU);
    SetWindowLongPtrW(hwnd, GWL_STYLE, style);

    // Windows 11 rounded corners + 1px DWM frame extension for native drop shadow & smooth animations.
    const DWORD roundPref = 2; // DWMWCP_ROUND
    DwmSetWindowAttribute(hwnd, 33 /* DWMWA_WINDOW_CORNER_PREFERENCE */, &roundPref, sizeof(roundPref));
    const MARGINS margins{0, 0, 1, 0};
    DwmExtendFrameIntoClientArea(hwnd, &margins);

    auto* state = new WinFrameState();
    state->hwnd = hwnd;
    if (minWidthDp > 0) state->minWidthDp.store(minWidthDp, std::memory_order_relaxed);
    if (minHeightDp > 0) state->minHeightDp.store(minHeightDp, std::memory_order_relaxed);

    if (!SetWindowSubclass(hwnd, WinFrameSubclassProc, kWinFrameSubclassId, reinterpret_cast<DWORD_PTR>(state))) {
        delete state;
        return nullptr;
    }

    SetWindowPos(
        hwnd,
        nullptr,
        0, 0, 0, 0,
        SWP_FRAMECHANGED | SWP_NOMOVE | SWP_NOSIZE | SWP_NOZORDER | SWP_NOACTIVATE);
    return state;
}

__declspec(dllexport) void lt_winframe_update_metrics(
    void* ptr,
    int titleBarHeightDp,
    int dragLeftDp,
    int dragRightDp,
    int minL, int minT, int minR, int minB,
    int maxL, int maxT, int maxR, int maxB,
    int closeL, int closeT, int closeR, int closeB
) {
    if (!ptr) return;
    auto* state = static_cast<WinFrameState*>(ptr);
    if (titleBarHeightDp > 0) state->titleBarHeightDp.store(titleBarHeightDp, std::memory_order_relaxed);
    state->dragLeftDp.store(dragLeftDp, std::memory_order_relaxed);
    state->dragRightDp.store(dragRightDp, std::memory_order_relaxed);
    state->minL.store(minL, std::memory_order_relaxed);
    state->minT.store(minT, std::memory_order_relaxed);
    state->minR.store(minR, std::memory_order_relaxed);
    state->minB.store(minB, std::memory_order_relaxed);
    state->maxL.store(maxL, std::memory_order_relaxed);
    state->maxT.store(maxT, std::memory_order_relaxed);
    state->maxR.store(maxR, std::memory_order_relaxed);
    state->maxB.store(maxB, std::memory_order_relaxed);
    state->closeL.store(closeL, std::memory_order_relaxed);
    state->closeT.store(closeT, std::memory_order_relaxed);
    state->closeR.store(closeR, std::memory_order_relaxed);
    state->closeB.store(closeB, std::memory_order_relaxed);
}

__declspec(dllexport) void lt_winframe_uninstall(void* ptr) {
    if (!ptr) return;
    auto* state = static_cast<WinFrameState*>(ptr);
    HWND hwnd = state->hwnd;
    if (hwnd && IsWindow(hwnd)) {
        RemoveWindowSubclass(hwnd, WinFrameSubclassProc, kWinFrameSubclassId);
    }
    delete state;
}

} // extern "C"
