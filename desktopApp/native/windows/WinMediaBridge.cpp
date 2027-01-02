#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0A00
#endif
#define WIN32_LEAN_AND_MEAN
#define NOMINMAX
#include <windows.h>
#include <unknwn.h>

#include <winrt/Windows.Foundation.h>
#include <winrt/Windows.Foundation.Collections.h>
#include <winrt/Windows.Media.Core.h>
#include <winrt/Windows.Media.Playback.h>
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

std::wstring Utf8ToWide(const char* s) {
    if (!s || !*s) return L"";
    int needed = MultiByteToWideChar(CP_UTF8, 0, s, -1, nullptr, 0);
    if (needed <= 1) return L"";
    std::wstring out(static_cast<size_t>(needed - 1), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, s, -1, out.data(), needed);
    return out;
}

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
        try {
            winrt::init_apartment(winrt::apartment_type::multi_threaded);
        } catch (const winrt::hresult_error&) {
            // Apartment may already be initialized.
        }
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

} // extern "C"
