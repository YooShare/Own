# Own 1.0.1：DexKit 缓存与单项失败隔离

本轮范围为缓存身份、方法描述符恢复、功能调度和公共 API 安装隔离。研究参考为用户指定的 [Hchat-alt-entry](https://github.com/Hchat-dev/Hchat-alt-entry)，本机只读快照 commit `b9863a7be030823f1d53ec0f1db69b07c4d74fec`；未修改或构建参考项目。沿用其方法描述符缓存、统一串行安装器与逐功能异常边界，并修正其 schema 比较与默认启用问题。启动策略、各功能定位及 DexFinder 解析规则由本轮其它改动负责。

## 可复现问题与修改

旧 `DexCacheIdentity.sameRuntime` 在前七段相同后返回成功，因而功能追加的 schema 被丢弃；旧 `stable` 尾段也没有表达缓存格式版本。现在持久 key 依次包含包名、versionName、versionCode、clientVersion、Tinker ID、已加载 patch ID、APK 时间戳、格式 `own-dex-v2`，再保留调用者附加的全部功能 schema。每段均参与相等比较；格式未知、关键版本/时间戳缺失、旧 `stable` 和旧 loader 尾段均拒绝。字符串分隔符转义避免字段边界碰撞。

ClassLoader 实例身份只保留在版本信息的诊断字段，不纳入持久 key。重启得到新 loader 不会单凭实例 hash 触发全量扫描；同进程 loader 变化后也不复用任何缓存 Method。每次从描述符通过当前 loader 重新解析，检查完整参数/返回类型描述符和 owner Class 身份；构造函数同样检查，列表任一描述符失效则整体缓存未命中。patch ID 优先读取 loader 的补丁标记，再读取实际 Tinker dex 路径，不再把磁盘上最新但尚未加载的 patch 目录当成本进程已加载身份。

`loadCrossProcess` 使用同一严格身份比较，仅在包体、补丁与所有 schema 完全相同时恢复描述符，再用读进程 loader 校验。沿用 `OwnStorage`/FastKV 和已有 SharedPreferences ABI，identity 与描述符在同一 editor 内同步提交；读取使用同一 `all` 快照核对身份和值，拒绝读取时不清空其它进程可能刚写入的缓存。本轮没有引入第二套存储。已启动 FastKV 读进程的刷新遵循原有存储语义，不承诺主进程新写入可实时推送给已启动子进程；跨 JVM fixture 证明的是持久描述符与身份合同，不是 FastKV 磁盘格式或真实 Android 进程同步。

`FeatureManager` 的 onInit/install/onConfigChanged 异常均只影响当前功能，配置派发的 featureId 调用也进入单项异常边界。isEnabled 抛异常时跳过功能。相同对象重复注册及已成功安装功能重复 installAll 不会再次安装。

公共 API 的启动期 local-message、network、message-event、database-wrapper 及预热后的每个 API 独立隔离，保留原始 Throwable。一个 API 安装抛错后仍继续尝试其它 API；取消异常继续向调度器传播。DexReady/WARMUP 只表示扫描阶段已结束，功能可用性仍由各 API 的 operational/installed 状态决定；失效代次不发布旧 DexReady。

`DexInstallScheduler.markNoMatch(key)` 表示已成功完成搜索但没有唯一可用目标，在当前安装代次内终止该 key，不设置 installed。专项定位调用方应仅在明确零/多匹配时使用，查询异常、取消或瞬时运行时依赖未就绪不得标记。传统 Boolean 安装入口保持不变，依赖未就绪仍允许初次加最多六次重试；耗尽后重复 schedule 不会无限重置预算。待重试任务也不会因 ready 重复通知提前执行。取消清理闭包、延迟回调和队列任务；HookRegistry 安装租约阻止旧代任务重新挂钩或推进 ready。新代次或 cancelAll 清理后可重新安排任务。

数据库/私聊免打扰补装在 resolveAll 已结束时不重复全局定位；永久未命中退出当前任务。命中目标但 Hook/依赖尚未就绪时保留有限安装重试。`DexFinder.runResolver` 现区分完成与异常：resolver 自身的顶层异常 catch 会通过当前 resolver 租约上报失败并清除“已尝试”标记；主线程补定位仅在查询及结果谓词都成功完成且仍未命中时调用 `markNoMatch`。因此桥接/解析异常走调度器有限重试，明确未命中不重复扫描。SQLite wrapper 补定位的 ready 谓词要求当前 ClassLoader 下的结构验证通过且 `sqlite-anchor-v1` schema 匹配，不再用恒 false 谓词误报永久未命中。

## 本轮合成验证

入口：`scripts/run_own_cache_isolation_tests.py`。使用 Own 项目内 JDK `21.0.10`、缓存 Kotlin `2.4.20` 和缓存真实 DexKit `DexMethod` JVM 解析器；不调用 Gradle，不联网下载依赖。生产缓存、FeatureManager、DexInstallScheduler、HookRegistry、版本 API 和 WechatApiFeature 均直接从当前源码编译；Android、存储和宿主 API 副作用使用边界 fixtures。

覆盖：

- 逐段更改包名/name/code/clientVersion/Tinker/patch/APK 时间戳/格式/功能 schema 均拒绝；旧 stable 与畸形相同 key 也拒绝。
- 两个隔离 URLClassLoader 读取同一描述符后得到各自 Class；owner 缺失、返回类型不符、列表部分失效均拒绝。
- loader 实例诊断身份不同而持久 key 相同；已加载 patch-a、patch-b 与基础 loader key 相互隔离。
- onInit/install/config 的 A 抛错后 B 继续；开关检查抛错时不安装；featureId 异常不阻断后续配置派发；重复安装去重。
- 无匹配任务只执行一次；瞬时依赖第二次成功；最多初次加六次重试，重复 schedule 不重置；ready 重播不绕过延迟。
- 安装进行中取消并推进 HookRegistry 代次，旧任务不能 Hook/重试/推进 warmup，新代同 key 可安装。
- 对真实 WechatApiFeature 注入 network/SNS 安装失败，其余预热 API、API 发布和扫描完成通知仍继续。
- 独立 writer JVM 同步提交 identity+descriptor，reader JVM 重读成功；不同 patch 拒绝。
- `scripts/run_dexfinder_resolver_lifecycle_tests.py` 从当前 `DexFinder.java` 原样抽取 `runResolver`、失败记录、attempted 清理和 `skipCapability` 方法编译，13 项断言覆盖 A 瞬时失败后重试、A 失败不阻断 B、主线程不执行查询和成功零结果只查询一次。SQLite ready 谓词的 schema/shape 由生产编译和 review 核验。

2026-12-07 合成测试通过，退出码 `0`。这是源码/JVM 合同验证。APK 构建、R8、8.0.81/3220 的 Android ART Hook、Tinker 实际路径格式、FastKV 已启动进程刷新及其它微信版本真机行为未由本分项验证。未运行项目 Gradle、commit/push、微信、用户插件或凭据操作。
