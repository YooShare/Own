# 微信 8.0.81 剩余专项合同证据

## 样本与执行边界

本文补充 [主静态证据](WECHAT_8081_STATIC_EVIDENCE.md)。固定样本为 `WX/weixin8081android3220_0x28005111_arm64.apk`，Manifest 为 `com.tencent.mm / 8.0.81 / 3220 / arm64-v8a`，SHA-256 为 `4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a`。

本轮按用户指示不使用 DexClub；只使用仓库的 [标准库 DEX 解析器](../scripts/apk_evidence/dex.py) 对真实 APK 做只读、有限 owner/方法/字符串取证。未执行目标 APK、访问账号、聊天、用户插件、凭据或设备。8.0.80 与 8.0.81 的 Code 都为 3220，因此仍同时精确匹配 versionName 与 versionCode。

## 消息 private 字段与 public getter

81 的 `com.tencent.mm.storage.i9 → oz0.q3 → tm.d8` 继承链中，下列持久化字段在 `tm.d8` 为 private。逐个 getter 的 DEX 内实际 `iget/iget-wide/iget-object` 已核对，不能依赖 public field 查询。

| 字段 | 81 getter |
|---|---|
| `field_msgId:long` | `getMsgId():long` |
| `field_msgSvrId:long` | `G0():long` |
| `field_type:int` | `getType():int` |
| `field_status:int` | `M0():int` |
| `field_isSend:int` | `C0():int` |
| `field_createTime:long` | `getCreateTime():long` |
| `field_talker:String` | `N0():String` |
| `field_content:String` | `j():String` |
| `field_imgPath:String` | `B0():String` |
| `field_reserved:String` | `K0():String` |
| `field_transContent:String` | `T0():String` |
| `field_flag:int` | `w0():int` |
| `field_lvbuffer:byte[]` | `D0():byte[]` |

[WeChatHostProfile](../app/src/main/java/dev/own/compat/WeChatHostProfile.java) 新增仅供 81 的字段→getter 映射。未知字段返回 null，78/80 继续原路径。[本地消息时间读取](../app/src/main/java/dev/own/hooks/api/message/WeChatLocalMessageApi.kt) 在 81 对身份字段优先精确 getter，并保留 talker/serverId/localId 一致性检查；getter 缺失或失败返回未命中。原 row 排序时间是必要例外：`i9.getCreateTime()` 体含 `.msgsource.share_msg.createtime`，会优先返回分享消息原时间；即使反射调用父类 `tm.d8` 的 Method 仍会虚派发，因此该 API 明确提前递归读取 private `field_createTime`，避免错放系统提示位置。override 指令码 SHA-256 为 `fa2b00912205c49c5728ddd3bff5dcb68c45cc1a60941e02426614830624e4c9`。[滑动手势](../app/src/main/java/dev/own/feature/gesture/SwipeQuoteFeature.kt) 使用同一映射读取类型、内容、talker、isSend、图片路径；81 内容读取不再评分猜测其它 String getter。已有 Kava 字段读取能够遍历父类、设置 accessible 读取 private 字段，该能力保留。

消息插入 setter、`j9.Dc(i9):long`、`h2.hk():j9`、`jr0.i1.v(Class):or0.a` 和 `j9.S3(String,long):i9` 沿用已在主报告核验的独立 81 合同。registry 实参另补关键证据：`foundation.b3.a(String,String)` 的 pc62 是 `const-class v3,gt3.c4`，pc64 将 v3 直接传入 `jr0.i1.v`；pc68 cast 接口 `gt3.c4`、pc70 cast 具体 `foundation.h2` 后调用 hk。故 profile 的 service class 使用 `gt3.c4`，storage getter owner 保留 `foundation.h2`，二者不能混同。原生调用方指令码 SHA-256 为 `8a279b62c19a755381756e7bd3fee3706019787e7d6b11f7723899569bbd0d6a`。尚未绑定 81 的宿主时间生成器；本地消息仍使用模块规范化后的指定时间，不声称调用了未知原生时钟。

## 聊天绑定、引用与复读

| 合同 | 81 精确签名 / 调用证据 |
|---|---|
| 完整绑定 | `com.tencent.mm.ui.chatting.adapter.k.E0(p16.s0,int):void`，方法内有 `MicroMsg.ChattingDataAdapterV3`、`msgInfo`，调父类 `WxRecyclerAdapter.E0(p16.s0,int)` |
| 局部绑定 | `com.tencent.mm.view.recyclerview.WxRecyclerAdapter.F0(p16.s0,int,List):void`，含 `holder`、`payloads`，调用 `p16.r.h(p16.s0,p16.c,int,int,boolean,List)` |
| adapter 继承 | `k → cy3.z1 → WxRecyclerAdapter` |
| holder 继承 | `p16.s0 → p16.r0 → androidx.recyclerview.widget.k3`，绑定方法读取其 `itemView:View` |
| 消息 accessor | `k.Y0(int):com.tencent.mm.storage.i9`；`k.getItem(int):Object` 是直接调用 Y0 的 public bridge。Y0 沿 MVVM 列表取 `nr5.d.d:us5.a → us5.a.b:i9` |
| 引用入口 | `ChatFooter.v2(String,long,af5.i):void`，含 `invalid quote msg id:%s`、已撤回/未命中日志，调用 `pz0.i0.k2(String,long):i9`、`tm.d8.getMsgId()`；extra 为 `af5.i`，没有复用 80 的 `ga5.i` |

这些绑定已填入 81 profile，现有安装代码仍检查完整参数、owner、返回类型、非 static/abstract，缓存恢复同样重新核对合同。触摸回调只做反射调用，不新增 DexKit 查询。用户可见复读菜单改为 `复读[Own]`，原自绘 `+1` 保持复读语义。

关键指令码 SHA-256：完整绑定 `c02593a2dd74e775f051bf3040803c7f357aff9a1324c5c0ac0f1f00b4af2fd5`；Y0 `0395ede54495b7b001aaccb76ed4d6397cf9f478ba6687802c3441fc31ce6822`；局部绑定 `b1cdd7f03d26f36091b3a874d32ff3325564ecbe6305bffb7fdcea3192b04185`；引用 `f82da54ff374b0bfe47453153ffe62e6e8e69dc81e7da87974fdf0edcf18ada7`。

## SNS 路由、评论布局与 SQLite wrapper

`hn4.b.c():boolean` 是 public final 实例方法，方法内同时含 `enableFlutterSNSPage` 与 `com.tencent.mm.plugin.sns.router.SnsRouter`，并含 `enableFlutterSNSPage local:`、` result:`、`MicroMsg.SnsRouter`。其指令码 SHA-256 为 `da2fe2c72c385f1739720c4d3c1c85f28af60ab9aa0e033bd41931c17a8d3c5c`。81 profile 已采用 `hn4.b`，现有旧朋友圈主页开关的精确查找与缓存校验继续生效。

`com.tencent.mm.protocal.protobuf.SnsObject.op(int,Object[]):int` 保留 `CommentUserList:LinkedList`、`CommentCount:int`、`CommentUserListCount:int`。parser 对评论列表构造 `ci5.dk6`；该 protobuf 的 `op` 实际访问 `d:String`、`h:String`、`i:int`、`m:int`、`r:long`，与现有评论读取所需字段形状一致。`ci5.dk6.op` 指令码 SHA-256 为 `35fe08bc977da3ec55f07f82606cdde5fdb9616de22767d8d4fded5aad3cbd19`。这证明目标布局，未证明真实 attrBuf 变化、评论删除合并或新旧主页刷新行为。

[DatabaseWrapperContract](../app/src/main/java/dev/own/compat/DatabaseWrapperContract.java) 已有的 81 owner `ym5.d0` 经复核保留；构造体含 `MicroMsg.SqliteDB`，存在 insert-like `(String,String,ContentValues):long` 和 update `(String,ContentValues,String,String[]):int`。本专项没有为猜测的方法名扩展数据库 Hook。SNS 实际读写仍需要设备确认。

## QBar 16 参数与来源索引

81 精确入口为：

```text
xc4.v.g(Activity,String,int,int,int,String,int,int,
        ic4.d,com.tencent.mm.plugin.scanner.view.s,Bundle,
        boolean,int,boolean,ScanIdentifyReportInfo,ci5.cd0):void
```

方法同时含 `MicroMsg.QBarStringHandler`、`key_offline_scan_show_tips`。日志格式明确列出 `scanUIScene / source / codeType / codeVersion / getA8KeyScene`。DEX 共有 46 registers / 17 input words（含 this），首个参数从 v30 开始；日志前四次 `Integer.valueOf` 分别直接读取 v32、v33、v37、v34，对应参数索引 2、3、7、4，String codeType 来自索引 5。prologue 中的分支只将 null URL 换为空字符串。因此既有策略的 `args[3]=source`、`args[4]=getA8KeyScene` 位置保持成立，仍只处理既定 `(1,34)` / `(4,37)` 组合。

方法指令码 SHA-256 为 `d01196a001d2aceca5010945d23d1c3df0611e0e021a36cf64c36e9147f50d83`。新增未知/空 profile 字段的提前返回；缓存 schema 改为 `own_qbar16_source_contract_v3`。这证明静态绑定和索引，未验证相册扫码、聊天图片识码、离线扫码或实际支付场景行为。

## Finder 详情 CGI

旧版合同的真实 endpoint 为 `/cgi-bin/micromsg-bin/findergetcommentdetail`，不是由“Finder detail”名称猜测新类。由 80 的 `th2.g4` endpoint 锚点定位到 81 的 `tk2.h4`。

81 完整 synthetic 构造共有 34 个参数：

```text
tk2.h4(long,String,int,int,String,boolean,
       com.tencent.mm.protobuf.g,com.tencent.mm.plugin.finder.storage.zp0,
       long,String,boolean,boolean,String,ci5.t33,int,ci5.wb2,boolean,
       ci5.yr6,com.tencent.mm.protobuf.g,String,ci5.ke4,String,int,int,
       String,Integer,com.tencent.mm.protobuf.g,ci5.w53,boolean,String,
       ci5.bt2,ci5.mt2,int,kotlin.jvm.internal.j)
```

- 回调为 `F(int,int,String,com.tencent.mm.protobuf.f,com.tencent.mm.modelbase.o1):void`，方法调父类 `ha3.s.F`；参数索引仍为 errType=0、errCode=1、response=3。
- 分发为 `l():g56.g`，方法先记 `elapsedRealtime`，再调 `ha3.n.l():g56.g`。不能复用 80 的 `A(...,n1)` 与 `k():f06.g`。
- 81 原生调用方为 `com.tencent.mm.plugin.a8.Bm(long,String,int):eg6.l`，含 `tryGetFinderObject`、`requestFinderObject wait/notify` 锚点。
- 原生构造指令位于 pc 138，`invoke-direct/range` 使用 v1..v37，共 37 words，包含 receiver、34 参数及两个 long 的尾字。v2/v3 是 feedId、v4 是 nonce、v5 是 commentScene、v6=2、v7=""、v8=1；其它可选槽清零，v36 为 `const/16 0xdfc0` 即 -8256、v37=null。随后 pc 141 调 `tk2.h4.l()`。这些实参来自 81 本身，与 80 原生参数相同有独立证据。

[FinderDetailContract](../app/src/main/java/dev/own/compat/FinderDetailContract.java) 已返回独立 `wx8081-cgi-v1` 合同，严格匹配构造/回调/分发 owner、参数及返回类型；未知或跨版本描述符拒绝。现有 [FinderFeedDetailResolver](../app/src/main/java/dev/own/hooks/items/shortvideo/FinderFeedDetailResolver.kt) 复用该合同，不改其 pending、主线程保护、超时、feedId 校验或回调生命周期。

关键指令码 SHA-256：构造 `88faba04692c1acaf6c0efde9a978792ce646771c4f84af5a2ca0d27f2f0bd1f`；回调 `d24af9830b6360b029b5141a0f72edb9bf721d43c9632571d1a05e6e07439c04`；分发 `71a575e0c05b02dfecbf1a21fe076c0982b7c0776662073aec18e167a1c56929`；原生 Bm `d56e5664f098466c549d288b1d4fd3b6e796ab0e1b564f82ed2647e237ae16f9`。

## 可重跑检查与结论范围

```powershell
python .\scripts\verify_wx8081_static_bindings.py
python .\scripts\verify_wx8081_contracts.py --jvm
```

[专项检查](../scripts/verify_wx8081_contracts.py) 固定 APK hash，使用 DEX 检查 getter/private 字段、adapter/holder 父链与 bridge、引用/SNS/QBar 锚点及索引、Finder ABI 和原生构造实参的全部 37 words。`--jvm` 使用已存在 JDK，在临时目录编译真实生产的三个 Java 合同以及独立固定 ABI fixture，检查 81 精确 profile、跨版本拒绝、构造/回调/分发、34 参数默认值、13 getter 映射、SQLite wrapper、真实 registry 接口实参以及“父类 Method.invoke 仍虚派发 / private row 字段保持原排序时间”回归 fixture。该阶段为 **74 个断言通过**。fixture 不运行微信代码，也不测试 Android ART/Xposed。

[有限取证工具](../scripts/verify_wx8081_probe.py) 可按 `--owner`、`--member`、`--anchor`、`--calls`、`--body` 收敛结果；默认限制方法数量和原始指令 PC，不导出整包。

本专项未运行项目 Gradle、安装/启用模块、发送消息、请求视频号网络或提交/推送。主侧负责 Release 构建、R8、Own native/签名/身份与上传；其结果须另行记录。所有新增合同仍缺目标设备的 ART Hook、热更新 ClassLoader、UI 引用/复读、SNS 写回与页面、扫码来源以及 Finder 真实响应验证。静态合同和合成断言通过不能表述为“81 全部功能真机兼容”。
