package io.github.marckuku.listentime.core.platform

import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val MonotonicOrigin = TimeSource.Monotonic.markNow()

fun monotonicNanos(): Long = MonotonicOrigin.elapsedNow().inWholeNanoseconds

fun monotonicMillis(): Long = monotonicNanos() / 1_000_000L

fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

@OptIn(ExperimentalUuidApi::class)
fun randomUuid(): String = Uuid.random().toString()
