# Own

<img src="docs/assets/own-icon.png" width="120" alt="Own icon" />

Own 是基于 wx-enh 3.0.7 / Code44 继续开发的个人微信增强模块。当前版本为 **1.0.1 / Code2**，安装包和源码 namespace 均使用 **`dev.own`**，仅支持 ARM64 微信进程与 libxposed API102。

1.0.1 参考 [Hchat-alt-entry](https://github.com/Hchat-dev/Hchat-alt-entry) 的跨版本工作方式：模块入口允许未知微信版本进入，每项功能按字符串特征、结构与调用关系独立定位，唯一合同匹配后安装；找不到或存在歧义时只跳过相关能力。不会承诺未来版本自动全部兼容。实际执行结果见 [1.0.1 验证记录](docs/OWN_101_VALIDATION.md)，来源和改造见 [跨版本设计](docs/OWN_101_CROSS_VERSION.md)。1.0.0 的 81 独立静态绑定和验收记录仍保留用于追溯。

## 版本适配

| 微信 | 版本代码 | 状态 |
|---|---:|---|
| 8.0.81 | 3220 | 真实 APK 特征/调用链检查通过，保留已知绑定快速路径；未做真机验收 |
| 8.0.80 | 3220 | 同组动态特征在真实 APK 中核对；未做本轮真机验收 |
| 8.0.78 | 3180 | 同组动态特征在真实 APK 中核对；未做本轮真机验收 |
| 其它/未来版本 | 不固定 | 允许加载入口并逐项发现；没有唯一目标的相关功能跳过，未取得对应 APK 或设备时不标记已兼容 |

已知 profile 仍同时校验版本名称和 Code，避免把 80/81 的混淆类型混用；profile 未匹配不会再让整个模块退出。稳定入口、缓存描述符和每项方法仍分别校验，保留 `com.tencent.mm` 包名、主进程/精确 `appbrand0`–`appbrand4`、64 位和框架身份保护。模块不会为适配自动启用插件、发送消息或执行微信账号操作。

本轮不用 DexClub；本地检查脚本读取 Manifest、DEX、参数、字段和调用链。目标微信 APK 保留在本机被忽略的 `WX/` 中，不提交到 GitHub。

## 项目身份与旧插件

- 应用名称、设置入口、源码、资源和自有崩溃 JNI 使用 Own / `dev.own`。
- 新签名独立于旧项目。更改包名后不能直接覆盖安装旧模块；测试时只启用一个模块作用于微信。
- `h.Hchat.*`、`dev.wxenh.*`、`dev.yoo.*` 的已知模块类名经受限源码、反射和 DEX 兼容入口转换到新 API；不会改写用户插件原文件、普通字符串、第三方类型或 SO。
- 新配置写入宿主私有 `Own/`；插件目录使用宿主媒体根下的 `Own/脚本插件`。旧 Yoo/Hchat 来源只复制缺失项，新目录内容优先、旧源保留。具体边界见 [兼容说明](docs/OWN_PLUGIN_COMPATIBILITY.md)。
- 任意第三方 JNI、自校验、模块私有实现依赖和所有历史插件不作无条件兼容承诺。

## 本机开发与构建

在 Windows DSH 打开本仓库；读取 [AI 操作要求](AGENTS.md) 与 [开发教程](docs/AI_CODING_TUTORIAL.md)。`Start-OwnDev.cmd` 打开本项目环境。本机工具、缓存、签名和目标 APK 不进入源码提交。

| 工具 | 版本 |
|---|---|
| JDK / JVM target | 21 |
| Gradle / AGP | 9.7.1 / 9.4.1 |
| Kotlin Compose / Compose | 2.4.20 / 1.12.0 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 27 |
| ABI | arm64-v8a |
| Release | R8 与资源压缩开启 |

显式构建入口：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\.dev-tools\Invoke-OwnBuild.ps1 -Mode Release -UseLocalProtectedPassword
```

`-UseLocalProtectedPassword` 仅适用于已经在本机创建并由 Windows 当前用户保护的 Own 独立签名。交互式自建签名可不传此开关。密码不放在参数、Git、日志或对话中。新自有 native 库可用 `scripts/Build-OwnCrashNative.ps1` 及 Android NDK 重建。

首次构建可能需要从项目声明的 Maven 源下载依赖；不宣称全量离线可构建。

## 项目资料

- [更新日志](CHANGELOG.md)
- [1.0.1 跨版本设计](docs/OWN_101_CROSS_VERSION.md)
- [1.0.1 验证记录](docs/OWN_101_VALIDATION.md)
- [1.0.0 历史验证记录](docs/OWN_100_VALIDATION.md)
- [81 APK 静态证据](docs/WECHAT_8081_STATIC_EVIDENCE.md)
- [旧插件兼容边界](docs/OWN_PLUGIN_COMPATIBILITY.md)
- [脚本 API](docs/SCRIPT_PLUGIN_API.md)
- [微信 API](docs/WECHAT_APIS.md)
- [GitHub 项目](https://github.com/YooShare/Own)

wx-enh 的历史资料用于追溯实现和证据，不能作为 Own 本轮验收。原有版权、第三方许可证和来源信息继续保留。应用不提供已裁剪的插件 Agent、在线市场或终端入口。
