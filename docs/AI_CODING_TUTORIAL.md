# Own 个人 AI 编码指南

> **1.0.1 跨版本修订（优先于下文旧版本门规则）**：用户已要求未知微信版本也能加载并逐项动态定位。启动门保留包名/精确进程/64位/框架身份和有效版本元数据；已知profile只做快速路径，未匹配时按特征、完整签名和调用关系定位，单项失败不会让整个模块退出。缓存包括完整宿主/已加载补丁身份和功能schema，描述符在当前ClassLoader重解析，扫描不得在主线程执行。当前版本1.0.1/Code2、沿用原Own独立证书，实际构建与测试见 [验证记录](OWN_101_VALIDATION.md)，来源与能力边界见 [跨版本设计](OWN_101_CROSS_VERSION.md)。未知版本可加载不代表未来所有功能自动兼容。
>
> **2026-12-07 1.0.0 迁名修订（优先于下文迁移前记录）**：用户已明确要求 Own 新项目 `1.0.0 / Code1`，applicationId / namespace 均为 `dev.own`，自有源码目录为 `app/src/main/java/dev/own`；旧 `dev.yoo` / Hchat 标识只留在历史资料与兼容读取边界。下文关于“保留 dev.yoo 当前 namespace”“未提供目标 APK”“签名尚未创建”的描述是初始化时期记录，不能作为当前状态。
>
> 本轮真实微信 APK 为 `8.0.81 / 3220 / arm64-v8a`，身份与调用证据见 [静态证据](WECHAT_8081_STATIC_EVIDENCE.md) 和 [专项合同](WECHAT_8081_CONTRACTS.md)。用户已要求清理 DexClub 产生的文件，本轮只使用本地 SDK 与标准库 DEX 解析器，不配置或调用 DexClub。
>
> 当前配置根为宿主 `Own/`，插件根为宿主媒体目录 `Own/脚本插件`；双旧源 Yoo/Hchat 仅导入缺失项并保留原文件。源码、受控反射、AST、DEX 和保留变量的兼容边界见 [Own 插件兼容说明](OWN_PLUGIN_COMPATIBILITY.md)。新增反射与日志使用 `dev.own.utils.KavaReflector` / `dev.own.utils.HLog`。
>
> 用户已明确授权新签名打包和上传本仓库。Own 新证书已创建并完成私钥签名校验；私有材料在本机 `%LOCALAPPDATA%/Own-Signing/release`，密码由 Windows DPAPI 保护，不进入 Git、日志或命令参数。自动构建使用 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\.dev-tools\Invoke-OwnBuild.ps1 -Mode Release -UseLocalProtectedPassword`；手动自建签名仍可省略最后的开关并隐藏输入。没有单独明确授权时不生成/替换密钥，不安装模块、不执行用户插件、不操作微信账号。
>
> 迁名需要同时检查入口资源、R8 mapping/keep、公开脚本 API、JNI 导出与实际 APK。Windows 原生库入口是 `scripts/Build-OwnCrashNative.ps1`，当前自有 crash 库为 `libown_crash.so`。源基线、构建、静态回归和设备行为分别记在 [本轮验证记录](OWN_100_VALIDATION.md)，不得把旧项目历史结果改写为 Own 验收。
>
> 下文保留完整初始化指南用于追溯。日常操作以本修订、根 AGENTS.md 与实际落盘脚本为准。

本指南面向个人开发者与协助编码的 AI，说明如何在 Windows 上安全地阅读、分析、修改、构建和验证 Own。  
Own 基于已有项目 wx-enh 3.0.7 / Code44 继续开发；该版本号只标记源代码基线，不代表 Own 已发布或已适配目标微信版本。  
本指南优先要求 AI 讲清证据、执行范围和验证边界；遇到未确认的代码、工具、目标样本或本地凭据时，先询问或标记未知，不得补造。  

## 目录
1. [开始前的三条原则](#1-开始前的三条原则)
2. [给 AI 的任务约定](#2-给-ai-的任务约定)
3. [Own 项目身份与当前边界](#3-own-项目身份与当前边界)
4. [真实源码结构与阅读路线](#4-真实源码结构与阅读路线)
5. [Windows DSH 开发环境](#5-windows-dsh-开发环境)
6. [Windows DSH 添加 MCP 与 DexClub](#6-windows-dsh-添加-mcp-与-dexclub)
7. [用 DexClub 逆向核对 8.0.81](#7-用-dexclub-逆向核对-8081)
8. [修复 Bug 的规范流程](#8-修复-bug-的规范流程)
9. [新增功能的规范流程](#9-新增功能的规范流程)
10. [脚本插件与 Rust 引擎](#10-脚本插件与-rust-引擎)
11. [编译、Release 与 R8](#11-编译release-与-r8)
12. [Own 的个人 GitHub 上传](#12-own-的个人-github-上传)
13. [完整测试清单与结果口径](#13-完整测试清单与结果口径)
14. [可直接复制给 AI 的提示词](#14-可直接复制给-ai-的提示词)
15. [术语与停止条件](#15-术语与停止条件)

---

## 1. 开始前的三条原则
开始之前先记住三条原则：  
1. 不确定微信内部类、方法、字段或数据库结构时，先逆向确认，不要凭记忆猜混淆名。
2. “无 R8 正常、R8 失效”首先按最终 APK 的 DEX、反射、脚本接口、JNI 和 keep 规则排查，不要连续修改业务逻辑碰运气。
3. 每次改动都要能说明复现步骤、实际结果、期望结果、验证版本和未验证范围。
这三条原则适用于 AI 阅读与回答、源码改动、构建产物和兼容性结论。  
“看起来合理”不能代替代码证据、目标 APK 证据或真实设备结果。  
如果当前任务不需要源码变更，AI 应保持只读，不要顺手格式化、升级依赖或重排无关文件。  
如果用户只授权调查或建议，AI 不得因为有构建脚本就运行构建。  
如果用户授权了编译但没授权发布，AI 不得提交、推送、创建 Release 或公开产物。  

### 1.1 复现描述最少包含什么
用短句写出发生问题的微信版本和实际操作步骤。  
列出必要的功能开关、会话类型、账号状态和前置数据。  
说明实际观察到的结果，不用“坏了”“没反应”替代可观察事实。  
写清用户期望的结果，以及两者之间的差异。  
标出用于复现的安装包、源码状态和设备环境。  
如果没有完整日志、APK 或设备，列出缺少项，不把猜测写成复现成功。  

### 1.2 证据分级
**源码证据**：当前工作树中实际读取到的实现、调用点和测试。  
**静态 APK 证据**：目标 APK 的 Manifest、资源、DEX、方法签名或 Smali 导出。  
**自动化检查**：在实际运行的脚本、测试或构建命令中得到的结果。  
**设备证据**：用户确认安装目标产物并在指定微信版本执行了操作。  
一种证据不能自动替代另一种证据。  
例如，单元测试通过不等于 Android ART 中 Hook 正常。  
导出 Smali 不等于代码在真实微信中执行成功。  
成功生成 APK 不等于它能安装、能启用或覆盖旧包。  

---

## 2. 给 AI 的任务约定
AI 先复述目标、允许读写的范围和禁止的副作用。  
AI 先看 `git status --short`，再读取直接相关的文档、实现和测试。  
查看状态时不要把用户已有修改覆盖成“干净版本”。  
不确定哪些文件属于任务时，先列出候选文件并询问，而不是扩大写入范围。  
遇到本机凭据、签名材料、账号信息、聊天数据库或个人媒体时，不读取其内容，不复制到聊天，不记录到脚本输出。  
只需要确认文件是否存在时，使用文件名与状态信息；不要打开密钥文件。  
遇到服务端点、启动方式或工具参数不明时，先要求用户提供服务拥有者给出的信息。  
不要通过扫描用户配置目录寻找可能的密钥、连接串或签名文件。  

### 2.1 开始工作的顺序
1. 读取项目指引与任务相关文档。
2. 查看当前分支、工作区状态和目标文件是否已被修改。
3. 检查当前 Own 身份与基础版本，不假定旧工作区仍是新项目配置。
4. 阅读实际源代码与调用链，找出公共 API、生命周期和测试入口。
5. 需要微信内部证据时，先确认真实 APK 和可用逆向工具。
6. 先给调查结论和最小改动计划，再按授权执行。
7. 改动后只运行已经获准且与任务相关的测试。
8. 对比差异，报告实际结果、未执行项和未验证范围。

### 2.2 AI 不得自行做的事
不得根据相似代码推断混淆类、方法名、字段名或构造参数顺序。  
不得把“兼容”当成可在所有版本工作，除非确有逐版本证据。  
不得为了获得便利而登录服务、创建 MCP、启动未知程序或写入用户设置。  
不得自行生成签名密钥、创建 GitHub 远程仓库或公开代码。  
不得把“建议执行”说成“已经执行”。  
不得把静态源码、模拟器、主进程 JVM 测试或旧 APK 的结果扩大到未测版本。  
不得未先确认目标而发送消息、调用微信账号功能或执行脚本插件。  

### 2.3 个人使用的执行边界
在用户明确交办的任务范围内，AI 可直接完成常规、必要且可逆的步骤，不必为每个子步骤重复询问。  
只有缺少无法合理推断的信息、存在会实质改变结果的歧义，或下一步超出已交办范围时才询问。  
获准修改时只改任务所需文件；获准构建时可使用项目既定入口并按正常配置获取依赖，除非用户要求离线或限制网络。  
发布、远端写入、GitHub 账号操作、登录、安装或启用模块等额外外部动作，按用户明确意图执行，不擅自扩展。  

---

## 3. Own 项目身份与当前边界
Own 是基于已有 wx-enh 3.0.7 / Code44 源码基线继续开发的个人项目。  
新项目的 Gradle 根项目名称为 `Own`。  
Own 的目标安装身份为 `dev.yoo.own`。  
Launcher 与设置界面的面向用户标题使用 Own。  
`namespace` 保留 `dev.yoo`，JNI 与既有兼容 API 继续保留，避免破坏二进制接口与已有桥接关系。  
保留 namespace 不表示所有历史类名、插件、资源路径或安装数据都无需验证。  
不要对所有字符串做全局替换来迁移包名。  
不要仅因为 applicationId 改变，就重命名 JNI 方法、Rust 导出符号、类路径或用户数据目录。  
任何名称变更都要检查 Manifest、Gradle、资源、反射入口、JNI 注册、Keep 规则和安装行为。  

### 3.1 版本基线的含义
源基线版本 `3.0.7` / Code `44` 仅用于追溯来源。  
它不是 Own 的已发布版本声明。  
它不是微信 8.0.81 的适配证明。  
它不是已构建 APK 的证明。  
它不是已在真实设备安装或运行的证明。  
新版本号由后续明确的发布决策确定，AI 不要把默认值说成发行版。  
若构建脚本支持版本环境覆盖，开发构建前应清除旧覆盖变量，使用当前源码默认值，除非用户给出明确版本方案。  

### 3.2 可从现有源码确认的微信支持范围
复制前的 wx-enh README 把 `8.0.78 / 3180` 与 `8.0.80 / 3220` 列为精确配对目标。  
只支持 ARM64 微信进程和 libxposed API 102 的历史声明不能扩大到其它 ABI。  
Own 的目标微信 8.0.81 尚未完成适配。  
Own 的目标微信 8.0.81 尚未完成构建验证。  
Own 的目标微信 8.0.81 尚未完成真实设备验证。  
不要猜测 8.0.81 的 versionCode。  
要确认版本号，必须先检查实际 APK 的 Manifest 或由可信工具读取其元信息。  

### 3.3 不要误认旧产品入口
源代码中可能保留以前功能、产品或未注册入口的实现。  
存在某个类，不代表当前 Own 设置界面实际展示它。  
存在历史文档，不代表其描述的入口仍在当前产品中。  
新增用户入口前，检查当前导航、设置页分支、Manifest、注册表和对应开关。  
不恢复未实际接线的聊天栏、旧插件 Agent、终端或市场页面。  
本指南讨论脚本插件运行时与本地插件，不代表 Own 提供脚本插件 Agent 产品功能。  
---

## 4. 真实源码结构与阅读路线
当前源码的 Android 主模块是 `app/`。  
Gradle 根配置位于 `settings.gradle.kts` 与根 `build.gradle.kts`。  
模块构建逻辑位于 `app/build.gradle.kts`，其中定义 SDK、ABI、Release 混淆和依赖。  
Android Manifest 位于 `app/src/main/AndroidManifest.xml`。  
主 Kotlin/Java 源码在 `app/src/main/java/`。  
公共 API 使用 `dev.yoo.hooks.api` 目录树。  
功能实现主要位于 `dev.yoo.feature` 与现有 hooks 功能目录。  
DexKit 的持有、定位、缓存与调度代码位于 `dev.yoo.dexkit` 以及相邻的 Hook 核心代码。  
兼容接口与 Xposed 兼容层位于 `dev.yoo.compat`。  
脚本桥接实现分散在 Java/Kotlin 层与 Rust JNI 层，查清实际调用链后再动。  
项目自带的 Rust BeanShell 源码位于 `third_party/beanshell-rust/`。  
Android 原生库位于 `app/src/main/jniLibs/arm64-v8a/`。  
用户可见脚本接口文档位于 `docs/SCRIPT_PLUGIN_API.md`。  
脚本运行时说明位于 `docs/RUST_SCRIPT_ENGINE.md`。  
模块微信 API 的公开说明位于 `docs/WECHAT_APIS.md`。  
功能框架与生命周期约定见 `docs/FEATURE_FRAMEWORK.md`。  
现有证据文件按主题保存在 `docs/`，先阅读与任务版本相符的记录。  
测试、离线验证和工具脚本按实际文件存在状态检查，不假设所有旧入口都已复制。  

### 4.1 仓库目录速览

以下列出 Own 中实际核对到的主要目录与入口；树中省略大量功能文件：

```text
Own/
├─ app/
│  ├─ build.gradle.kts
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ assets/
│     │  ├─ SCRIPT_PLUGIN_API.md
│     │  ├─ script_plugin_agent_guide.md
│     │  └─ terminal/
│     ├─ cpp/
│     └─ java/
│        ├─ dev/yoo/       # Own 的模块与 API 源码
│        ├─ bshrs/         # Rust BeanShell/JVM 桥接
│        └─ com/termux/    # 被保留的依赖源码
├─ docs/                   # 项目说明、API 与版本证据
├─ scripts/                # 构建与验证脚本
├─ third_party/beanshell-rust/
├─ .dev-tools/             # 本机工具/缓存；个人 GitHub 上传时排除
├─ Start-OwnDev.cmd
├─ settings.gradle.kts
└─ build.gradle.kts
```

`local.properties` 和 `.dev-tools/` 属于本机环境，不应上传。具体任务仍以磁盘上当前目录与文件为准。

### 4.2 阅读 Bug 的文件顺序
先定位设置入口、调用方或消息回调。  
沿着数据流读到 API、实现层和最终 Hook 或网络适配。  
查看功能注册方式、加载阶段和卸载清理。  
查看配置默认值与历史迁移逻辑。  
检查针对该功能的 JVM、静态源码或合成测试。  
只有代码确实触达微信内部结构时，才扩大到 DexKit 和目标 APK。  

### 4.3 对公共 API 的使用原则
新增功能优先复用 `WeChatApis` 与已经存在的模块 API。  
不要在业务层重复写相同的 DexKit 查询、数据库访问或 Hook 基础设施。  
必要时添加缺失的公共 API，但需维持输入类型、错误返回和生命周期约定。  
查询未命中时优先返回文档规定的空值形式，不把常见未命中当作崩溃。  
发送或执行动作要检查布尔结果；“已排入队列”不代表服务器最终完成。  
事件订阅需要保存订阅句柄，并在功能卸载或 owner 生命周期结束时释放。  
共享数据库、DexKit bridge 和微信 ClassLoader 不得被并行初始化或随意新建副本。  
---

## 5. Windows DSH 开发环境
本指南的工作机是 Windows，目标代码位于独立 Own 工作目录。  
先确认 PowerShell 当前目录是 Own 项目根，而不是 DSH 安装目录或另一个源码工作区。  
对照工作区内的真实目录和版本，不从旧教程复制 Termux 命令。  
Own 的 `.dev-tools\jdk-21.0.10` 是连接到本机已有 `D:\Program Files\Java\jdk-21.0.10` 的目录联接，并非复制出另一份 JDK。  
Android SDK 与 Gradle 用户目录则为 Own 单独复制，避免和其它项目的缓存混用。  
指定工具基线为 JDK 21、Gradle 9.7.1、Android Gradle Plugin 9.4.1、Kotlin 2.4.20 和 Compose 1.12.0。  
Android `compileSdk` / `targetSdk` 为 37，`minSdk` 为 27，ABI 目标为 `arm64-v8a`。  
这些工具与缓存已准备，不需先卸载 DSH 或重新安装 Java/Android Studio。  
获准构建且用户未限制联网时，Gradle 可按正常配置获取必要依赖；若用户要求离线，则报告缺失项与受影响任务，不绕过限制。  
不要把 `%LOCALAPPDATA%`、Android SDK、Gradle 缓存或个人目录路径提交到代码仓库。  

### 5.1 Own 专用入口
项目根入口为 `Start-OwnDev.cmd`。  
PowerShell 中先进入项目目录，再按需启动入口：  

```powershell
Set-Location 'E:\deepseek\Own'
.\Start-OwnDev.cmd
```

开发 Shell 入口为 `.dev-tools\Enter-OwnDev.ps1`，用于当前 PowerShell 进程设置 Own 专用工具环境。  
需要环境变量留在当前 shell 时，按脚本说明使用 dot-source：  
```powershell
. .\.dev-tools\Enter-OwnDev.ps1
```
添加 `-NoLocation` 时设置工具环境但不切换当前目录；无 R8 worktree 说明见构建章节。  
调用时保留本机真实路径；不要把环境设置复制进源码配置或聊天日志。  
只核对开发版本时使用 `.dev-tools\Verify-OwnDev.ps1`：  
```powershell
& .\.dev-tools\Verify-OwnDev.ps1
```
本次核对共含 14 项版本/路径检查；通过只代表环境检查通过，不执行项目构建、签名检查或设备访问。  
不要把 `Verify-OwnDev.ps1` 的成功报告成 APK 已打包。  
不要自行创建另一个开发服务器或另一个临时工作目录替代 Own 入口。  

### 5.2 PowerShell 路径与参数
PowerShell 字符串路径建议使用单引号，减少反斜杠转义误会。  
在 PowerShell 中，调用当前目录脚本可使用 `& .\.dev-tools\Script.ps1`。  
文件路径作为一个参数传给 PowerShell，不要将带空格路径手动拆成多项。  
`args` 数组中的每个元素是独立参数，不依赖 shell 自动拆词。  
YAML 单引号字符串适合 Windows 路径，例如 `'C:\Tools\server.exe'`。  
YAML 双引号字符串对反斜杠有转义规则，路径中的反斜杠需小心处理。  
JSON 双引号路径必须将每个反斜杠写为 `\\`。  
不确定配置格式时，优先使用 DSH 自带设置界面而不是改写整个配置文件。  

### 5.3 开发前的安全核对
先运行版本检查入口并阅读它报告的工具版本。  
确认项目根路径确为 Own，而非旧项目或 DSH 的 app.asar。  
确认当前没有其它 Gradle 构建占用这套工作目录。  
不要清理 Android SDK 或 Gradle 缓存来“修复”编译问题。  
不要重置工作区或删除 build 目录以外的文件。  
保留用户已有源码差异、日志和离线依赖。  
遇到缺失工具，不要从随机下载页安装替代版本。  
---

## 6. Windows DSH 添加 MCP 与 DexClub
DSH MCP 客户端通过 MCP manager 管理服务器条目。  
每个条目有唯一名称；管理器配置中服务器名对应 `servers` 下的键。  
服务器连接成功后，工具名采用 `mcp__<服务器名>__<工具名>` 形式。  
DexClub 的服务器名可由用户指定为 `dexclub`；示例工具名因此以 `mcp__dexclub__` 开头。  
本机 DSH 配置和服务端点均由用户本机填写，不把密码或 Token 粘贴给 AI。  

### 6.1 先用 DSH 原生配置入口
打开 Windows DSH 的 Settings，查看当前版本是否提供 MCP 服务器管理项。  
添加一条服务器记录并选择与真实服务对应的传输方式。  
保存后查看该条目的连接状态与已发现工具列表。  
精确的菜单层级、页面文案与按钮名称应以当前客户端显示为准；本指南不假设未经核对的页面路径。  
不要将 Codex 的 `config.toml` 或 `codex mcp add` 命令照搬成 DSH 配置步骤。  
DSH 使用自己的 MCP manager 配置 schema 与 Settings 持久化方式。  
本次未创建或连接 DexClub MCP；用户当前是否已有其它配置连接未核验，教程示例不会替代本机配置。  

### 6.2 Streamable HTTP 字段
远程或本机可通过 HTTP 到达的服务使用 `streamable-http`。  
字段包括 `transport`、`url`，以及可选 `headers`。  
`url` 必须是 MCP 服务实际公布的 Streamable HTTP endpoint。  
不能只填服务主页、普通 REST API 或未经确认的端口。  
认证 header 的名称、格式与必要性要由该 MCP 服务的文档确定。  
如果使用 Token，在 DSH 本机的凭据机制中配置引用，不向 AI 暴露 Token 明文。  
DSH manager 支持 `${credential:名称}` 凭据模板；凭据名称由用户本机建立。  
示意形状如下，尖括号内容是占位符，不是可连接的地址：  

```yaml
servers:
  dexclub:
    transport: streamable-http
    url: '<由服务提供者确认的真实 MCP URL>'
    headers:
      Authorization: 'Bearer ${credential:本机凭据名称}'
    enabled: true
```

若服务不要求认证，不要添加 Authorization header。  
若服务要求别的 header，按其明确文档配置，不猜 header 名称。  

### 6.3 stdio 字段
stdio 用于由 DSH Host 在 Windows 本地启动 MCP 子进程的情形。  
字段包括 `transport`、`command`，并可选 `args`、`env` 和 `cwd`。  
`command` 是服务器真实可执行程序或运行时程序的路径。  
`args` 是有序字符串数组，不能拼成一整条命令行文本。  
`env` 是传给该子进程的额外环境变量；缺失值不要伪造。  
`cwd` 是子进程工作目录，应是用户机器上实际存在的目录。  
客户端会对传输字段做校验，并拒绝与所选传输不相干的字段。  
示意配置如下，程序名和文件路径必须由用户核实：  

```yaml
servers:
  dexclub:
    transport: stdio
    command: 'C:\实际目录\实际服务器程序.exe'
    args: ['<服务实际支持的参数>']
    cwd: 'C:\实际工作目录'
    env: {}
    enabled: true
```

如果 DexClub 是 Android/Termux 二进制，就不能假设 Windows 能直接执行它。  
要用 stdio，必须确认服务器提供了 Windows 兼容运行方式和正确启动命令。  
不要把 Linux/Termux 命令中的 `$HOME`、`./mcp` 或 `export` 直接填进 Windows 命令字段。  

### 6.4 `localhost` 与 Windows 路径边界
`127.0.0.1` 与 `localhost` 指向发起连接的那台机器。  
DSH 在 Windows 上运行时，它们指 Windows 本机，而不是 Android 手机。  
若 DexClub 在 Termux 手机运行，Windows 地址必须通过用户实际设置的网络转发、可达 IP、隧道或其他明确方案抵达手机服务。  
转发方式、端口、endpoint 和访问控制都尚未提供，本指南不填写猜测值。  
不要把教程里的手机示例端口当成 Own 的固定服务端口。  
不要在未经允许时开放手机端口到公共网络。  
使用远端地址时确认 TLS、证书和信任范围；不要为方便关闭安全校验。  

### 6.5 连接检查与故障排查
保存条目后，检查 DSH 状态是否显示已连接。  
确认工具列表出现 DexClub 工具，且名称 namespace 对应正确的服务器名。  
若没工具，先查看连接诊断、端点和传输类型，再检查服务是否仍在运行。  
stdio 失败时核对命令文件、参数、工作目录与进程权限。  
HTTP 失败时核对 URL、网络路由、服务监听、TLS 与服务要求的 header。  
不要把带 Token 的完整配置或连接诊断贴到聊天中。  
只分享脱敏后的状态、错误码和非敏感 endpoint 结构。  
工具可见只证明 MCP 已发现工具，不证明任一 APK 已被打开或逆向。  

### 6.6 当前已知与待用户补充
已确认的 DSH 传输类型为 `stdio` 与 `streamable-http`。  
已确认 manager 的 stdio 字段为 `command`、`args`、`env`、`cwd`。  
已确认 HTTP 字段为 `url` 与 `headers`。  
已确认工具命名模式为 `mcp__<serverName>__<tool>`。  
未确认 DexClub Windows 可执行文件、安装目录、启动命令或 Windows 专用传输。  
未确认用户手机 IP、端口、隧道、服务监听地址或认证方式。  
未拿到这些实值前，AI 只能给配置 schema 与检查步骤，不能输出看似可用的服务地址。  
---

## 7. 用 DexClub 逆向核对 8.0.81
版本适配必须从用户拥有或获准检查的真实 APK 开始。  
缺少 APK 时，不宣称 DexClub 已验证，也不先改 Hook 猜兼容。  
当前 Own 对 8.0.81 尚未完成适配、构建或真实设备验证。  

### 7.1 APK 准备
请用户提供实际 APK 的绝对路径，或由用户在本机打开文件选择器指定。  
不要将 APK 放进 Git 仓库或上传到未经批准的在线服务。  
先检查文件存在、大小和来源，避免把安装包名或示例路径当作真实 APK。  
记录微信显示版本、APK 文件名、文件大小与计算出的哈希（如获准）。  
从 APK Manifest 读取 `versionName` 与 `versionCode`。  
必要时核对 `clientVersion`、ABI、是否为分包或热更新目标。  
用户口头说“8.0.81”不足以确认 APK 元数据。  
不猜 8.0.81 的 versionCode，也不把版本号与整数代码混用。  

### 7.2 DexClub 调用次序
先检查 DSH 工具列表，使用当前实际暴露的 schema。  
通过 `open_target_session` 打开用户选定的 APK。  
从实际结果记录 `session_id`，未返回时立即停下来排查。  
沿用本次 target 的 `session_id` 做后续清单、查询、检查与导出。  
不要把 APK 分析 session、DSH 会话和微信账号混为一谈。  
换 APK 后重新执行 `open_target_session` 并记录新 session。  
先核对 Manifest、资源、目标进程和分析 ClassLoader。  
提取来自用户日志、界面文字、资源名、数据库字段或异常的搜索锚点。  
用工具实际提供的字符串、资源或 Manifest 搜索能力缩小候选。  
常见候选工具名包括 `find_classes_using_strings` 与 `find_methods_using_strings`。  
它们是 MCP 工具名，不是 PowerShell 命令。  
先以简短候选结果说明每个命中与用户症状的关系。  
再调用 `inspect_method` 查看参数、调用者、被调用者、字段和关键常量。  
证据吻合后才用 `export_method_java` 或 `export_method_smali` 导出最小必要范围。  
大范围导出整包或整类容易淹没线索，不作为第一步。  
工具参数必须从该 MCP 服务器的实时 schema 得到，不照搬另一版参数名。  
若有工具不存在、schema 不符或 server 不可达，明确写出阻塞项。  

### 7.3 逆向证据记录
记录使用的 APK 标识、versionName、versionCode、clientVersion 与 ABI。  
记录 target session id、搜索锚点、候选方法的真实描述符和调用关系。  
记录哪些点由 APK 静态结构直接支持，哪些仍是推断。  
把旧版本与 8.0.81 之间的差异单独列出。  
只有真实目标 APK 中看到的描述符才可以用于该版本适配。  
不把旧版本混淆类名直接复制为 8.0.81 规则。  
若需要修改缓存键，考虑微信版本、clientVersion、热更新标记、APK 时间戳和 ClassLoader 指纹。  
未取得 8.0.81 APK 时，报告“未验证”，并请求真实样本，而不是以兼容开关放行。  

### 7.4 从 APK 证据到源码改动
先确定证据对应的功能入口与模块已有 API。  
检查目标方法的完整签名、返回类型、调用时机与线程。  
选择最小的动态定位条件，避免仅按不稳定类名硬编码。  
兼容分派要按已确认的 versionName/versionCode 精确匹配。  
未知版本应失败关闭或跳过相关功能，而不是错误地复用旧版本签名。  
新增 keep 规则只覆盖已经证明的反射、JNI、注解或脚本入口。  
修改后分别进行静态检查、可运行的自动测试、APK 构建和设备验证。  
任何阶段未执行都要在结论中标记。  
---

## 8. 修复 Bug 的规范流程
先整理一条可重复的最小案例。  
记录微信版本、Code、Android 版本、设备 ABI 与 Own APK 版本。  
记录 Own 设置开关、聊天类型、前置账号状态和用户操作。  
记录实际结果、期望结果、首次出现时间与最近一次成功版本。  
日志先脱敏，再只保留本次问题所需的调用与异常信息。  
不把完整聊天数据库、Cookie、Token、账号资料或媒体发给 AI。  

### 8.1 从现象定位层次
判断问题在设置 UI、配置读取、功能注册、Hook 安装、DexKit 定位、回调分发、数据库、脚本桥接、JNI 或构建中的哪一层。  
先读取这条路径的入口、条件、依赖和退出清理。  
检查是否有版本门控、进程门控、功能总开关或配置迁移。  
检查 API 的失败返回值是否被调用方正确处理。  
检查线程：UI 主线程不得运行网络、长循环、磁盘扫描或重型查询。  
检查生命周期：重复进入、退出、重载、Activity 销毁时资源是否释放。  
检查日志能否定位失败阶段，又不泄露用户数据。  

### 8.2 微信内部实现问题
如果缺陷依赖微信内部类、混淆方法、字段、数据库结构或 Intent，先用 DexClub 取证。  
把目标 APK 和实际版本信息写入调查结论。  
从资源、字符串和调用关系提出有限候选，再逐个确认。  
不要用“类名相似”或旧版本经验代替真实证据。  
若 APK 缺失，停在源码审查层并把 APK 作为待补材料。  

### 8.3 修改边界
优先修复第一个可证实的错误环节。  
限制修改在直接相关的源文件与对应测试。  
保留已有用户修改，不重写整个文件来替换几行逻辑。  
不要顺手升级依赖、整理无关格式或清除用户配置。  
需要添加日志时只加入可行动的错误阶段，不输出消息正文与认证信息。  
需要数据迁移时说明旧值、目标值、失败回退和重复执行语义。  

### 8.4 Bug 完成报告
列出根因以及对应的源码或 APK 证据。  
列出具体改了哪些文件和行为。  
列出运行过的测试命令及真实结果。  
列出没有执行的编译、逆向或设备操作。  
列出仍需用户提供的 APK、日志、复现步骤或设备结果。  
不要将“代码已修改”写成“Bug 已在微信中修复”。  
---

## 9. 新增功能的规范流程
先在当前源码中搜索相近的功能入口、设置项、公共 API 和测试。  
确认功能属于当前 Own 产品范围，不依据旧页面或旧 Agent 提示猜入口。  
把需求写成输入、输出、用户触发方式、权限与失败行为。  
定义默认状态；高权限、耗电或可能自动发送的能力默认应谨慎关闭。  
说明功能在主进程、小程序进程或其它进程中的运行范围。  
明确启用、禁用、重载、微信退出和账号切换时的资源释放。  
定义错误返回、重试次数、去重规则、限频和取消路径。  
区分模块能力与微信服务端最终结果。  

### 9.1 复用模块能力
新功能先查 `docs/WECHAT_APIS.md` 中现有 API 组。  
可复用 API 时，不在功能代码里复制数据库反射或发送实现。  
查询返回 `null`、空列表或空字符串时，按接口合同处理。  
发送返回 `false` 时报告失败，不展示虚假的发送成功提示。  
操作排队成功不等于微信服务器已处理。  
订阅数据库与生命周期事件时设计 listener 清理和重入安全。  
新公共 API 必须有稳定的 Java/Kotlin 调用合同与失败语义。  

### 9.2 数据与线程
确认数据来源、所有权、线程与有效期限。  
不要在主线程访问大表、下载文件、解析整包或执行远程请求。  
缓存需要给出 key、失效时机和最大保留量。  
消息事件须区分入站、出站、自己发送、其它账号发送与模块产生的消息。  
重复事件须使用明确的幂等键，不靠固定睡眠去抑制。  
后台任务须能取消，并避免持有已销毁 Activity。  

### 9.3 写完功能后
增加针对业务规则的最小测试或静态合同检查。  
更新受影响的功能文档与公共 API 文档。  
用真实版本证据检查所有新增微信内部签名。  
如果仅静态实现完成，明确设备验证仍待用户进行。  
---

## 10. 脚本插件与 Rust 引擎
本节说明本地脚本插件运行时，不等同于插件 Agent 产品入口。  
项目文档记载插件形式为 `Yoo/脚本插件/<插件目录>/main.java`。  
插件目录也可包含 `info.prop`、`README.md` 与 `config.prop`。  
由于 Own 正在建立新安装身份，真实设备上的旧数据目录可读性要单独确认。  
不要自动移动、删除、合并或覆盖用户现有插件目录。  

### 10.1 解释器类型
脚本执行使用 Rust BeanShell 引擎。  
项目不提供 Java BeanShell 解释器的自动回退路径。  
不能因文件扩展名为 `.java` 就假设它由 javac 编译。  
`main.java` 是脚本入口文件名，不是普通 Android 应用源码。  
Rust 引擎的 Android/JNI 桥接与插件 API 需要保留既有兼容边界。  
不要把 `bsh.Interpreter` 或旧 Java BeanShell 内部实现作为新代码依赖。  
语法校验不会执行初始化器、顶层语句或回调。  
语法通过只证明解析符合当前检查器，不证明运行时 API 可用。  

### 10.2 插件生命周期与元数据
`onLoad()` 用于插件开始运行时初始化。  
`onUnload()` 用于清理插件资源和取消后台任务。  
`openSettings()` 是可选的插件设置入口，须由当前产品实现实际接线。  
发送按钮与消息事件回调应使用文档定义的名称、参数和返回语义。  
`info.prop` 至少明确 `name`、`author` 与 `version`。  
`process=main` 是默认主进程范围。  
`process=appbrand` 只面向小程序进程。  
只有明确需要两个独立实例时才使用 `process=all`。  
普通消息监听、定时任务和自动回复不应无理由放进多个进程。  

### 10.3 最小只记录日志示例

以下示例与项目文档列出的 `info.prop`、`onLoad()`、`onUnload()`、`onHandleMsg(Object msgInfoBean)` 和 `log(Object msg)` 接口一致；只写生命周期与文本事件日志，不读取消息正文、不回复、不自动启用。

`info.prop`：

```properties
name=Own 日志示例
author=local
version=1.0.0
process=main
```

`main.java`：

```java
void onLoad() {
    log("Own 日志示例已加载");
}

void onUnload() {
    log("Own 日志示例已卸载");
}

void onHandleMsg(Object msgInfoBean) {
    if (msgInfoBean == null) return;
    if (!msgInfoBean.isText()) return;
    log("收到文本消息事件；示例不会读取正文或发送回复");
}
```

这只是源码示例，写入指南不会创建、保存或执行插件；真实插件须由用户按当前本机产品入口自行管理。不要将消息正文、账号标识或 Token 写入调试日志。

### 10.4 回调线程与安全
发送按钮回调可能运行在微信主线程。  
在主线程回调中只做快速、可确定结束的判断。  
网络、文件、长循环和高开销反射应转到受控后台任务。  
后台任务检查插件是否已卸载，避免继续访问失效解释器。  
收到视频或媒体临时路径时，按文档说明在回调内复制需要长期保留的文件。  
共享缓存文件可能由模块在回调后清理，不直接删除或改写共享文件。  
自动发送功能需设置清楚的触发条件、去重和限频策略。  
插件默认不应自动启用，更不能未经确认执行批量发送。  

### 10.5 API 查证方式
编写脚本前读 `docs/SCRIPT_PLUGIN_API.md` 与内置插件指南。  
先使用已记录的 WA 风格全局接口，避免直接操作内部桥对象。  
文档中没有列出的方法、字段或回调行为，标注未知并要求运行时确认。  
不要因为曾在另一个插件中见过某个函数名，就假设当前环境提供它。  
跨 Java 与脚本传数组、集合或回调时，核对对象类型与同步/异步边界。  
若需要直接用内部 `WeChatApis`，先确认 API 的准确签名和异常行为。  
反射时采用项目自有安全封装，先确认类加载器、目标版本和线程。  

### 10.6 R8 与脚本兼容
R8 可能影响反射、注解、动态类名、JNI 查找和脚本导入。  
发生 R8 专属故障时比较最终 APK 中的类、方法、映射和 native 导出。  
只依据实际动态引用证据添加精确 keep 规则。  
不要全包 keep 或关闭优化来掩盖未知反射链。  
不要把离线合成插件样例当作所有第三方插件兼容的证据。  
对旧类名迁移、预编译 DEX、JNI 字符串与自校验的兼容需分别分析。  
---

## 11. 编译、Release 与 R8
默认不自动运行 Gradle。  
只有用户明确要求编译检查或构建 APK，才调用 Own 专用构建入口。  
使用主项目之外的脚本、IDE 或全局 Gradle 不作为默认替代方案。  
不要改变项目的 Gradle 文件来适应个人机器。  

### 11.1 检查与签名准备
版本检查使用 `.dev-tools\Verify-OwnDev.ps1`；它只作版本核对。  
签名材料预期位于本机 `%LOCALAPPDATA%\Own-Signing\release\own-release.jks`。  
预期 Key Alias 为 `own`。  
新项目并未替用户生成或创建独立签名密钥。  
本次按 Own 独立签名准备；不默认复制或复用已有 wx-enh keystore。  
用户可以在本机明确指定 `-KeyStoreFile` 与 `-KeyAlias`。  
若尚无 Own keystore，未来可由用户在普通本机 PowerShell 交互终端自行创建；以下命令不会由指南或 AI 自动执行：
```powershell
$keyStore = Join-Path $env:LOCALAPPDATA 'Own-Signing\release\own-release.jks'
if (Test-Path -LiteralPath $keyStore) { throw '已存在 Own keystore；拒绝覆盖。' }
$keyDir = Split-Path -Parent $keyStore
New-Item -ItemType Directory -Path $keyDir -Force | Out-Null
$keytool = 'D:\Program Files\Java\jdk-21.0.10\bin\keytool.exe'
if (-not (Test-Path -LiteralPath $keytool -PathType Leaf)) { throw '本机 JDK keytool 不存在；先核对 JDK 路径。' }
& $keytool -genkeypair -v -keystore $keyStore -storetype JKS -alias own -keyalg RSA -keysize 3072 -validity 10000
if ($LASTEXITCODE -ne 0) { throw 'keytool 创建失败；检查本机提示后再处理。' }
```

该命令先检查目标文件，不覆盖已存在密钥；`keytool` 在本机交互询问密钥库与私钥密码，密码不作为命令参数传递。不要把密码保存进脚本、环境文件或聊天，也不要复制旧签名文件替代新密钥。  
创建完成后，用户可在自己的交互式 PowerShell 执行只读密钥校验：
```powershell
& .\.dev-tools\Use-OwnSigning.ps1 -Check
```
需要指定其它私有文件或别名时，使用 `-KeyStoreFile '<本机私有绝对路径>' -KeyAlias '<别名>'`。  
`-Check` 仅校验私钥，不启动项目 Gradle 任务；脚本通过本机隐藏 `Read-Host` 收取密码，不写密码文件或命令行参数，检查结束恢复进程环境。  
输入的 store/key 密码不写入仓库、命令历史或对话。  
如果本机没有独立签名文件，Release 构建前先由用户自行创建；AI 不代为生成或替换。  
AI 不读取、打印、复制或传输 keystore 内容；签名校验通过本机工具完成。  

### 11.2 显式编译或构建
编译模式入口：  

```powershell
& '.\.dev-tools\Invoke-OwnBuild.ps1' -Mode Compile
```

Release 模式入口：  

```powershell
& '.\.dev-tools\Invoke-OwnBuild.ps1' -Mode Release
```

构建脚本接口为 `.dev-tools\Invoke-OwnBuild.ps1 -Mode Compile|Release [-Project <worktree>] [-KeyStoreFile <私有路径>] [-KeyAlias <别名>]`。  
仅当用户指定另一合法工作树时才传 `-Project <worktree>`；调用前确认项目路径与任务一致。  
Compile 示例：  
```powershell
& .\.dev-tools\Invoke-OwnBuild.ps1 -Mode Compile
```
Release 示例：  
```powershell
& .\.dev-tools\Invoke-OwnBuild.ps1 -Mode Release
```
默认 keystore/alias 为 `%LOCALAPPDATA%\Own-Signing\release\own-release.jks` 与 `own`；需要覆写时仅传本机私有文件和 alias。  
构建入口会先经过 `Use-OwnSigning.ps1` 的本机隐藏密码与私钥校验。Compile 同样使用该签名保护入口。  
构建任务采用 `--no-daemon`、`--no-watch-fs`、`--max-workers=1`。  
任务跳过 `lintVitalAnalyzeRelease` 与 `checkReleaseAarMetadata`。  
跳过上述任务不等于 lint 与 AAR 元数据检查已通过。  
如果 Gradle 失败，原样报告失败阶段和退出码，不把未完成产物说成成功 APK。  
调用构建脚本是一项写入操作，会生成 build 产物；不在只读调查中运行。  

### 11.3 版本覆盖和默认版本
构建前清除旧项目留下的版本覆盖，使用当前源码默认版本。  
只有用户给出明确的 Own 版本名和版本代码时才采用覆盖值。  
源默认 Code44 / 3.0.7 是历史基线，不可作为 Own 已发行版本证明。  
不要复用他人的版本覆盖变量或构建环境输出。  
构建完成后核对 APK 内实际 applicationId、版本号、versionCode 与 ABI。  
不要仅凭终端提示推定包身份已正确改变。  

### 11.4 R8 与资源压缩
正式 Release 默认启用 R8 代码压缩/混淆与资源压缩。  
正常 Own 发布构建保留这两项默认设置。  
不要通过整包 keep、删除 shrink 配置或跳过 R8来完成普通发布。  
若只有 R8 构建出现问题，先核对 APK DEX、反射入口、脚本调用、JNI 注册、资源引用与 mapping。  
每条新增 keep 规则都要绑定一个可说明的动态引用点。  
无 R8 对照不是当前构建入口默认功能。  
不要虚构 `-NoR8` 参数或临时改生产工作树配置。  
只有用户未来明确要求对照时，才在同提交的临时 Git worktree 中进行。  
该对照临时关闭的范围仅是代码压缩混淆与资源压缩两个开关。  
先确认临时 worktree 状态，再依授权仅在该 worktree 将 `isMinifyEnabled` 与 `isShrinkResources` 临时设为 `false`；不要触碰主工作树。  
同一 PowerShell 中使用 Own 主入口配置工具环境而不切换目录，再把构建项目明确指向 worktree：  
```powershell
. .\.dev-tools\Enter-OwnDev.ps1 -NoLocation
& .\.dev-tools\Invoke-OwnBuild.ps1 -Mode Release -Project '<worktree 绝对路径>'
```
复用同项目 Android SDK 与 Gradle 缓存，禁止在工作树之间复制整个缓存。  
该流程应以实际落盘脚本支持为准；尚未核对到开关时不要执行或写出假命令。  
完成后先核对 worktree diff，再按用户确认恢复临时设置；不自动删除或重置整个 worktree。  
无 R8 样本仅作诊断，不替代正式 R8 验证。  

### 11.5 构建后核验
检查任务最终退出码和 Gradle 报告。  
定位脚本输出的 APK 文件，并核对文件大小和时间。  
读取 APK 实际包名、versionName、versionCode 与 native ABI。  
验证 APK 签名证书是 Own 独立证书，而非旧正式证书。  
核对 R8 与资源压缩设置，以及 DEX 中关键动态调用是否保留。  
如需复用旧安装身份，先确认 applicationId、签名与用户数据影响。  
不要在未授权时把 APK 安装到手机或上传到 GitHub。  
---

## 12. Own 的个人 GitHub 上传
Own 使用个人 GitHub 仓库 `https://github.com/YooShare/Own`，本机 `origin` 已接好；不要重新创建仓库或重复添加 remote。  
本地分支为 `main`，首次 commit 尚未创建；remote 配置成功不等于代码已经上传。  
首次上传前必须只读检查远程分支，确认是否已有 README、初始化文件或提交历史。  
远程是否为空尚未核验；不要假设可直接推送，也不要覆盖已有内容。

### 12.1 Own 个人仓库与 remote

用户已建立个人仓库：`https://github.com/YooShare/Own`。

本机 `origin` 已配置并回读确认，URL 为 `https://github.com/YooShare/Own.git`。

本地分支为 `main`，首次 commit 尚未创建；不得把 remote 配置成功说成代码已经上传。

不要再创建仓库，不要再次执行 `git remote add origin`。

先检查本地状态与 remote：

```powershell
Set-Location 'E:\deepseek\Own'
git status --short
git branch --show-current
git remote -v
```

确认 `main` 和 `origin` 地址与上方相符；若不同或状态不明，停止并报告，不擅自改写 remote。

### 12.2 首次上传前只读检查远端

本指南编写时尚未读取远端分支，也未确认仓库是否为空。

用户未来明确要求上传时，先只读列出远程 heads 与 tags：

```powershell
git ls-remote --heads origin
git ls-remote --tags origin
```

如果输出为空，才说明当前查询未发现 heads/tags；仍须结合 GitHub 页面确认预期仓库。

如果远端已有 README、初始化文件或其它提交，先检查远端内容与历史，再决定如何安全衔接。

不要直接 push 覆盖；不得使用 `--force`、强推或改写远端历史。

若本地与远端历史不相连，先向用户说明差异并提出可审阅的整合方案，确认后再操作。

需要认证时由用户在本机按 GitHub 安全流程完成；AI 不索取、显示、写入或传递 Token、密码或 Cookie。

检查 `.gitignore` 与待上传文件名，排除 `.dev-tools/`、`local.properties`、任何签名材料、JKS、APK、`dist/`、SDK、Gradle 缓存和本机配置。

不要读取 keystore、密码文件、聊天数据库、日志、个人媒体或本机配置内容。

如发现签名材料或敏感文件已被 Git 跟踪，停止提交并告知用户。

保留项目现有许可证与第三方许可证、来源和归属说明。

### 12.3 核对首次提交内容

用户未来明确要求首次提交时，先按授权范围暂存文件；不要盲目执行 `git add .`。

```powershell
git add README.md docs app build.gradle.kts settings.gradle.kts
git diff --cached --name-only
git diff --cached --stat
git diff --cached --check
```

上面的暂存范围仅作示意；核对后确保没有 `.dev-tools/`、`local.properties`、密钥或本机产物。

若暂存范围与用户授权不符，先取消暂存错误路径并再次核对。

### 12.4 用户明确要求后再 commit/push

初始 commit 尚未做；仅在用户明确要求时创建。

```powershell
git commit -m '建立 Own 个人项目'
```

只有用户明确要求把代码上传时才执行：

```powershell
git push -u origin main
```

提交或推送失败时报告真实错误，不强推、不改写历史，也不替换认证方式。

成功后核对远程提交 SHA 或由用户确认 GitHub 页面；不运行 Actions 或线上构建。
---

## 13. 完整测试清单与结果口径
测试分为源码检查、测试夹具、编译、APK 核验和真实设备验证。  
逐项记录运行环境、命令、退出码与结果。  
没有运行的测试标成“未执行”，不要用空白或“应当通过”代替。  

### 13.1 任务与工作区
- [ ] 复现步骤、实际与期望结果已记录。
- [ ] 工作树初始状态已查看，用户差异得到保留。
- [ ] 只读取与任务相关的 Own 源码与文档。
- [ ] 改动范围符合授权，没有额外生成文件。
- [ ] 敏感数据没有被读出、贴出或加入日志。

### 13.2 代码质量
- [ ] 新增调用复用已有 API，或说明为什么需要新 API。
- [ ] Hook、DexKit 与反射路径有目标版本依据。
- [ ] 线程、取消、重入、卸载与 Activity 生命周期有检查。
- [ ] 失败、空值、超时和重试行为已核对。
- [ ] 缓存有版本键、失效逻辑与有限容量。
- [ ] 自动发送、下载、网络或文件动作有清楚的权限和去重界限。

### 13.3 微信版本与 APK
- [ ] 实际 APK 存在且绝对路径正确。
- [ ] APK `versionName` 与 `versionCode` 已读取，而非猜测。
- [ ] clientVersion、进程 ABI 与目标进程已记录。
- [ ] DexClub `open_target_session` 返回的 session id 已记录。
- [ ] 逆向调用沿用当前 target session。
- [ ] 关键候选方法的参数、返回类型和调用链有证据。
- [ ] 未拿到 APK 的版本均标为未验证。
- [ ] 8.0.81 未适配、未构建、未真机验证的状态没有被省略。

### 13.4 编译与 Release
- [ ] 用户明确授权运行 Compile 或 Release。
- [ ] Own 专用入口与目标项目路径正确。
- [ ] JDK/Gradle/AGP/Kotlin/Compose 版本检查结果已记录。
- [ ] 缺依赖是否需要联网已经先询问用户。
- [ ] Release 前独立签名检查通过，秘密值没有进入日志。
- [ ] 构建成功以实际退出码和 APK 文件为准。
- [ ] APK 包身份、versionCode、签名和 ABI 已核对。
- [ ] R8 与资源压缩仍保持正式构建默认状态。

### 13.5 自动化与设备
- [ ] 相关测试脚本实际存在且确实运行。
- [ ] 测试结果覆盖任务涉及的规则，不把无关测试总数当作充分证据。
- [ ] 静态检查只声称覆盖它实际检查的源码范围。
- [ ] 安装与启用仅在用户明确授权后进行。
- [ ] 设备微信版本与待测 APK 信息相符。
- [ ] 用户确认功能开关、输入步骤和实际结果。
- [ ] 崩溃日志已脱敏，且没有聊天记录、账号或私有数据。
- [ ] 未做真机检查的路径保持“未验证”。

### 13.6 兼容性矩阵建议
使用表格记录“目标微信版本、versionCode、证据、构建、设备、状态”。  
初始矩阵至少分开记录历史 `8.0.78 / 3180` 与 `8.0.80 / 3220`。  
针对新目标 `8.0.81`，在取得实际 APK 前保持“APK 缺失 / 未验证”。  
不要将 8.0.78 或 8.0.80 的 Hook 签名推断为 8.0.81 行为。  
如果只测了一个版本，表中其它行明确写“未测”。  
代码中的版本门控只能启用有明确适配证据的版本。  

### 13.7 结论模板

```text
源码范围：<已读/已改文件>
实际改动：<行为差异>
源码证据：<路径、类、方法>
APK证据：<版本、Code、target session，或未提供>
自动化：<命令、退出码、真实结果>
构建：<未执行/成功/失败，产物与身份>
设备：<未执行/设备、版本、操作、结果>
未验证：<具体版本、路径、参数或场景>
风险与下一步：<有限且可执行的补充项>
```
---

## 14. 可直接复制给 AI 的提示词

### 14.1 只读开始任务

```text
请只读调查 Own 中的“<问题或功能>”。
先读取项目相关说明和 git status，再读入口、实现与测试。
如果需要微信内部类/方法/字段，请先确认真实 APK 与 DexClub 工具可用。
列出源码证据、可能原因、下一步需要的资料和未验证项。
不要修改文件、运行构建、连接 MCP、安装模块或操作微信。
```

### 14.2 修复 Bug

```text
修复 Own 的“<Bug>”。
微信版本/versionCode：<实测值或未知>；Android：<版本>；ABI：<设备 ABI>。
复现步骤：<逐步描述>。
实际结果：<观察>。
期望结果：<描述>。
请先核对现有源码、状态、生命周期和公共 API；内部微信实现必须以对应 APK 的逆向证据为准。
先给最小修复计划，确认后只改直接相关文件和测试。
不改无关功能，不清除用户设置，不自动构建、提交、推送或安装。
完成后报告改动、测试真实结果和未验证版本。
```

### 14.3 新增功能

```text
为 Own 设计并实现“<功能>”。
先只读检查当前 UI 入口、相近功能、配置、公共 API、进程与生命周期。
说明默认状态、权限、线程、取消、失败回退、缓存、去重及设备测试矩阵。
微信内部结构未知时先向我索取目标 APK，并用 DexClub 提供证据。
不要猜混淆名，不要恢复未接线的旧产品入口。
得到我确认后再做最小改动；没有确认前不要修改或构建。
```

### 14.4 DexClub 逆向

```text
请用当前已连接的 DexClub MCP 检查我指定的 APK：<本机绝对路径>。
先按工具 schema 调用 open_target_session，确认并记录实际 session_id。
先核对 Manifest、versionName、versionCode、clientVersion、ABI 与目标进程。
用我提供的锚点 <日志/字符串/资源名> 搜索候选，简要说明命中依据。
然后 inspect_method；只在候选确认后导出最小必要 Java 或 Smali。
所有后续工具继续使用同一 APK 的 session_id；不要猜参数、混用会话或修改源码。
如没有对应 APK 或工具 schema 不匹配，停止并明确报告缺项。
```

### 14.5 脚本插件

```text
请只读核对 Own 脚本插件运行时与 docs/SCRIPT_PLUGIN_API.md。
我想处理插件“<名称>”的 <消息/发送/下载/配置> 问题。
先确认实际 main.java、info.prop、回调名、运行进程、线程与 Rust 引擎入口。
列出文档明确支持的 API 和仍未知的部分；未确认的微信内部结构使用 DexClub 取证。
先不要修改或启用插件，不要执行用户脚本，不要自动发送消息。
```

### 14.6 R8 故障

```text
无 R8 与有 R8 的差异如下：<观察>。
请先读取实际 APK、mapping、JNI 与反射入口，并确认两个包来自同一源码提交。
按 DEX、资源、脚本动态类、JNI 导出和 keep 规则逐项给证据。
不要连续改业务逻辑，不要加全包 keep，也不要改变正式 Release 默认压缩设置。
如需无 R8 对照，先说明临时 worktree 方案与入口支持，再等我确认。
```

### 14.7 Windows 编译

```text
请在 Own Windows 工作区先运行 Verify-OwnDev.ps1 并报告版本检查结果。
本次授权：<Compile 编译检查 / Release 生成 APK>。
不要安装依赖或联网下载；如果缺依赖先停下询问。
Release 只能使用 Own 独立签名检查流程，不读取或输出密钥内容。
构建后核对真实 APK 的 applicationId、versionName、versionCode、证书与 ABI。
不提交、不推送、不安装 APK；如果命令失败，报告退出码与实际错误。
```

### 14.8 个人 GitHub 上传

```text
请准备把当前 Own 项目上传到我的新个人 GitHub 仓库。
先只读检查 git status、main 分支、origin、.gitignore 和许可证文件。
不要迁移旧 Git 历史，不要自动创建仓库、设置 remote、提交、推送或运行 Actions。
列出可能敏感或本机专用的文件名，不打开密钥内容。
等我提供 clone URL 并明确授权对应动作后，再按清单逐步执行。
```
---

## 15. 术语与停止条件
**源基线**是用于追踪继承代码的版本，不等于新项目发行版。  
**目标 APK**是实际取得并读取元数据的安装包，不是教程示例路径。  
**`session_id`** 是一次 APK 分析会话标识，不是微信账号或 DSH 对话编号。  
**MCP namespace** 是 DSH 给服务器工具名添加的本地服务器前缀。  
**静态证据**说明文件或 APK 中存在某个结构，不保证其在设备中执行。  
**设备验证**必须指出具体设备、微信版本、操作步骤和观察到的结果。  
遇到端点未知时停止 MCP 连接配置。  
遇到服务启动命令未知时停止启动本地服务。  
遇到 8.0.81 APK 缺失时停止 8.0.81 内部结构适配结论。  
遇到签名文件缺失时停止 Release 签名，不生成替代密钥。  
遇到工作树中有用户改动时停止覆盖或清理。  
遇到工具脚本参数尚未落盘或未经验证时停止构建，不臆造开关。  
遇到用户只授权检查时停止所有写入、构建、连接和远端动作。  
遇到缺少真机结果时，结论必须保留真实设备验证边界。  
---

## 附录 A：本指南依据与状态
Own 项目身份与个人工作流以当前 Own 仓库实际文件和用户确认的配置为准。  
脚本接口以 `docs/SCRIPT_PLUGIN_API.md` 与 `app/src/main/assets/script_plugin_agent_guide.md` 为准。  
Rust 脚本引擎细节以 `docs/RUST_SCRIPT_ENGINE.md` 为准。  
微信公共 API 以 `docs/WECHAT_APIS.md` 为准。  
功能生命周期和 DexKit 规则以 `docs/FEATURE_FRAMEWORK.md` 与相关源码为准。  
当前 Windows DSH MCP schema 以已安装版本的 MCP manager / MCP client 文档为准。  
本指南没有替用户建立 MCP server、运行 DexClub、检查私钥或修改 DSH 配置。  
DexClub 的 Windows 程序、实际端点、服务启动命令和网络转发方式尚待用户提供。  
目标微信 8.0.81 APK 与其实际 versionCode 尚未提供。  
Own 目标 `dev.yoo.own` 尚待构建后从 APK 实际核对。  
Own 独立签名密钥尚未由本指南创建或检查。  
本指南不宣称 Own 8.0.81 已适配、已构建或已在真实设备验证。  
