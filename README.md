# Own

<img src="docs/assets/own-icon.png" width="120" alt="Own icon" />

Own 是基于 wx-enh 3.0.7 / Code44 继续开发的个人微信增强模块。新项目版本为 **1.0.0 / Code1**，安装包和源码 namespace 均使用 **`dev.own`**，仅支持 ARM64 微信进程与 libxposed API102。

本轮针对用户提供的 **微信 8.0.81 / versionCode 3220 / arm64-v8a** 完成静态逆向和对应源码适配。APK、构建与设备验证分开记录：**静态合同检查不等于所有功能已在真机运行通过**。本轮结果见 [验证记录](docs/OWN_100_VALIDATION.md) 和 [81 静态证据](docs/WECHAT_8081_STATIC_EVIDENCE.md)。

## 版本适配

| 微信 | 版本代码 | 状态 |
|---|---:|---|
| 8.0.81 | 3220 | 按真实 APK 建立独立绑定；真机、热更新及具体插件仍需验收 |
| 8.0.80 | 3220 | 保留独立历史 profile；本轮设备未测 |
| 8.0.78 | 3180 | 保留独立历史 profile；本轮设备未测 |

8.0.80 与 8.0.81 的 versionCode 相同，因此版本分派同时校验名称和代码；未知或错配版本失败关闭。仅接受 `com.tencent.mm` 主进程和精确的 `appbrand0`–`appbrand4` 进程，模块不会自动启用插件或执行微信操作。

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
- [1.0.0 验证记录](docs/OWN_100_VALIDATION.md)
- [81 APK 静态证据](docs/WECHAT_8081_STATIC_EVIDENCE.md)
- [旧插件兼容边界](docs/OWN_PLUGIN_COMPATIBILITY.md)
- [脚本 API](docs/SCRIPT_PLUGIN_API.md)
- [微信 API](docs/WECHAT_APIS.md)
- [GitHub 项目](https://github.com/YooShare/Own)

wx-enh 的历史资料用于追溯实现和证据，不能作为 Own 本轮验收。原有版权、第三方许可证和来源信息继续保留。应用不提供已裁剪的插件 Agent、在线市场或终端入口。
