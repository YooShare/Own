# Own 1.0.1 动态功能专项

本专项只修改滑动手势、模拟相机扫码、SNS 旧主页路由、视频号详情，以及保留源码中未注册的收藏表情上限定位合同。收藏表情上限没有新增到当前十四项产品注册表，Release/R8可裁剪其未使用代码；本轮没有扩展设置入口。未知微信的 versionName/versionCode 不再阻止这些功能进入特征定位；它们不会借用其它版本的混淆 owner。能够唯一识别合同的项目独立加载，没有唯一合同的项目独立跳过。静态 APK 检查、独立源码编译与设备行为分开记录。

## 参考与来源

只读参考仓库为 [Hchat-dev/Hchat-alt-entry](https://github.com/Hchat-dev/Hchat-alt-entry)，本轮固定 commit `b9863a7be030823f1d53ec0f1db69b07c4d74fec`，本机副本位于 `.dev-tools/hchat-alt-entry-reference`，没有修改或构建它。

以下现成定位逻辑与锚点来自该提交实际源码：

- [SwipeQuoteFeature.kt](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/hooks/items/swipequote/SwipeQuoteFeature.kt)：`MicroMsg.ChattingDataAdapterV3`、`_onBindViewHolder[`、`msgInfo`、`invalid quote msg id`，以及缓存描述符/后台预定位思路。
- [FakeScanCameraFeature.kt](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/hooks/items/fakescancamera/FakeScanCameraFeature.kt)：QBar 双精确字符串 `MicroMsg.QBarStringHandler`、`key_offline_scan_show_tips`，及 runtime key 加策略 schema 的缓存方式。
- [SnsAntiRecallFeature.kt](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/hooks/items/moments/SnsAntiRecallFeature.kt)：`enableFlutterSNSPage` 和 `com.tencent.mm.plugin.sns.router.SnsRouter` 双精确字符串。
- [FinderFeedDetailResolver.kt](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/hooks/items/shortvideo/FinderFeedDetailResolver.kt)：原生 endpoint `/cgi-bin/micromsg-bin/findergetcommentdetail`，单候选、构造/回调绑定和缓存思想。参考只有旧四参数请求，不能据此推断新版默认参数。
- [EmojiCollectionLimitFeature.kt](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/hooks/items/emojilimit/EmojiCollectionLimitFeature.kt)：`CustomEmojiMaxSize` 精确字符串和 `public static ()int` 入口。

完整参数、返回值、static/abstract、唯一性和调用关系的加强校验属于 Own 本次改动。Finder 的 34 参数与 `-8256` 默认 mask 来源于 Own 已有 [81 专项合同](WECHAT_8081_CONTRACTS.md) 及 80/81 原生调用证据；不会把参考四参逻辑扩展到任意构造。

## 合同与失败边界

生产实现为 [DynamicFeatureContracts.java](../app/src/main/java/dev/own/compat/DynamicFeatureContracts.java)、[HostFeatureLocator.kt](../app/src/main/java/dev/own/dexkit/HostFeatureLocator.kt)、[HostFinderDetailLocator.kt](../app/src/main/java/dev/own/dexkit/HostFinderDetailLocator.kt) 与 [FinderDetailContract.java](../app/src/main/java/dev/own/compat/FinderDetailContract.java)。

| 项目 | 动态识别及恢复缓存时的校验 | 未命中行为 |
|---|---|---|
| Swipe 完整绑定 | 三字符串锚点；实例、非 abstract、`(holder,int):void`；继承 `WxRecyclerAdapter`；holder 继承链有 `itemView:View`；覆盖并实际调用同形状父方法 | 停止该轮滑动安装；不会猜聊天 adapter 混淆名 |
| Swipe 局部绑定 | `holder`、`payloads`；与完整绑定完全相同 holder；父类 `(holder,int,List):void`；唯一候选 | 不安装不完整的完整/局部绑定 Hook 对 |
| Swipe 取消息 | 从已定位 adapter 的稳定 `getItem(int):Object` bridge 的实际调用目标，选择唯一 `(int):消息类`；消息类递归具备 `field_msgId:long`、`field_type:int`、`field_content:String`、`field_talker:String` | UI 绑定回调不再另起 DEX 查询 |
| Swipe 引用 | 原生 invalid-id 日志；`ChatFooter(String,long,extra):void`；extra 有稳定 `getMd5():String` / `getEndIndex():int`；实际调用 `(String,long):消息类` | 引用不执行未知参数的宿主方法 |
| SNS 路由 | 双精确字符串，`public instance ()boolean`，有稳定 `SnsMethodCalculate.markStartTimeMs(String,String)` 调用，且不调用 owner 自身另一 `()boolean` gate（78 的内联 f/i 调自身 h，原始 router 不调） | 只跳旧主页路由；数据库防撤回 Hook 独立保留 |
| QBar | 双精确字符串；实例、完整 16 参数、void；callback 接口有唯一 `(int,Bundle):void`；scanner view 接口；报告类型与 protobuf 结果继承；参数 3/4 的策略不变 | 非 16 参数或角色变动跳过扫码项 |
| Emoji | 精确 `CustomEmojiMaxSize`；唯一 `public static ()int` | 只跳表情上限；不再按 80/81 版本号和 owner 分派 |
| Finder 已知 profile | 本版本独立构造/回调/分发完整合同经校验后作 fast path；失败继续特征定位 | 不尝试其它版本 owner |
| Finder 动态 | endpoint 构造锚点；仅完整 34 槽形状；所有 primitive/String/Integer/byte-string 槽精确匹配，混淆对象槽按 protobuf 继承、Finder storage 或 Kotlin marker 角色匹配；回调/分发覆盖且实际调用父方法；同一 `tryGetFinderObject` 原生三参调用者含 `-8256`，同时调用该构造与该分发 | 未知四参、32/35 等签名以及歧义均 fail closed；不猜默认 mask |

Finder 的混淆参数、callback 名、dispatch 名和返回类型从唯一候选实际 Class/Method 生成，再按整组精确描述符恢复；不会硬写其它版本的 obfuscated 参数。其原生 caller 的常量与调用关系是结构证据，不是通用字节码数据流解释器；如果微信修改同形状构造的语义或 mask 含义，仍须重新取证与设备验证。

未知版本的 Swipe 消息读取优先递归读取稳定 private `field_*` 字段，不评分猜测正文；81 继续已证实的 public getter 映射。所有反射沿用 `KavaReflector`。手势、消息正文、账号内容不会写入新定位日志。

## 调度、缓存与隔离

所有查询复用 FeatureContext 的现有 bridge，并由 `DexInstallScheduler` 的串行安装任务调用。新 helper 自身拒绝主线程查询。触摸、行绑定和扫码 Hook 回调只使用已解析成员；SNS 的 DEX 路由定位从同步安装拆到独立 `sns_anti_recall:router` 任务。

描述符仍经 `DexMethodCache` 保存；持久 runtime identity 及功能 schema 一同区分宿主版本、Code、clientVersion、APK和已加载热更新。ClassLoader实例不进持久key，各描述符在当前loader内重解析，不跨loader复用旧Method对象。缓存恢复先验证完整结构及成员间关系；恢复命中不重扫 DEX。当前 runtime/schema 完成查询后零候选或多候选调用 scheduler 的 `markNoMatch`，不误标安装成功；bridge/loader 异常保留原始 Throwable，由共享调度器有限重试。Finder 无唯一合同时只终止 `shared:finder_feed_detail` 项。

新 schema 为 `own_dynamic_features_v1` / `finder-structural34-v1`。旧策略缓存不作为新定位成功的依据。SNS 数据库单个 Hook 的异常不再中断其它数据库方法或路由调度；QBar 与 Emoji 只有获得非空 Hook 句柄后才报告安装成功。

## 本地复验

```powershell
python scripts/run_dynamic_feature_tests.py --compile --locator
python scripts/verify_dynamic_feature_evidence.py --out .dev-tools/dynamic-feature-evidence.json
```

[合成与独立类型检查](../scripts/run_dynamic_feature_tests.py) 编译实际生产 Java 合同；宿主 fixture 使用未知版本名/Code、重命名成员、private 父类消息字段、static/错误返回值干扰、重复候选、改变的 Finder 参数及不支持的未知四参。真实 Java 合同共 31 个断言通过。`--locator` 的 32 个断言通过，并通过 [合成 DEX 结果提供器](../scripts/dynamic_feature_locator_fixtures.py) 编译并执行实际两个 Kotlin 定位器，覆盖未知 name/Code 的完整定位、78/80/81 profile fast path 失败后回退、命中缓存不搜索、错误缓存重定位、零/多候选拒绝、缺失 Emoji 不阻断 QBar、无原生 mask 的 Finder 拒绝、主线程拒绝查询，以及 bridge/方法或构造 ClassLoader 异常不误标永久 no-match。这里使用合成查询与内存缓存，真实 APK/ART/native DexKit 仍需分开验证。`--compile` 以已有 Own 基线编译类、本地 SDK/DexKit API 和 Kotlin 2.4.20 对变更 Java/Kotlin 逐项类型检查；该检查已通过，只报告一处既有 Java List 风格 warning。它依赖已有 build classes，不等同于项目 Gradle 构建或最终 APK 验收。

[取证脚本](../scripts/verify_dynamic_feature_evidence.py) 只读解析 WX 中的 78/80/81 APK，列出原始锚点数量、完整方法签名、super/interface、调用关系与 `-8256` 常量。原始包含匹配统计如下（最终入口还需执行合同过滤）：

| 样本 | bind | payload | quote | SNS 双锚点 | QBar 双锚点 | Emoji 包含串 | Finder endpoint 构造 |
|---|---:|---:|---:|---:|---:|---:|---:|
| 8.0.78 | 1 | 1 | 1 | 16 | 1 | 3 | 2 |
| 8.0.80 | 1 | 1 | 1 | 1 | 1 | 3 | 1 |
| 8.0.81 | 1 | 1 | 1 | 1 | 1 | 3 | 1 |

78 的双 SNS 字符串已被内联到多个调用者；即使先按实例 `()boolean` 过滤仍有多个，不能取首个结果。最终按稳定监控与自身 gate 的调用关系收敛至原始路由；不依赖 DexKit 是否保留重复 invoke 计数。Emoji 的包含匹配还包括 `getCustomEmojiMaxSize: %s` 日志和一个配置写入方法，生产必须精确匹配字符串并检查 static/完整签名。

本专项未运行项目 Gradle、构建参考仓库、commit、push、访问聊天/插件/凭据、安装模块或请求微信网络。项目完整构建、R8/最终 DEX、签名与 GitHub 发布由主任务另行记录。没有目标设备验收；未知版本仅在合同可识别时尝试对应项，不声称未来微信更新全部兼容。
