package io.github.marckuku.listentime.core.protocol

import io.github.marckuku.listentime.core.model.Track
import java.io.File
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

/** JVM/Android compatibility accessors preserving existing Media3 & DownloadManager call sites. */
val PlaybackAuthorization.localFile: File?
    get() = localPath?.let(::File)

fun PlaybackAuthorization.Companion.offline(
    track: Track,
    file: File,
    accountIdentity: String,
    credentialsVersion: String?,
): PlaybackAuthorization = offlinePath(track, file.absolutePath, accountIdentity, credentialsVersion)

fun validatePlaybackUrl(raw: String): HttpUrl = validatePlaybackUrlString(raw).toHttpUrl()
