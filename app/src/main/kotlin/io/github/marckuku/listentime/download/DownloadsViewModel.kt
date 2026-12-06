package io.github.marckuku.listentime.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.marckuku.listentime.XmApplication
import io.github.marckuku.listentime.core.download.DownloadManager
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.download.DownloadTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The 下载 tab: the task list, the free space, and the buttons that change them. */
class DownloadsViewModel(private val manager: DownloadManager) : ViewModel() {
    val tasks: StateFlow<List<DownloadTask>> = manager.list

    /** Free space in the download folder, read again whenever an episode finishes or is deleted. */
    val freeBytes: StateFlow<Long?> = manager.list
        .map { list -> list.filter { it.state == DownloadState.Completed }.map { it.trackId } }
        .distinctUntilChanged()
        .map<List<String>, Long?> { manager.freeBytes() }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pause(trackId: String) = change { manager.pause(trackId) }

    fun resume(trackId: String) = change { manager.resume(trackId) }

    fun cancel(trackId: String) = change { manager.cancel(trackId) }

    fun delete(trackId: String) = change { manager.delete(trackId) }

    fun deleteAlbum(albumId: String) = change { manager.deleteAlbum(albumId) }

    fun pauseAll() = change { manager.pauseAll() }

    fun resumeAll() = change { manager.resumeAll() }

    fun cancelAll() = change { manager.cancelAll() }

    /** Runs a change; a failure is left to the task list, which keeps showing what the manager settled on. */
    private fun change(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Nothing to report: the row still shows its last state, and the action can be tried again.
            }
        }
    }

    companion object {
        fun factory(app: XmApplication) = viewModelFactory { initializer { DownloadsViewModel(app.downloads) } }
    }
}
