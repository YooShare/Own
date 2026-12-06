# Own 1.0.1 / Code2 验证记录

日期：2026-12-07；唯一修改工作区 `E:\deepseek\Own`；基线为 Own 1.0.0 提交 `4504c1307b794ce7603041a38a286b87daeab5c6`。

## 行为变化与研究依据

用户要求研究 [Hchat-dev/Hchat-alt-entry](https://github.com/Hchat-dev/Hchat-alt-entry)，复用动态定位、缓存、逐项失败隔离，使模块不再因固定微信版本允许表而完全无法加载。实际只读参考固定为 [b9863a7be030823f1d53ec0f1db69b07c4d74fec](https://github.com/Hchat-dev/Hchat-alt-entry/commit/b9863a7be030823f1d53ec0f1db69b07c4d74fec)，没有构建或修改该仓库。来源、改造及边界见 [跨版本设计](OWN_101_CROSS_VERSION.md)、[功能专项](OWN_101_DYNAMIC_FEATURES.md)、[缓存与隔离](OWN_101_CACHE_ISOLATION.md)。本轮不用 DexClub。

- 原触发：微信 name/Code 没有匹配78/80/81 profile，OwnModule 与 HostRuntime 提前退出；若局部目标变化，一些功能也只检查profile返回null。
- 当前期望：包名、精确进程、64位、框架/应用身份与版本元数据有效时进入；独立解析各能力。已知绑定验证后复用，变化/未知版本按特征和完整结构定位；零/多候选仅停止该项。无法识别的能力不报告 installed 或业务成功。
- 缓存完整比较运行身份与全部schema，当前loader重解析descriptor；不因重启loader随机hash而每次清缓存；不会在主线程做新增DEX查询。
- 配置与插件路径、公开 WA/Rust/JNI 接口及已有Own签名不重新迁移。`dev.own / 1.0.1 / Code2` 支持同签名升级。

## 实际执行的检查

| 检查 | 结果与范围 |
|---|---|
| `run_own_dynamic_core_tests.py` | 25断言通过；真实HostLoadPolicy/LocalMessageBinding，未知身份、重命名完整图、dirty setters、正ID、原始row时间、原异常 |
| `run_own_local_locator_tests.py` | 15断言通过；真实Java定位器，完整缓存命中不搜索、换identity搜索、无匹配一次、主线程拒绝、不完整/歧义拒绝、坏候选继续核对兄弟与loader恢复 |
| `run_own_cache_isolation_tests.py` | 退出0；直接编译真实缓存、FeatureManager、Scheduler、HookRegistry、WeChatVersionApi和WechatApiFeature，注入单项失败/取消及跨JVM writer-reader |
| `run_dexfinder_resolver_lifecycle_tests.py` | 13断言通过；抽取真实runResolver/record/skipCapability，异常清attempt、兄弟继续、主线程不scan、明确未命中一次 |
| `run_dynamic_feature_tests.py --compile --locator` | Java合同31 + 实际Kotlin定位器32断言通过；未知name/Code、重命名、缓存坏值/命中、零/多候选、缺Emoji不阻断QBar、Finder缺mask、主线程和瞬时loader异常 |
| `verify_dynamic_feature_evidence.py` | 本地78/80/81真实APK均通过；SNS内联歧义、quote extra、QBar16参、Finder caller/mask特征校验 |
| `verify_own_local_graphs.py` | 78/80/81均通过；同组规则各一个本地消息图/SQLite owner，七个字段writer各唯一 |
| `verify_wx8081_contracts.py --jvm` | 81既有静态合同及真实生产Java合同74断言通过；新增依赖纳入fixture编译 |
| `run_notice_fix_tests.py` | 修订未知版本进入发现的旧断言后，22/22通过，0跳过 |
| `run_wx8080_binding_tests.py` | 补动态边界依赖并区分已知profile/启动policy后，229断言通过；78/80独立ClassLoader夹具 |
| `run_yoo_namespace_tests.py` | 27/27通过 |
| `run_plugin_compatibility_tests.py` | 5/5通过 |
| `run_yoo_storage_tests.py` | 17/17通过；JDK21.0.10/Kotlin2.4.20 |
| `run_module_resource_context_tests.py` | 10个边界场景通过 |
| `run_product_contract_tests.py` | 13/13通过 |

首轮整合回归的22项消息套件有1个旧“未知profile不调用resolver”断言失败；该行为正是本轮改动，修订后验证仍不触达存储、不确认写入。旧profile抽取runner还因新增动态类型/HostLoadPolicy缺失而编译失败；补限定边界后重跑成功。失败没有改写成成功日志，最终结果来自重跑。

## 最后审查与源码修正

只读交叉审查发现主DexFinder在查询前记attempt、内部catch吞异常可能误终止瞬时失败。现top-level catch向当前resolver上报，失败移除attempt，调度器只在查询完成且目标仍不就绪时markNoMatch。SQLite异步补装使用实际shape/schema的ready predicate。相关抽取生产helper回归13个断言通过，已列于表格；13个整合runner最后一次执行均退出0。

动态本地消息定位中，候选解析异常会继续核对兄弟候选，但本轮标记incomplete；不完整搜索既不接受“剩余唯一图”也不判定永久无匹配，保留Throwable并交有限重试。此修正已由实际生产Java helper的15个fixture断言覆盖。

## 构建与最终APK

本轮使用既有Own证书，没有新生成或替换签名。证书 SHA-256：

```text
f431a4ab265ba2bd10b6aff818ee998fb04bf31f8ac39777ddf4e4762b96e494
```

JDK21、Gradle9.7.1、AGP9.4.1、Kotlin Compose2.4.20、Compose1.12.0、SDK37/minSDK27保持。项目Compile通过（3分23秒），首轮Release/R8通过（2分44秒）。审查修正后最终源码Release退出0（3分20秒，52任务：12执行、40 up-to-date）；随后仅补入参考项目MIT许可/版权与来源资产，交付打包再次退出0。最终表格哈希针对含许可的实际交付APK。构建保留R8和资源压缩，没有全包keep或无R8对照；既有入口跳过lintVitalAnalyzeRelease与checkReleaseAarMetadata，不宣称这两项已独立完整验证。

| 最终产物 | 核验结果 |
|---|---|
| APK | `dist/Own-1.0.1.apk` |
| 包/版本 | `dev.own / 1.0.1 / Code2` |
| 大小 | 4,404,019字节 |
| SHA-256 | `e65de121933b301043e1a72b8bf54dcd86cd0bd1b641dd73c7cdfef2d0493cf6` |
| 签名 | apksigner v2 verify通过，与1.0.0的Own独立证书一致 |
| ABI | 仅arm64-v8a，5个native库；自有JNI仍16KiB对齐 |
| 框架与脚本入口 | 13个指定类名在R8 DEX中保留；旧项目namespace无自有class_def |
| 跨版本产物特征 | 实际启用定位器锚点和新cache/schema常量保留；公开启动策略无固定微信版本literal |

完整机器报告见 [最终APK检查](../evidence/own-1.0.1/apk-validation.json)。最初增加的产物检查要求未经优化的schema字面量及未注册Emoji入口，未通过；检查最终DEX证实R8把schema折叠为带 `|` 的常量，并正常裁剪未注册的收藏表情上限代码。现按实际产物形式验证所有活动入口，没有放宽现有十四项注册边界。报告是结构/签名检查，不是Hook执行结果。

## 本地APK与未验证范围

| 样本 | SHA-256 |
|---|---|
| 8.0.78 / 3180 | `41f7dc1f720767fa78fa20dd13ea034b817bbf6ebd23dfd1324c647499c9c1ba` |
| 8.0.80 / 3220 | `024c53bfc192c463d56b66a676d9133f6d5b1cdcd435601d02d4f6632a333152` |
| 8.0.81 / 3220 | `4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a` |

三份样本证明相同静态规则可以定位不同混淆owner，不代表已在对应设备执行Hook。fixture模拟Android/DEX结果/存储边界，不能代替真实native DexKit、ART或Tinker现场验证；未知版本的name/Code和重命名结构是合成输入，没有82或未来APK/设备。

没有安装APK、启动/操作微信、读取真实聊天/插件/预设、发送消息或请求Finder网络。未来若微信改变锚点/参数含义、数据库schema、类继承、默认mask或loader路径，应仅跳相关能力并重新取证；不承诺所有更新无须人工适配。基础DexKit/native不可用、设置Activity/菜单整体变化也可能影响整个初始化或入口。当前桥接扫描基于基础APK，补丁标识与当前loader解析用于隔离和校验，不等于已扫描所有设备热更新DEX。

FastKV已启动读进程的实时刷新、真实Android跨进程同步、账号切换、UI/IME、消息/SNS/扫码/媒体行为和具体第三方插件未验收。Rust/JNI插件运行时与1.0.0记录的平台受限symlink套件本轮未重跑；不继承历史成功为本轮结论。

## GitHub交付

源码与版本提交、tag及预发布附件在本轮测试和实际APK检查完成后上传；保留v1.0.0，不强推、不改仓库可见性、不触发Actions。SDK/cache、目标微信APK、参考项目副本、签名密码和日志不进入源码提交；附件按预发布标注。上传前检查工作树/暂存清单、`git diff --check`、`git diff --stat`以及秘密格式扫描，上传后回读远端SHA与附件digest。
