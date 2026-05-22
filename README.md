# Trilium Nova

[English](README.en.md)

Trilium Nova 是一个面向
[TriliumNext/Trilium](https://github.com/TriliumNext/Trilium)
的现代 Android 客户端原型。它基于 Trilium ETAPI 工作，采用“在线优先 + 最近内容本地缓存”的方式，目标是提供更符合现代移动端审美和交互习惯的 Trilium 使用体验。

## 功能特性

- 支持使用 ETAPI token 连接，也支持 Trilium 密码登录，并可输入可选 2FA 验证码。
- 浏览笔记树，按需懒加载子笔记。
- 通过 ETAPI 搜索笔记。
- 打开当天日历笔记。
- 使用加固后的 WebView 阅读笔记，并支持文本笔记内联编辑。
- 新建子笔记和删除笔记。
- 本地缓存最近打开的笔记。
- Material 3 界面，支持浅色/深色主题和中文/英文语言选项。

## 技术栈

- Kotlin
- Jetpack Compose 和 Material 3
- Room
- DataStore
- OkHttp
- kotlinx.serialization
- Android Keystore，用于 ETAPI token 加密存储

## 环境要求

- Android Studio
- JDK 21，或 Android Studio 自带的 JBR
- Android SDK API 36+
- 已启用 ETAPI 的 Trilium 服务端

## 构建

```powershell
.\gradlew.bat :app:assembleDebug
```

运行检查：

```powershell
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest
```

安装 debug 包到已连接设备：

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## GitHub Actions 自动发布

仓库包含两条 GitHub Actions 工作流：

- `Android CI`：在 push 到 `main` 或提交 PR 时运行 debug 构建、lint 和单元测试，并上传 debug APK artifact。
- `Android Release`：推送 `v*` tag 或手动运行 workflow 时构建 release APK，创建 GitHub Release 并上传 APK。

发布一个新版本：

```powershell
git tag v0.1.0
git push origin v0.1.0
```

APK 签名是可选的。若配置了签名 secrets，Release 会上传签名后的 release APK；若未配置，Release 会上传可安装的 debug APK，适合早期测试分发。

若需要正式签名包，请在 GitHub 仓库的 `Settings -> Secrets and variables -> Actions` 中配置：

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

生成 `ANDROID_KEYSTORE_BASE64` 的 PowerShell 示例：

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")) | Set-Content keystore.base64
```

## 安全说明

- ETAPI token 不会硬编码进源码。token 由用户输入，并使用 Android Keystore 加密保存。
- release/main 网络安全配置默认禁止明文 HTTP；debug 源集允许明文 HTTP，方便本地开发测试。
- 退出登录会清除本机保存的连接凭据、最近笔记缓存、搜索历史和笔记树展开状态。
- Android 备份已禁用，备份规则也排除了本地数据库和偏好设置。

## 当前状态

这是一个早期可用版本，重点覆盖核心 ETAPI 工作流，而不是实现 Trilium 的完整同步协议。受保护笔记和复杂笔记类型在当前版本中只读，或暂不支持编辑。
