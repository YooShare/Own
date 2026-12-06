## Own 1.0.0

- [适配] 针对真实微信 8.0.81 / 3220 / ARM64 APK 建立独立绑定，覆盖消息存储、聊天绑定、原生引用、朋友圈路由、扫码和视频号详情合同。
- [修复] 按版本名称与 Code 精确分派，避免 8.0.80 与 8.0.81 同为 3220 时误用签名。
- [修复] 更正 81 原生消息服务的接口实参，读取原 row 排序时间时避开分享消息的显示时间 override。
- [重构] 新项目安装标识、namespace、源码、自有资源与入口使用 `dev.own` / Own，版本重新从 1.0.0 / Code1 开始。
- [兼容] 承接已知 Hchat、Wx-enh、Yoo 插件的源码、反射、AST、DEX 与保留变量；旧、新配置名称共享 Own 存储，双旧源只导入缺失项并保留原文件。
- [界面] 采用深蓝与薄荷青的 Own 图标，更新导出名称、可达菜单和项目链接。
- [构建] 使用全新 Own RSA3072 独立证书，保留 Release/R8 与资源压缩；自有 crash JNI 重建为 `libown_crash.so` 并核验 16 KiB 页对齐。

APK：`dev.own / 1.0.0 / Code1`；4,392,772 字节；仅 arm64-v8a / libxposed API102。

SHA-256：`4336a198c792c95320f132597e23c1ca83e40ea8ed3e89dbdd5ebbf6a24c312b`

新证书 SHA-256：`f431a4ab265ba2bd10b6aff818ee998fb04bf31f8ac39777ddf4e4762b96e494`

这是预发布：本地静态合同、核心合成回归和签名 APK 检查已完成；尚未在目标设备验证 ART/Tinker、UI/IME、真实聊天/SNS/扫码、Finder 响应或具体第三方插件。迁移/DEX 缓存中共 11 个符号链接用例因 Windows 权限失败，未跳过、未记为通过。Rust/JNI 插件运行时套件本轮未执行。

Own 使用新包名和新证书；设备测试时仅启用一个模块作用于微信，并彻底重启微信。新配置/插件写入 Own 目录，旧源保留；不保证跨应用私有沙箱或任意 JNI 插件的自动迁移。

[完整验证记录](https://github.com/YooShare/Own/blob/v1.0.0/docs/OWN_100_VALIDATION.md) · [81 静态合同证据](https://github.com/YooShare/Own/blob/v1.0.0/docs/WECHAT_8081_CONTRACTS.md) · [旧插件兼容边界](https://github.com/YooShare/Own/blob/v1.0.0/docs/OWN_PLUGIN_COMPATIBILITY.md)
