# Keep the signed 1.1.0 public script ABI stable while independently optimizing internals.
# Derived from the immutable h.Hchat baseline for the current dev.own source namespace.
-applymapping compat/public-api-own-1.0.0.map

# DexKit
-keep class org.luckypray.dexkit.DexKitBridge { *; }

# Miuix Nav/Compose resolves this composition local from library bytecode.
-keep class androidx.lifecycle.viewmodel.compose.** { *; }

# Rust BeanShell 的 JNI、反射桥与插件可见接口
-keep class me.yun.bsh.rust.** { *; }
-keep class bshrs.** { *; }
-keep class dev.own.hooks.items.script.engine.RustScriptInterpreter { *; }
-keep class dev.own.hooks.items.script.engine.RustScriptInterpreter$* { *; }

# Android Xml API 返回系统 XmlPullParser 实现，接口 ABI 不能重命名或收窄
-keep class org.xmlpull.v1.** { *; }

-keep class dev.own.hooks.items.script.ScriptPluginRuntime { *; }
-keep class dev.own.hooks.items.script.ScriptPluginBridge { *; }
-keep class dev.own.hooks.items.script.ScriptFloatingGlassBarHandle { *; }
-keep class dev.own.hooks.items.script.ScriptDexKitBridge { *; }
-keep class dev.own.hooks.items.script.ScriptWaBridge { *; }
-keep class dev.own.hooks.items.script.ScriptAudioBridge { *; }
-keep class dev.own.hooks.items.script.ScriptMessageBean { *; }
-keep class dev.own.hooks.items.script.ScriptQuoteMsgBean { *; }
-keep class dev.own.hooks.items.script.ScriptPluginRuntime$SendResult { *; }
-keep class dev.own.hooks.items.protobuf.ProtobufPacketRuntime$Packet { *; }
-keep class dev.own.hooks.api.model.ContactLabelBean { *; }
-keep class dev.own.hooks.api.model.WeChatContact { *; }
-keep class dev.own.hooks.api.model.WeChatChatroom { *; }
-keep class dev.own.hooks.api.model.WeChatMessage { *; }
-keep class dev.own.hooks.api.model.WeChatQuoteMsg { *; }
-keep class dev.own.hooks.api.model.WeChatImageMsg { *; }
-keep class dev.own.hooks.api.model.WeChatVideoMsg { *; }
-keep class dev.own.hooks.api.model.WeChatFileMsg { *; }
-keep class dev.own.hooks.api.model.WeChatTransferMsg { *; }
-keep class dev.own.hooks.api.model.WeChatPatMsg { *; }
-keep class dev.own.hooks.api.model.WeChatSnsMedia { *; }
-keep class dev.own.hooks.api.model.WeChatSnsPost { *; }
-keep class dev.own.hooks.api.model.WeChatSnsLivePhoto { *; }
-keep class dev.own.hooks.api.model.WeChatSnsPrepareResult { *; }
-keep class dev.own.hooks.api.core.WeChatApis { *; }
-keep class dev.own.hooks.api.runtime.WeChatDatabaseApi { *; }
-keep class dev.own.dexkit.DexBridgeHolder { *; }
-keep class dev.own.dexkit.DexFinder { *; }
-keep class dev.own.utils.KavaReflector { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class com.alibaba.fastjson2.** { *; }
-keep class me.hd.wauxv.plugin.api.callback.** { *; }
-keep class me.hd.wauxv.data.bean.** { *; }
-keep class me.hd.wauxv.data.bean.info.** { *; }
-keep class me.yun.silk.** { *; }
-keep class me.yun.silk.utils.** { *; }

# Own runtime metadata resolves the entry by its exact binary name.
-keep class dev.own.runtime.OwnModule { *; }

# Module-owned script-visible compatibility APIs retain their binary names.
-keep class dev.own.ModernEntry { *; }
-keep class dev.own.ModuleEntry { *; }
-keep class dev.own.compat.xposed.** { *; }
-keep class dev.own.crash.NativeCrashBridge { *; }
-keep class dev.own.crash.CrashExitInfoApi30 { *; }

# Termux 终端：JNI 类的 native 方法按 Java_com_termux_terminal_JNI_* 符号绑定 libtermux.so，
# 类名/方法名一旦被 R8 改名，动态绑定就找不到符号。整包 keep 最稳。
# These excluded terminal classes are not roots. Preserve names only if another
# genuinely retained integration reaches them; public plugin/WA/JNI rules above stay intact.
-keep,allowshrinking class com.termux.terminal.** { *; }
-keep,allowshrinking class com.termux.view.** { *; }
-keepclasseswithmembernames class com.termux.terminal.JNI {
    native <methods>;
}
# 反射注入 native 库搜索路径用到的加载器
-keep class dev.own.loader.utils.NativeLibraryLoader { *; }
-keep,allowshrinking class dev.own.hooks.items.script.agent.ProotTerminalView { *; }
-keep,allowshrinking class dev.own.hooks.items.script.agent.ProotEnvironment { *; }

# 保留反射访问的微信内部类字段名
-keepclassmembers class * {
    java.lang.String e;
    java.lang.String f;
    java.lang.String h;
    java.lang.String i;
    java.lang.String m;
    java.lang.String d;
}
