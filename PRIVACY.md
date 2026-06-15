# 隐私说明

Token Dashboard 是本地优先应用，不提供云端同步服务，不自建后端服务器。

## 本地保存的数据

应用会在设备本地保存以下信息：

- 站点名称、API 查询地址、请求方式和字段映射配置
- API Key
- DeepSeek userToken
- 中转站 session cookie / user id
- 最近一次查询到的余额、用量、花费、缓存命中率和原始响应
- 充值倍率、余额预警阈值等本地设置

其中 API Key、Token、Cookie 等敏感信息使用 AndroidX Security Crypto 加密后存储在本机。

## 网络请求

应用只会在以下场景发起网络请求：

- 查询用户配置的 API 地址
- DeepSeek 官方账户信息接口
- 用户在内置 WebView 中打开并登录的站点

应用不会把你的数据上传到项目作者或第三方统计服务器。

## 使用提醒

请妥善保管自己的 API Key、Token 和登录态。使用内置 WebView 或 API 查询功能时，请遵守对应平台的服务条款与安全规范。
