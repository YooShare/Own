# Own 1.0.0：旧插件兼容边界

新安装身份、源码与自有 JNI 已迁至 `dev.own` / Own；保留旧名是读取历史插件的兼容要求，不再作为当前产品身份。

## 允许转换的入口

1. **Java 源码插件**：统一预处理器只转换已知模块 FQN、明确的历史类名 token 和保留的 `__hchat_*` / `__yoo_*` 变量；输出面向 `dev.own`。注释、字符串、字符和磁盘原文件保持原样。
2. **反射与 AST**：解释器实例启用兼容，在模块已知类解析、`Class.forName`、`ClassLoader.loadClass`、模块反射工具等限定入口映射。普通业务字符串不会整体替换。
3. **预编译 DEX/JAR**：只在私有加载副本中重定位外部已知 API 类型引用；原 DEX、普通 const-string、插件 SO 不修改。缓存 schema 为 `plugin-dex-owned-types-v2-own`，与目标 API 一起隔离旧副本。插件自己声明旧模块 namespace 的 class_def 时继续拒绝，防止改变 JNI carrier 或重复类身份。
4. **经典 Xposed API**：只映射模块实际提供的 `XC_MethodHook`、`XC_MethodReplacement`、`XposedBridge`、`XposedHelpers`、`callbacks.XCallback` 及其已实现嵌套类型，不伪造不存在的 API。
5. **运行时变量**：宿主的 `__own_*`、`__yoo_*`、`__hchat_*` 互相绑定并同步 unset；普通插件变量不参与。

## 数据目录与优先级

- 当前配置为宿主 `dataDir/Own`（dataDir 不可用时使用 filesDir）；FastKV basename 使用 `Own_` / `own_`。
- 启动读取历史配置时，目标已有值优先，包括 `false`、`0`、空串与空集合。按 Yoo8078 → Hchat8078 来源导入支持的类型，不复制原始 FastKV 文件。失败保留源、不标为完成；显式删除后重开继续作为重置，不重复导入。
- 当前插件目录为宿主媒体根 `Own/脚本插件`。初始化阶段按 Yoo → Hchat 来源复制缺失项，Own 文件优先，Yoo 同名文件其次；不会覆盖、删除或重写旧目录中的文件，不改变 pluginId。
- 迁移原语包含路径、符号链接、文件身份及并发保护；Windows 合成测试受本机 symlink 权限与文件身份行为影响时单列结果，不能据跳过用例声称通过。
- 不跨 Android applicationId 私有沙箱搬运数据。旧包独立私有目录不可读时，需要用户自己导出/导入。

## 不保证的场景

未知旧模块内部类、依赖具体混淆结果的二进制插件、插件自有类定义占用旧模块 namespace、第三方反射封装、自校验、任意 SO 内的 `FindClass`/JNI 导出字符串、服务器行为、微信热更新与具体设备操作均需要独立验证。保留 WA 风格接口和 Rust 引擎不等于每个第三方插件已验收。

本轮仅运行临时夹具与已声明的合成测试；不读取、不启用、不执行真实用户插件，不访问聊天数据库。实际执行结果见 [1.0.0 验证记录](OWN_100_VALIDATION.md)。
