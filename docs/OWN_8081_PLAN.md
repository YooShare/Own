# Own：微信 8.0.81 适配起点

> 2026-12-07更新：真实8.0.81/3220 ARM64样本已核验，独立81合同、dev.own迁名、新签名Release/R8与APK检查已完成。当前结果见 [验证记录](OWN_100_VALIDATION.md)；仍待设备验收。本轮按用户要求不用DexClub。下文保留开始调查前的计划，不代表当前状态。

## 初始化时的历史状态

- 基于 wx-enh 3.0.7 / Code44，基线提交 `a3c416c589a6da665ef118b0bf2da4d9681b56bf`。
- 已准备独立工程身份、源码、Windows 工具链与开发指南。
- **尚未提供目标 APK，8.0.81 的实际 versionCode、热更新及运行时入口均未确认。**
- 尚未为 Own 构建 APK、创建签名、安装模块或执行真机测试。
- `WeChatHostProfile` 继承的精确允许表仍为 8.0.78/3180 与 8.0.80/3220，未擅自增加81或关闭保护。

## 第一次交给 DSH 的任务

在 Own 工作区发给 AI：

```text
先读取 AGENTS.md、docs/AI_CODING_TUTORIAL.md 和当前 git status。
请先只读调查 Own 的微信 8.0.81 适配起点，不修改、不构建。
我会提供真实 APK 路径和复现目标。先确认 DexClub MCP 可用，打开该 APK，记录 session_id，核对 Manifest 中 versionName/versionCode、ABI、热更新状态。
随后检查 WeChatHostProfile、模块入口、DexKit 调度与缓存、设置入口、消息/脚本公共能力，在同一 target session 中形成证据。
不要猜混淆名，不要只改版本白名单，不要套用8.0.78或8.0.80的descriptor。
报告已确认入口、失配位置、拟修改文件、R8/JNI风险和最小测试方案；缺APK/设备就明确写未验证。
```

## 实施顺序

1. 取得真实8.0.81 APK并记录 SHA-256、版本名、版本Code和架构。
2. 验证 DexClub 工具连接；Windows 路径仅在服务端也位于 Windows 时才可直接使用。手机服务要使用手机可见的APK绝对路径。
3. 比较启动/版本保护、公共 Dex 定位、设置入口以及要优先验证的一项实际功能。没有证据不要修改其余功能。
4. 有证据后做最小适配，保留按微信版本、热更新和ClassLoader区分的缓存；失败不误标记为已安装。
5. 用户明确要求后，使用独立Own签名执行编译或R8构建，再逐项做设备验证。
6. 检查模块加载、设置入口、消息方向/去重、脚本生命周期和核心功能，补充R8与无R8同提交对照。
7. 只有已确认入口并通过相应测试后，才更新允许表和兼容说明；未测功能、版本和设备始终单列。

## 验收记录模板

```text
Own提交：
Own versionName / versionCode：
微信versionName / versionCode：
APK SHA-256 / 热更新标识：
Android / SDK / 设备 / ARM64 / 主体或分身：
R8与资源压缩：
前置设置：
复现步骤：
实际结果：
期望结果：
逆向证据（session、descriptor、调用关系）：
源码检查结果：
APK构建/结构检查结果：
设备测试次数与结果：
未验证范围：
```

开发工具验证通过只证明电脑入口和工具版本可用，不证明任何微信81业务功能可用。
