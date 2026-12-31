package io.github.marckuku.listentime.core.data

import io.github.marckuku.listentime.core.account.AccountStore

/** Creates the platform-native encrypted credential store for Ximalaya accounts. */
expect fun createSecureAccountStore(directories: AppDirectories): AccountStore
