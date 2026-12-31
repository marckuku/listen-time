package io.github.marckuku.listentime.core.plugin

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.platform.wrapOkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Android compatibility factory preserving existing XmApplication construction without changes. */
fun PluginManager(context: Context, client: OkHttpClient): PluginManager {
    val appContext = context.applicationContext
    return PluginManager(
        filesDirPath = appContext.filesDir.absolutePath,
        httpClient = wrapOkHttpClient(client),
        assetLoader = { path ->
            runCatching { appContext.assets.open(path).use { it.readBytes().decodeToString() } }
                .getOrElse { loadBundledPluginAsset(path) }
        },
    )
}

/** Android compatibility factory wiring ConnectivityManager into [MusicSources]. */
fun MusicSources(
    context: Context,
    manager: PluginManager,
    catalog: MusicCatalog = MusicCatalog(manager),
    localFile: (MusicItem) -> File? = { null },
): MusicSources {
    val appContext = context.applicationContext
    val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    return MusicSources(
        filesDirPath = appContext.filesDir.absolutePath,
        manager = manager,
        catalog = catalog,
        isOffline = {
            if (connectivity == null) {
                false
            } else {
                try {
                    connectivity.getNetworkCapabilities(connectivity.activeNetwork)
                        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true
                } catch (_: SecurityException) {
                    false
                }
            }
        },
        localFilePath = { song -> localFile(song)?.absolutePath },
    )
}

/** Android compatibility factory preserving existing MusicLyrics construction. */
fun MusicLyrics(
    context: Context,
    manager: PluginManager,
    catalog: MusicCatalog = MusicCatalog(manager),
    client: OkHttpClient = OkHttpClient.Builder().callTimeout(4, TimeUnit.SECONDS).build(),
): MusicLyrics {
    val appContext = context.applicationContext
    return MusicLyrics(
        filesDirPath = appContext.filesDir.absolutePath,
        cacheDirPath = appContext.cacheDir.absolutePath,
        manager = manager,
        catalog = catalog,
        httpClient = wrapOkHttpClient(client),
    )
}
