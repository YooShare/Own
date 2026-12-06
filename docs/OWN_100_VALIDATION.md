# Own 1.0.0 / Code1 验证记录

日期：2026-12-07；唯一源码工作区：`E:\deepseek\Own`。基线为 wx-enh 3.0.7 / Code44，历史提交 `a3c416c589a6da665ef118b0bf2da4d9681b56bf`。本项目使用独立初始 Git 历史；本轮结果不继承旧项目的构建或设备结论。

## 目标与实施

用户实际 APK 为微信 `com.tencent.mm / 8.0.81 / 3220 / arm64-v8a`，296,164,820 字节，SHA-256 `4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a`。SDK Manifest / v2 签名检查与局部 DEX 调用、字段、参数证据分别见 [主报告](WECHAT_8081_STATIC_EVIDENCE.md)、[专项合同](WECHAT_8081_CONTRACTS.md)。不用 DexClub，不读取账号/聊天/用户插件或预设。

- 8.0.81 使用独立 name/code profile，保留未知或错配版本保护；补消息存储与服务类型、adapter、ChatFooter 引用、SNS router、QBar 16 参数、Finder 34 参数 CGI。81 与 80 虽同为 Code3220，不复用彼此的混淆类型。
- 整合修正：原生 registry 实参是 `gt3.c4.class`，getter owner 是 `foundation.h2`；原 row 排序时间读取 private `field_createTime`，避开 `i9.getCreateTime()` 的分享时间 override。
- 安装 ID / namespace / 源码 / 框架入口 / 自有资源改为 Own / `dev.own`，1.0.0 / Code1；旧输入在源码、反射、AST、DEX 和数据迁移限定入口承接。已知历史 basename 的配置 API 入口先正规化，旧、新名称共享同一 Own 实例。
- 新配置根使用宿主 `Own/`，插件使用宿主媒体根 `Own/脚本插件`；目标优先，Yoo 其次，Hchat 最后，只补缺失项，保留源字节。
- 新图标为深蓝背景、薄荷青 O 形环；当前导出名称、项目链接和可达菜单使用 Own。版权、第三方 JNI 与历史证据不伪造迁名。

## 合成与静态检查实际结果

| 检查入口 | 实际结果 |
|---|---|
| `verify_wx8081_static_bindings.py` | 固定真实 APK 基础静态绑定 PASS，退出 0 |
| `verify_wx8081_contracts.py --jvm` | 专项静态 PASS；真实生产 Java 合同 fixture 74 断言通过 |
| `run_yoo_namespace_tests.py` | 27/27 通过 |
| `run_yoo_plugin_namespace_compat_tests.py` | 24/24 通过 |
| `run_plugin_compatibility_tests.py` | 5/5 通过 |
| `run_yoo_storage_tests.py` | Kotlin 2.4.20 / JDK21；17/17 通过，含先失败再修复的 3 个旧 basename 回归 |
| `run_plugin_dex_compat_tests.py` | 10/10 通过；包括旧 dev/yoo、dev/wxenh 外部类型及 schema v2-own |
| `run_yoo_migration_tests.py` | 执行 36；26 通过，10 因 Windows 无符号链接创建权限失败；没有跳过或声明全部通过 |
| `run_plugin_dex_cache_tests.py` | 执行 6；5 通过，1 因同一符号链接权限失败 |
| `run_product_contract_tests.py` | 13/13 通过；产品边界、QBar 来源规则与进程门 |
| `run_yoo_identity_tests.py` | 14 断言通过，真实身份与日志类 |
| `run_notice_fix_tests.py` | 22/22 通过，真实本地消息 API 与提示交付 helper，0 跳过 |
| `run_wx8080_binding_tests.py` | 78/80 独立 fixture 228 断言通过；不扩大为两版真机通过 |
| `run_module_resource_context_tests.py` | 10 个真实资源代码 JVM 边界场景通过 |

以上为合成临时目录/模拟宿主边界，不运行真实微信或用户插件。原生 Rust/JNI 插件运行时套件本轮未执行，不能用源码/DEX 测试代替它。

## 新签名与原生库

根据用户明确要求创建全新 Own 独立 RSA3072 证书。证书 SHA-256：

```text
f431a4ab265ba2bd10b6aff818ee998fb04bf31f8ac39777ddf4e4762b96e494
```

私钥和 Windows 当前账户保护的密码仅保存在本机签名目录，不进入源码、日志或上传。密码不出现在命令参数中。DPAPI 受本机 Windows 账户约束；更换电脑前由所有者自行备份和安全转移签名材料。

`Build-OwnCrashNative.ps1` 使用 Android NDK 28.2.13676358 重建 `libown_crash.so`，源码导出 `Java_dev_own_crash_NativeCrashBridge_nativeInstall`。ELF64/AArch64、16 KiB LOAD 对齐、SONAME、BIND_NOW 和无 RPATH/RUNPATH 检查通过。源码产物 SHA-256 `66113fc77adbd0ce9ce069ea408e29bca86101384c90859d84a56e8df358a41a`。最终打包的 native 再由 APK 检查器独立核验。

## Release 与 APK

首轮正式 Release/R8 构建成功（6 分 20 秒，52 个任务）；整合期间发现的服务接口、原始时间和配置别名修复后，最终增量 Release 再次成功（退出 0，2 分 58 秒，52 个任务：12 执行、40 up-to-date）。

| 最终 APK 检查 | 结果 |
|---|---|
| 产物 | `dist/Own-1.0.0.apk` |
| 包 / 版本 | `dev.own / 1.0.0 / Code1` |
| 大小 | 4,392,772 字节 |
| SHA-256 | `4336a198c792c95320f132597e23c1ca83e40ea8ed3e89dbdd5ebbf6a24c312b` |
| 签名 | apksigner v2 verify 通过；与上述新 Own 证书一致 |
| Xposed 入口 | `dev.own.runtime.OwnModule` |
| ABI | 仅 `arm64-v8a`，5 个 native 库 |
| R8 动态入口 | 13 个指定脚本/API/JNI/第三方 owner 在最终 DEX 中保留 |
| 旧项目类定义 | 最终 DEX 未发现 `dev.yoo` / `h.Hchat` / `dev.wxenh` 自有 class_def |
| 自有 JNI | 仅新 `Java_dev_own_crash_NativeCrashBridge_nativeInstall`，LOAD 对齐 16384 |

实际产物验证由 `verify_own_apk.py` 完成，完整机器可读结果见 [APK 检查报告](../evidence/own-1.0.0/apk-validation.json)。这是产物结构、签名与保留检查，不是安装或运行验收。

构建入口保留 R8 和资源压缩，未使用全包 keep 或无 R8 对照。既定入口跳过 `lintVitalAnalyzeRelease` 与 `checkReleaseAarMetadata`，不能宣称这两项完整检查已通过。编译包含继承源码的弃用、类型与可空性 warning，没有因为警告顺手改写无关功能。

## 复现与设备验收

1. 在 Windows 以本项目入口加载 JDK21 和项目独立 SDK/Gradle；运行上述检查脚本，确认具体退出码。
2. 只有显式要求后运行 `Invoke-OwnBuild.ps1 -Mode Release -UseLocalProtectedPassword`。
3. 用 `verify_own_apk.py` 核验实际产物，并对照证书和 SHA-256。
4. 设备上只启用 Own 一个模块作用于微信，再彻底重启目标微信；按开关分别测试设置入口、左滑引用/右滑复读、防撤回提示、SNS 页面/评论、相册与聊天图片扫码、Finder 真实响应和本地插件生命周期。

本轮不自动安装、启用模块、发送消息或操作账号。真实设备操作尚未执行；ART Hook、Tinker 热更新、ClassLoader 切换、微信存储持久化/通知刷新、UI/IME、账号切换、媒体上传、服务端响应及具体第三方插件仍未验收。81 原生双参数时钟未接入，使用规范化后的指定时间。

缓存继承代码会比较包体、版本、clientVersion、Tinker/补丁和 APK 时间，描述符在当前 loader 中重新解析；持久缓存 key 仍使用 stable 尾段，不能声称已经实现按每次 ClassLoader 变化整体清缓存。此现有限制与设备热更新测试单列，不把静态签名通过当作该场景的通过证明。

## Git 与上传边界

初始仓库无提交，不能把空 diff 当作对全部复制源码的审查。上传前对 Git 可见/暂存文件清单、大小、机器文件与私密格式、明显密钥/Token 模式做检查；暂存审查 PASS（1539 文件，约30MB），没有目标 APK、SDK/Gradle/native 缓存、签名、密码或私人日志。

`git diff --check` 与 `git diff --stat` 已运行。首次完整暂存的 `git diff --cached --check` 返回2，报告继承源码的行尾空白及历史 Markdown 的双空格换行；这些格式项没有伪记为通过，也没有为消除警告批量改写第三方/历史文件。Cargo vendor 设置为不转换行尾，避免 Windows 全局 autocrlf 改变其校验字节。提交完成后的工作树清洁状态与本次初始格式检查分别报告。

最终提交/远端 SHA 与下载附件将由主侧在完成实际上传后核对；不会改仓库可见性、强推或触发自建 Actions。由于没有真机结果，GitHub 附件按预发布标注。
