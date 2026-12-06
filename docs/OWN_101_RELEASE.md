## Own 1.0.1

- [适配] 移除固定微信版本的整模块拒载，未知版本可进入初始化；保留微信包名、精确进程、64位和框架身份校验。
- [适配] 聊天绑定、引用、SNS路由、扫码与本地消息采用特征、结构和调用/字段关系定位。已知合同校验后复用，变化时独立发现。
- [修复] 一个功能或公共API初始化、开关检查、安装、预热失败时继续其余项目；未匹配或歧义仅跳过相关能力。
- [修复] 缓存严格区分宿主版本、clientVersion、已加载补丁、APK时间与全部schema；描述符由当前ClassLoader重解析，避免复用错误目标。
- [优化] 有效缓存命中不重搜；明确无匹配停止本轮重试，加载异常/依赖未就绪保留有限重试；新增DEX查询不会进入主线程或触摸回调。
- [适配] 视频号详情只在完整34槽结构、角色和原生mask调用关系明确时动态发现，未知形状不猜参数。
- [构建] 版本1.0.1 / Code2，沿用Own 1.0.0独立证书和`dev.own`包名，可同签名覆盖升级；Release/R8及资源压缩开启。

参考研究：Hchat-dev/Hchat-alt-entry，固定提交`b9863a7be030823f1d53ec0f1db69b07c4d74fec`。本轮未修改或构建参考仓库。

实际验证：本机微信78/80/81的同组特征静态核验通过；真实Java/Kotlin定位helper与缓存/逐项失败注入回归通过，最终13个整合runner均退出0，另有主resolver生命周期13断言通过。Release和最终APK结构/签名/R8检查通过。

APK：`dev.own / 1.0.1 / Code2`；仅arm64-v8a / libxposed API102；4,404,019字节。

SHA-256：`e65de121933b301043e1a72b8bf54dcd86cd0bd1b641dd73c7cdfef2d0493cf6`

证书SHA-256：`f431a4ab265ba2bd10b6aff818ee998fb04bf31f8ac39777ddf4e4762b96e494`

**这是预发布。未知版本允许加载、逐项尝试，不等于未来更新全部自动兼容。** 微信改变锚点、方法形状或语义时相关能力会跳过，仍需重新取证。ART/Tinker、UI/IME、聊天/SNS/扫码/Finder真实行为和具体用户插件尚无本轮设备验收。保留当前十四项产品范围，没有重新开放隐藏的Agent/市场/终端或收藏表情上限入口。

[跨版本设计](https://github.com/YooShare/Own/blob/v1.0.1/docs/OWN_101_CROSS_VERSION.md) · [本轮验证](https://github.com/YooShare/Own/blob/v1.0.1/docs/OWN_101_VALIDATION.md) · [旧插件边界](https://github.com/YooShare/Own/blob/v1.0.1/docs/OWN_PLUGIN_COMPATIBILITY.md)
