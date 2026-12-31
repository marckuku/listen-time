package io.github.marckuku.listentime.desktop

import java.awt.Window
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.io.File

/** Classified user file drop intent for `.js` plugins, `.json` book sources, `.txt`/`.epub` books, and `.zip` backups. */
sealed interface DroppedFileIntent {
    val file: File

    data class MusicPlugin(override val file: File) : DroppedFileIntent
    data class BookSource(override val file: File) : DroppedFileIntent
    data class LocalBook(override val file: File) : DroppedFileIntent
    data class BackupArchive(override val file: File) : DroppedFileIntent
    data class Unsupported(override val file: File) : DroppedFileIntent
}

fun classifyDroppedFile(file: File): DroppedFileIntent = when (file.extension.lowercase()) {
    "js" -> DroppedFileIntent.MusicPlugin(file)
    "json" -> DroppedFileIntent.BookSource(file)
    "txt", "epub" -> DroppedFileIntent.LocalBook(file)
    "zip" -> DroppedFileIntent.BackupArchive(file)
    else -> DroppedFileIntent.Unsupported(file)
}

/** Installs an AWT file drag-and-drop receiver onto the desktop [window]. */
fun installFileDropTarget(
    window: Window,
    onFilesDropped: (List<DroppedFileIntent>) -> Unit,
): DropTarget {
    val listener = object : DropTargetAdapter() {
        @Suppress("UNCHECKED_CAST")
        override fun drop(dtde: DropTargetDropEvent) {
            runCatching {
                dtde.acceptDrop(DnDConstants.ACTION_COPY)
                val transferable = dtde.transferable
                if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
                    val intents = files.orEmpty()
                        .filter { it.isFile }
                        .map(::classifyDroppedFile)
                    if (intents.isNotEmpty()) {
                        onFilesDropped(intents)
                    }
                    dtde.dropComplete(true)
                } else {
                    dtde.dropComplete(false)
                }
            }.onFailure {
                runCatching { dtde.dropComplete(false) }
            }
        }
    }
    return DropTarget(window, DnDConstants.ACTION_COPY, listener, true)
}
