# Token Dashboard

Token Dashboard 是一个本地优先的 Android 应用，用来集中查看 DeepSeek 官方与各类 New API / One API 中转站的余额、Token 消耗、花费金额和缓存命中率。

这是项目的首个正式开源版本 `v1.0.0`。此前版本仅用于个人手机测试，不作为公开版本记录。

## 功能亮点

- 多站点管理：支持添加、编辑、删除和拖拽排序 API 服务商。
- 自定义字段映射：可为不同平台配置余额、Token 总量、花费、缓存读取 Token 的 JSON 路径。
- 智能字段识别：填写 API 地址和 Key 后自动请求接口并列出可用字段。
- 缓存命中率自动计算：通过 `缓存读取路径 / Token 总量路径` 计算展示。
- 充值倍率换算：支持按站点设置倍率，统一以人民币 `¥` 展示余额和花费。
- 独立卡片刷新：每张站点卡片可单独刷新，其他卡片保持原状态。
- DeepSeek 官方支持：内置 WebView 登录获取 userToken，并查询账户余额和用量。
- 中转站账户支持：支持 WebView 获取 session cookie，并查询 New API 自身账户信息。
- 本地离线缓存：Room 持久化保存最近一次结果，离线也能查看。
- 本地加密存储：API Key、Token、Cookie 等敏感配置通过 AndroidX Security Crypto 保存在本机。
- Material Design 3 深色仪表盘界面。

## 技术栈

- Kotlin
- Jetpack Compose
- Material Design 3
- Retrofit + OkHttp
- Room
- AndroidX Security Crypto
- minSdk 26，支持 Android 8.0+

## 从源码构建

需要准备：

- JDK 17 或更高版本
- Android SDK 35
- Android Studio 或命令行 Gradle 环境

构建调试包：

```bash
./gradlew assembleDebug
```

构建未签名 release 包：

```bash
./gradlew assembleRelease
```

如果要发布自己的 APK，请使用自己的 keystore 进行签名。不要复用或提交本地签名文件。

## 隐私与安全

Token Dashboard 没有自建服务器，也不会主动上传你的站点配置、API Key、Token 或 Cookie。应用只会请求你配置的 API 地址，以及 DeepSeek 官方相关接口。详细说明见 [PRIVACY.md](PRIVACY.md)。

请确保你对各服务商账户、API Key 和登录态的使用符合对应平台的服务条款。

## 许可证

本项目基于 [MIT License](LICENSE) 开源。
