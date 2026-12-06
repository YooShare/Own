# Own 工作区与交付状态

> 1.0.1 / Code2 当前更新：已经完成取消固定版本整模块拒载、按能力动态定位、完整缓存schema、逐项失败隔离与本轮Release/R8构建。沿用1.0.0独立证书；最终APK4,404,019字节、SHA-256 `e65de121933b301043e1a72b8bf54dcd86cd0bd1b641dd73c7cdfef2d0493cf6`。13个整合runner与额外resolver生命周期13断言通过，最终签名/结构检查通过。当前细节见 [1.0.1验证记录](docs/OWN_101_VALIDATION.md) 与 [跨版本设计](docs/OWN_101_CROSS_VERSION.md)。未知版本可加载不代表未来全部功能兼容；仍待设备验收。下文为1.0.0交付时的历史状态。

更新日期：2026-12-07。唯一工作区 `E:\deepseek\Own`；继承来源 wx-enh 3.0.7 / Code44，基线提交 `a3c416c589a6da665ef118b0bf2da4d9681b56bf`。

## 本轮已经完成

- 清理失败的 DexClub MCP 源码、专属 Gradle 缓存、MSYS2 目录及原为它安装的 CMake/NDK；没有保存失效 MCP 连接。本轮使用本地 SDK 与受限 DEX 脚本取证。
- 真实微信 APK 核验为 `8.0.81 / 3220 / arm64-v8a`；18 DEX，SHA-256 见 [主证据](docs/WECHAT_8081_STATIC_EVIDENCE.md)。与 80 同为 Code3220，仍建立独立 profile。
- 新项目 `Own 1.0.0 / Code1`，applicationId 和 namespace 为 `dev.own`，框架入口 `dev.own.runtime.OwnModule`。
- 自有源码/资源迁名，旧插件 namespace、AST/反射/DEX 和数据根通过限定兼容入口承接。新配置/插件写入 Own；旧源保留，目标优先。见 [兼容边界](docs/OWN_PLUGIN_COMPATIBILITY.md)。
- 深蓝与薄荷青 Own 图标已接入；更新日志使用分类条目并只记录本轮真实实施内容。
- 根据用户要求创建全新 Own RSA3072 独立签名，私钥及 Windows 保护密码仅在本机保存，不复用旧项目签名、不提交或上传秘密材料。
- 自有 `libown_crash.so` 已使用官方 NDK 重建，并核验新 JNI owner、ELF64/AArch64 和 16 KiB 页对齐。
- 首轮和最终增量 Release 均成功，R8 与资源压缩开启。最终 APK 的包/版本、v2 签名、13 个动态入口类、5 个 ARM64 库和新 JNI 符号检查通过。

## 最终 APK

- 本机产物：`dist/Own-1.0.0.apk`，4,392,772 字节。
- 包/版本：`dev.own / 1.0.0 / Code1`。
- SHA-256：`4336a198c792c95320f132597e23c1ca83e40ea8ed3e89dbdd5ebbf6a24c312b`。
- 新证书 SHA-256：`f431a4ab265ba2bd10b6aff818ee998fb04bf31f8ac39777ddf4e4762b96e494`。
- 完整结果：[1.0.0 验证记录](docs/OWN_100_VALIDATION.md)、[机器可读 APK 检查](evidence/own-1.0.0/apk-validation.json)。

## 工具、Git 与边界

本项目独立 SDK/Gradle/临时目录仍在 `.dev-tools`，JDK21 通过已有本机目录联接引用。NDK28.2 为 Own 自有 native 重建所需；不需要 DexClub/CMake/MSYS2 服务。Gradle 按正常项目声明下载依赖，不宣称首次完全离线可构建。

`origin` 指向 `https://github.com/YooShare/Own.git`，主分支 `main`。用户已要求首次源码上传和 APK 附件上传；实际远端 SHA 与下载结果由交付时回读核对。工作流、目标微信 APK、SDK/缓存、本机配置、签名、密码和日志不进入源码提交，APK 通过 GitHub Release 附件交付。

本轮合成检查与平台受限失败项均列于验证记录：迁移 10 项、DEX 缓存 1 项因 Windows 无 symlink 创建权限失败，没有跳过或改写为通过。Rust/JNI 运行时套件与设备验收未执行。所有静态或构建结论都不等于微信8.0.81全功能真机兼容；附件按预发布标注。
