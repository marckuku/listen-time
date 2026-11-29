# Listen Time

听书 + 听歌的 Android 应用，Kotlin + Jetpack Compose + Material 3。

- **听书**：喜马拉雅内容，账号、订阅、播放进度、听时账本、离线下载
- **听歌**：兼容 [MusicFree](https://github.com/maotoumao/MusicFree) 插件的音乐平台。应用本身不提供任何音乐源，导入插件后才有内容

## 状态

0.1.0，开发中。听书与音乐的主体功能可用，仍有部分功能在实现。

## 安装

从 [Releases](https://github.com/marckuku/listen-time/releases) 下载最新 APK 安装。

要求 Android 8.0（API 26）以上。

## 插件

音乐功能需要用户自行导入 MusicFree 插件（`.js` 文件）。本应用不内置、不推荐、不提供任何插件或订阅地址。

## 构建

需要 JDK 17 以上（推荐 25）与 Android SDK 37。

```bash
./gradlew assembleDebug
```

输出在 `app/build/outputs/apk/debug/`。

发布签名从 `keystore.properties`（本地）或环境变量 `KEYSTORE_FILE` / `STORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`（CI）读取，两者都没有时构建仍会成功，但产物未签名。

## 许可

AGPL-3.0-or-later，见 [LICENSE](LICENSE)。

本项目是 [XMPlus](https://github.com/teikengstudio/XMPlus)（听书）与 [MusicFree](https://github.com/maotoumao/MusicFree)（音乐与插件运行时）的移植，上游署名与授权说明见 [NOTICE](NOTICE)。
