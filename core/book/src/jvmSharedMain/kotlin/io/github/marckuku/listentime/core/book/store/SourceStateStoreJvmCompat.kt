package io.github.marckuku.listentime.core.book.store

import java.io.File

fun SourceStateStore.init(dir: File) = initPath(dir.absolutePath)
