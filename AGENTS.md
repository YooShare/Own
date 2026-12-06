# Own：AI 开发操作要求

此文件只用于你个人使用 DSH 开发 Own 时约束 AI 操作，不是团队协作或贡献流程。

## 项目定位

- 工作区为 `E:\deepseek\Own`，工程源码直接放在根目录。
- Own 基于已有项目 wx-enh 3.0.7 / Code44，基线提交为 `a3c416c589a6da665ef118b0bf2da4d9681b56bf`，在此独立继续开发。
- 目标是微信 8.0.81。本轮真实 APK 已核验为 `8.0.81 / 3220 / arm64-v8a`，SHA-256 与静态绑定见 `docs/WECHAT_8081_STATIC_EVIDENCE.md`；静态检查、构建和真机结论必须分开记录，不能据静态成功宣称全部功能真机兼容。
- 用户已明确要求新项目全面迁名：Own 1.0.0 / Code1，applicationId 与 namespace 均为 `dev.own`，自有 JNI 为 `libown_crash.so` / `Java_dev_own_crash_NativeCrashBridge_nativeInstall`。旧 `h.Hchat`、`dev.wxenh`、`dev.yoo` 仅在受限插件兼容、数据迁移和历史证据边界保留；第三方 ABI 与版权不改。
- 仅支持 `arm64-v8a` 与 64 位微信进程。用户已明确要求1.0.1/Code2跨版本加载：启动只校验微信身份/进程/框架与有效元数据，已知profile只作校验后的快速路径；未知版本逐功能按特征和结构发现，没有唯一合同的项独立关闭。不能把“可加载”或去掉版本门当成全部兼容证明。
- 当前为独立仓库，`origin` 为 `https://github.com/YooShare/Own.git`，主分支 `main`。1.0.0已独立签名发布；用户明确要求1.0.1/Code2更新、打包及GitHub同步，使用同一Own证书，实际结果见 `docs/OWN_101_VALIDATION.md`。不要把基线或旧版本历史结果当成本轮验证。

## 三条开发原则

1. 不确定微信内部类、方法、字段或数据库结构时，先逆向确认，不要凭记忆猜混淆名。
2. “无 R8 正常、R8 失效”首先按最终 APK 的 DEX、反射、脚本接口、JNI 和 keep 规则排查，不要连续修改业务逻辑碰运气。
3. 每次改动都要能说明复现步骤、实际结果、期望结果、验证版本和未验证范围。

## 开始与修改

- 先确认当前目录和 `git status --short --branch`，再读本文件、`docs/AI_CODING_TUTORIAL.md` 以及具体功能/API 文档。
- 修改只落在 Own 内；不要改动原 wx-enh 项目、它的源码、环境或正式签名。不要回填新项目的修改。
- 用户说“调查、核对、解释”时只读；请求修复或新增时完成相关最小改动及验证，不顺手改无关功能。
- 先读实际文件再改。保留用户未提交内容，不使用 `git reset --hard`、`git clean -fdx` 或强制覆盖消除差异。
- 不为了清理旧名称而全局替换包名、反射字符串、JNI 或插件兼容映射。用户能看到的工程名和应用名使用 Own。
- 新增反射使用 `dev.own.utils.KavaReflector`；错误日志使用 `dev.own.utils.HLog.e(...)`，保留原始 Throwable，并按需限频。
- 复用现有 UI、公共 API、Hook 生命周期和 DexKit 调度器。禁止主线程重查询、无限重试或功能内部裸线程抢跑。
- 新增/变更行为或公开接口时更新对应文档。无需编写团队流程、PR 规范或同步其他项目。

## 逆向、消息与脚本

- 本轮用户已要求不用 DexClub；使用本地 SDK 与受限 DEX 检查脚本核对真实 APK。未来明确要求使用 MCP 时，仍先读真实 schema、打开 session，再核对身份，不猜 descriptor。
- 先从字符串、资源、日志定位，再查看调用者/被调用者、参数、返回值和最小 Java/Smali 片段；不要一开始导出整包或猜 descriptor。
- DexKit 缓存至少区分微信版本、versionCode、clientVersion、热更新、APK 时间戳和 ClassLoader。缓存有效时不重跑；定位失败不能标记安装成功。
- 区分新增消息和数据库旧记录更新、入站/出站、本人/他人、主进程/小程序进程，选择一个权威来源，避免重复消费和循环发送。
- 脚本接口以 `docs/SCRIPT_PLUGIN_API.md` 和实际运行时为准；保留 WA 风格与 Rust 解释器边界。保留源码不代表被裁剪的 Agent/终端/市场功能已开放。
- 不读取真实聊天、用户插件/预设或私有凭据来补上下文，不自动启用或执行用户插件。

## Windows、构建与秘密

- 双击 `Start-OwnDev.cmd`，或点载 `.dev-tools/Enter-OwnDev.ps1`，不要照搬手机/Linux 的路径和命令。
- JDK21、Gradle9.7.1、AGP9.4.1、Kotlin Compose2.4.20、Compose1.12.0、SDK37/minSDK27、R8和资源压缩按当前构建文件保持。
- SDK 和 Gradle 固定缓存已经复制到本项目 `.dev-tools`，禁止再复制原项目的整个工作树和构建缓存。全量 Maven/Cargo 依赖未准备，不能宣称首次离线构建可用。
- 只在用户明确要求编译或构建时运行项目 Gradle 任务；环境脚本与版本检查不是 APK 构建。不会因复制完成而自动打包。
- 构建使用 `.dev-tools/Invoke-OwnBuild.ps1 -Mode Compile` 或 `-Mode Release`；签名工具只在本机隐藏输入密码，不把密码放进命令行、文档、Git或日志。
- 本轮按用户明确要求创建全新 Own 独立证书，密码由 Windows 当前账户 DPAPI 保护；材料仅本机保存。不得复制/复用旧签名，也不得未经明确要求替换已有 Own 密钥。
- `.dev-tools`、`local.properties`、APK、密钥、Token、个人日志、逆向APK与缓存均不得提交。上传前检查暂存清单，用户要求上传时只上传 Own。
- 不自动联网安装、推送、发布、触发 Actions 或改仓库可见性。用户明确要求的相应动作才执行，不要求用户在聊天粘贴认证信息。

## 完成时

- 至少检查并汇报 `git status --short`、`git diff --check`、`git diff --stat`；没有初次提交时额外检查未跟踪文件，不能把空 diff 当成已审查全部源码。
- 运行与改动直接相关、可执行的合成检查；不能构建或没有设备时如实写未验证。
- 报告改了什么、为何修改、如何验证、复现步骤及结果、验证版本和未验证范围。源码检查通过不等于 APK 构建通过，更不等于微信8.0.81真机通过。
