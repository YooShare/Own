# 微信 8.0.81（3220 / arm64-v8a）静态证据

## 样本身份与范围

| 项目 | 本地核验结果 |
|---|---|
| APK | `WX/weixin8081android3220_0x28005111_arm64.apk` |
| 文件大小 | 296,164,820 字节 |
| SHA-256 | `4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a` |
| Manifest 包 / versionName / versionCode | `com.tencent.mm` / `8.0.81` / `3220` |
| APK 声明 ABI | `arm64-v8a` |
| DEX | 18 个 |
| v2 签名 | 本地校验通过；证书 SHA-256 `0fe4ff85c215918396dadc7cd8ce6963339af33d37751a56e54c7206b63a3c7c`，与本机 8.0.80 样本相同 |
| Application | `com.tencent.mm.app.Application`，父类 `com.tencent.tinker.loader.app.TinkerApplication` |

这是本机 APK 的静态核验；签名证书相同不独立证明分发来源。未读取账号/聊天数据。未使用 DexClub、未安装微信或运行 APK。**8.0.81 与 8.0.80 的 versionCode 都是 3220，适配分派必须同时精确匹配 versionName 和 versionCode。**

工具：Android SDK `aapt`/`apksigner` 与仓库只读 DEX 解析器 [`scripts/apk_evidence/dex.py`](../scripts/apk_evidence/dex.py)。可重跑静态合同检查：

```powershell
python .\scripts\verify_wx8081_static_bindings.py
```

该脚本固定校验本样本 SHA-256、18 个 DEX、消息对象与存储签名、服务注册类型、数据库 wrapper 和表情上限锚点。它不执行微信代码，不能代替 ART、设备或热更新状态检查。新增 adapter/quote/SNS/QBar/Finder 与 private 字段 getter 的取证和专项检查见 [剩余专项合同证据](WECHAT_8081_CONTRACTS.md)。

## 与现有 8.0.80 绑定的差异

本机 8.0.80 样本 SHA-256 为 `024c53bfc192c463d56b66a676d9133f6d5b1cdcd435601d02d4f6632a333152`。两个 APK 的包名、Code、ABI 和签名相似，但对下列 Own 旧 profile 类名的检查显示 8.0.81 不可照搬：

| 合同 | 8.0.80 证据 | 8.0.81 证据 |
|---|---|---|
| 消息对象 / 存储 | `com.tencent.mm.storage.f9` / `com.tencent.mm.storage.g9` | `com.tencent.mm.storage.i9` / `com.tencent.mm.storage.j9` |
| 消息服务 / registry | `gp3.c4` / `zp0.j1` | registry 参数 `gt3.c4.class` / `jr0.i1`，存储 getter owner 为 `com.tencent.mm.plugin.messenger.foundation.h2` |
| 消息查询 | `g9.U3(String,long):f9` | `j9.S3(String,long):i9`，同体有 `getBySvrId` 与 `msgSvrId=?` 锚点；`R3` 是 `getByMsgSeq`，`O3` 是 `getByCreateTime`，不能互换 |
| 持久化消息字段 | 8.0.80 的 f9/g9 独立定义 | i9 → oz0.q3 → tm.d8；tm.d8 定义 `field_msgId`、`field_msgSvrId`、`field_type`、`field_status`、`field_isSend`、`field_createTime`、`field_talker`、`field_content`、`field_flag`、`field_lvbuffer` |

8.0.81 的精确消息调用链：

- `jr0.i1.v(Class):or0.a` 是 public static registry 入口。`com.tencent.mm.plugin.messenger.foundation.h2` 继承 `dn5.w` 并实现 `gt3.c4`；`gt3.c4` 扩展 `or0.a`。原生 `foundation.b3.a(String,String)` 在 pc62 `const-class v3,gt3.c4`、pc64 直接将 v3 传入 registry，返回后再 cast `gt3.c4` 与 `h2`；服务查询参数必须是接口 `gt3.c4.class`，不能使用具体 h2.class 代替。
- h2 的实例方法 `hk():com.tencent.mm.storage.j9` 返回消息存储。
- `j9.Dc(i9):long` 调入 `j9.Ec(i9,boolean,boolean):long`；同体含 `MsgInfo processAddMsg insert db error`。微信自己的 `com.tencent.mm.plugin.messenger.foundation.b3.a(String,String)` 新建 i9、设置 talker/type/content/status/time 后调用该入口。这是静态调用关系，不等于 Own 已在设备成功插入消息。
- tm.d8 的字段访问证实：`i1(int)` 写 isSend、`r1(String)` 写 talker、`q1(int)` 写 status、`Y0(String)` 写 content、`a1(long)` 写 createTime、`setType(int)` 写 type、`w0():int` 读 flag、`d1(int)` 写 flag。
- `ym5.d0` 有 `MicroMsg.SqliteDB` 锚点与 `m/n/w(String,String,ContentValues):long`、`q(String,ContentValues,String,String[]):int` 形状，匹配 Own 的 SQLite wrapper 结构合同。
- `cs.b0.a():int` 是 public static 无参 int，方法内精确含 `CustomEmojiMaxSize`；用于 81 的上限定位。它的运行时调用覆盖范围仍需设备确认。

源码已经建立独立 `8.0.81/3220` profile。除本报告的消息与 SQLite wrapper 绑定外，adapter/quote/SNSRouter/QBar 和 Finder 专项也已基于该 APK 独立取证并接入，见 [专项报告](WECHAT_8081_CONTRACTS.md)；没有借用 8.0.80 描述符。表情上限特性另按精确 8.0.81 锚点定位。消息 private 字段及 public getter 已核对，但原 row 排序时间必须绕过 `i9.getCreateTime()` 的 share_msg 显示时间 override，继续递归读取 private `field_createTime`。

## 启动身份与未确认范围

- 8.0.81 Manifest 的 Application 仍是 `com.tencent.mm.app.Application` / `TinkerApplication`；`attachBaseContext(Context)` 调父类。相对 8.0.80，`Application.attachBaseContext` 指令码 SHA-256 从 `4c096f6709d86fc6d0f6423e93c67e89f2d144a93d862c0757ce1b296ce3e1c0` 变为 `03fff29546b3e9db551a3a6e5d0adad7f096e21b9d5811cf2c44a2ca4209e0cd`。只有静态差异，不能据此推断 Tinker 实际加载结果。
- Manifest 有 `:appbrand0` 至 `:appbrand4`；Own 进程范围仍精确限制在主进程与这五个已列出的 AppBrand 进程，未放宽其他进程。
- DEX 中出现 `0x28005111` / `clientVersion` / Tinker 相关字串；它不是运行中 clientVersion、补丁 ID 或 Tinker 状态证明。
- adapter/holder、引用 extras、SnsRouter、QBar、Finder detail 的 81 独立合同已补取证、接入并做静态/合成检查，详见 [专项报告](WECHAT_8081_CONTRACTS.md)。这不证明滑动引用、复读、朋友圈防撤回、扫码或视频号详情已在设备实际成功。
- Own Release APK、R8、签名、ART Hook、主进程/AppBrand 真机行为均未由本静态报告验证。
