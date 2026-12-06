# Own 1.0.1：跨版本加载与按能力发现

## 研究来源与实际差异

本轮按用户指定只读研究 [Hchat-dev/Hchat-alt-entry](https://github.com/Hchat-dev/Hchat-alt-entry)，固定提交 [b9863a7be030823f1d53ec0f1db69b07c4d74fec](https://github.com/Hchat-dev/Hchat-alt-entry/commit/b9863a7be030823f1d53ec0f1db69b07c4d74fec)。本地副本在被 Git 忽略的 `.dev-tools/hchat-alt-entry-reference`，未修改、构建或上传该副本。

参考项目的 [ModuleEntry](https://github.com/Hchat-dev/Hchat-alt-entry/blob/b9863a7be030823f1d53ec0f1db69b07c4d74fec/app/src/main/java/h/Hchat/ModuleEntry.java) 先按包、64位进程与生命周期进入，再创建共享 DexKit、上下文、功能注册表。它不以有限微信版本允许表阻止整模块进入。其 DexFinder、DexMethodCache 和调度器通过字符串/方法形状、持久描述符和串行安装实现兼容；FeatureManager 在功能边界捕获异常。Own 原有不少公共 API 已继承此类定位逻辑，1.0.0 新增的精确版本门及若干专项对 profile 的强依赖成为跨版本断点。

本次复用这些机制和已存在的锚点，并加强完整签名、候选唯一性、调用/字段关系、缓存 schema 与失败状态。参考仓库的 [MIT许可及版权](../app/src/main/assets/third_party/Hchat-alt-entry/LICENSE) 与来源说明随源码和APK保留，不因Own迁名删除来源。没有照搬参考本地消息中的按混淆方法名 `x` 搜索、Unsafe 分配或 void 调用返回 `1L` 视为插入成功的旧分支；仍以真实原生存储返回正 ID 才确认成功。

## 新启动与能力链

```text
API102 PackageReady / Application.attach
  → com.tencent.mm + 精确进程 + 64位 + 有效包版本元数据
  → Application.onCreate 后解析当前宿主 ClassLoader
  → 共享 bridge / FeatureManager
  → 每项 onInit / enabled / install 独立异常边界
  → 描述符缓存校验 → 已知合同快速路径或特征搜索
  → 完整结构 + 唯一候选 + 必要关系通过后安装
  → 无匹配/歧义终止该项；瞬时失败有限重试；其余能力继续
```

入口 `HostLoadPolicy.hasVersionIdentity` 只确认版本元数据存在且代码为正数；新增版本不必等待模块允许表更新。`WeChatHostProfile.forVersion` 仍精确匹配已知版本名/Code，用作可校验的快速路径；未知或错配 pair 不会被分派到相邻版本。64位、包名、精确主进程/AppBrand、首包、ApplicationInfo 和实际 Application 类型保护保持。

这提供“继续进入并尝试可识别能力”的行为，不能保证微信改变所有内部结构后仍有可用功能。公共 DexKit/native 基础设施本身不可用时仍无法扫描；设置页 Activity 或原生菜单 API 变化也可能使入口不可见。缺失单项不会阻止扫描屏障结束，DexReady 不代表各功能安装成功。

## 定位与主线程

- 设置入口沿用明文 `MainSettingsUI` 和原生菜单合同；其主目标不依赖版本号。
- 聊天 adapter/holder、引用、SNS router、QBar、表情上限通过 [动态功能合同](OWN_101_DYNAMIC_FEATURES.md) 定位；以唯一、完整签名和字段/父方法调用校验，拒绝同串内联干扰。SNS 缺失仅影响路由，数据库保护独立安装。
- SQLite wrapper 先校验已知 profile，变化/未知时使用 `MicroMsg.SqliteDB` + `sql is null ` 双锚点及 insert/update 结构，唯一才采用；不会拿全包首个同字符串类。
- 本地消息使用 `MsgInfo processAddMsg insert db error` 找 `(message):long` 插入，`getBySvrId` 找相同 storage 的 `(String,long):message`，沿原生两/三 String caller 找 registry → 实例 storage getter → 插入链。消息 setter 由真实字段写入边生成，七个角色各须唯一。公开实例 setter 保持 dirty 标记，保存原 flag |8；不直接写 SQL、不用显示时间 override。缓存恢复检查完整方法、类型和字段关系。
- Finder 保留当前版本已证合同快速路径；动态仅接受完整34槽形状、角色继承与原生 caller/mask/dispatch 关系；其它形状拒绝，不猜默认参数。

新增查询只在共享串行安装 lane 执行，helper 拒绝主线程搜索。主线程请求未准备的本地消息能力会安排异步定位并返回不可用，不在发送/撤回回调中等待扫描。触摸、聊天行绑定与实际 Hook 回调只使用已定位成员。未匹配、异常、权限失败时不对外确认插入或安装成功。

## 缓存与失败

[缓存专项](OWN_101_CACHE_ISOLATION.md) 定义 `own-dex-v2` 包名、name/code、clientVersion、Tinker、实际已加载 patch、APK时间戳以及全部 schema。ClassLoader 实例只作进程内解析边界和诊断；持久 identity 不包含每次启动随机实例 hash，避免重启失去缓存。当前 finder/feature context 的 Method 不跨 loader 共享；新的 context/finder 通过该 loader 重新恢复描述符。热更新与实际 Android 切换仍需设备验证。

主 DexFinder 的快照从“全局已完成即跳过”改为按局部 ready predicate 检查：合法已恢复目标复用，缺项只补相关 resolver。外层逐 resolver catch，内层失败也上报本项，取消继续传播；查询异常移除 attempted，允许有限重试。完成查询却未匹配才终止本代 key。相关 API 的 operational 状态与安装非空 Hook 句柄仍是最终条件。

沿用原 FastKV 配置 ABI，没有新建第二套共享持久化。跨进程复用表示同宿主/补丁/schema 的描述符由读进程 loader 校验恢复，不承诺已经启动的 FastKV 读进程实时获知主进程新写入。cache key/meta 不足时拒用持久缓存，不能伪称命中。

## 证据与验证边界

本机有78/80/81真实 APK。本轮用同组规则核对锚点、父链、字段及 native caller；已知方法重命名与 versionName 不参与动态筛选。`verify_own_local_graphs.py` 得到三版各一个本地消息图和 SQLite owner，字段 setter 各唯一；功能专项另外验证了78 SNS 多个内联干扰仍收敛。

JVM/合成 DEX 提供器直接编译实际生产合同与定位 helper，覆盖未知 name/Code、坏缓存、歧义、主线程拒绝、瞬时加载失败和正 ID 语义。这些 fixture 不在 ART 或 native DexKit 上执行目标微信。实际构建、测试结果及最终 APK 哈希见 [1.0.1 验证记录](OWN_101_VALIDATION.md)。没有其它版本 APK、热更新或真机证据时，不把可加载策略写成对应功能已兼容。
