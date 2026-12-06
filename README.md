# Listen Time

[![CI](https://github.com/marckuku/listen-time/actions/workflows/android.yml/badge.svg)](https://github.com/marckuku/listen-time/actions/workflows/android.yml)
[![Release](https://img.shields.io/github/v/release/marckuku/listen-time?include_prereleases)](https://github.com/marckuku/listen-time/releases)
[![License](https://img.shields.io/github/license/marckuku/listen-time)](LICENSE)

听书与听歌合一的 Android 应用，Kotlin + Jetpack Compose + Material 3。

听书部分是 [XMPlus](https://github.com/teikengstudio/XMPlus)（Flutter）的原生重写；听歌部分是兼容 [MusicFree](https://github.com/maotoumao/MusicFree) 插件的插件化平台。两者共用播放器、下载管理与界面语言。

## 功能

**听书**

- 账号登录：短信验证码、口令登录、多账号与主账号切换
- 发现、分类、榜单、搜索、热词，专辑详情与声音列表
- 播放：倍速、定时关闭、跳过片头片尾、书签、评论、文稿、记忆上次位置
- 听时账本：免费额度与付费时长的扣减、补记与自动领取奖励
- 整专辑离线下载，限速重试、断点续传与存储管理

**听歌**

- 导入 MusicFree 插件（`.js`），插件安装、订阅、更新、启用与排序
- 浏览、搜索、歌单、专辑与歌手页，音质选择与播放模式
- 歌词、播放队列、本地歌单（我喜欢与自建歌单）、收藏歌单
- 歌曲下载与标签写入

**通用**

- 内容偏好：听书或音乐优先，底部栏与「听过」随之排序
- 外观：明暗主题、九种主题色与自定义取色、纯黑、字号、壁纸取色
- 应用内检查更新与安装，开源许可清单

## 下载安装

从 [Releases](https://github.com/marckuku/listen-time/releases) 下载最新 APK。

- Android 8.0（API 26）及以上
- 通用 APK，含 arm64-v8a、armeabi-v7a、x86 与 x86_64 的动态库
- 应用内可检查更新；更新包会校验大小与 SHA-256 后才交给系统安装

## 插件

音乐功能需要自行导入 MusicFree 插件（`.js` 文件）。本应用不内置、不推荐、不提供任何插件或订阅地址，音频内容来自插件声明的平台。

插件的运行环境内置了 MusicFree 同款的 npm 依赖（axios、cheerio、crypto-js、dayjs、qs、he、webdav 等），因此按 MusicFree 接口编写的插件无需改动即可运行。

## 构建

需要 JDK 17 以上（推荐 25）与 Android SDK 37。

```bash
./gradlew assembleDebug
```

产物在 `app/build/outputs/apk/debug/`。

发布签名从 `keystore.properties`（本地）或环境变量 `KEYSTORE_FILE` / `STORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`（CI）读取；两者都没有时构建仍会成功，但产物未签名。

插件运行时已把打包结果提交在 `core/plugin/src/main/assets/musicfree/packages.js`，因此构建应用不需要 Node。需要更新其中的依赖时才运行：

```bash
cd tools/plugin-runtime
npm ci && npm run build
```

## 项目结构

```
app/                    界面、导航、设置与更新
core/designsystem/      主题、排版与通用组件
core/model/             数据模型
core/protocol/          听书协议：签名、加解密与请求
core/account/           账号、登录与听时账本
core/data/              发现、搜索、专辑等内容接口
core/media/             播放器、进度、历史与书签
core/download/          下载管理
core/plugin/            MusicFree 插件运行时（QuickJS）
tools/plugin-runtime/   插件运行时 JS 依赖的打包脚本
```

## 参与

- 问题与建议提 [Issues](https://github.com/marckuku/listen-time/issues)
- 代码改动请从 `dev` 分支发起 Pull Request，并保证 `./gradlew checkUiText lint assembleDebug` 通过
- 界面文案需要同时提供英文与简体中文（`values/` 与 `values-zh/`）

## 社区支持 
- [LINUX DO](https://linux.do/)：交流使用经验、反馈问题与建议。

## 许可

[AGPL-3.0-or-later](LICENSE)。

本项目是 [XMPlus](https://github.com/teikengstudio/XMPlus)、[MusicFree](https://github.com/maotoumao/MusicFree) 与 [Ximalaya-Downloader-Next](https://github.com/sld272/Ximalaya-Downloader-Next) 的移植与重写，上游署名见 [NOTICE](NOTICE)。应用内的「关于 → 开源许可」列出了随应用分发的全部第三方许可全文。
