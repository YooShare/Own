"""Boundary-only JVM sources. All cache, lifecycle and scheduling decisions use production files."""

def sources():
    result = {
        'android/content/Context.java': '''package android.content;
public class Context {
 public String getPackageName(){return "com.tencent.mm";}
 public android.content.pm.PackageManager getPackageManager(){return new android.content.pm.PackageManager();}
 public android.content.pm.ApplicationInfo getApplicationInfo(){return new android.content.pm.ApplicationInfo();}
 public java.io.File getFilesDir(){return new java.io.File(System.getProperty("java.io.tmpdir"), "own-cache-fixture/files");}
}''',
        'android/content/pm/PackageInfo.java': '''package android.content.pm; public class PackageInfo {
 public String versionName="8.0.81"; public int versionCode=3220; public long getLongVersionCode(){return versionCode;}}''',
        'android/content/pm/PackageManager.java': '''package android.content.pm; public class PackageManager {
 public PackageInfo getPackageInfo(String name,int flags){return new PackageInfo();}}''',
        'android/content/pm/ApplicationInfo.java': '''package android.content.pm; public class ApplicationInfo {
 public String sourceDir=System.getProperty("fixture.apk", "");}''',
        'android/os/Build.java': 'package android.os; public class Build {public static class VERSION {public static int SDK_INT=35;}}',
        'android/text/TextUtils.java': '''package android.text; public class TextUtils {
 public static boolean isEmpty(CharSequence v){return v==null||v.length()==0;}
 public static boolean equals(CharSequence a,CharSequence b){return java.util.Objects.equals(a,b);}}''',
        'fixture/NativeOwner.java': '''package fixture; public class NativeOwner {
 public NativeOwner(){} public int value(String name){return name.length();} public void other(){} }''',
        'com/tencent/mm/boot/BuildConfig.java': '''package com.tencent.mm.boot; public class BuildConfig {
 public static int CLIENT_VERSION_ARM64=0x28005139;}''',
        'fixture/Trace.java': '''package fixture;
public class Trace {
 public interface Log {void log(String message);}
 public static final java.util.List<String> calls=new java.util.concurrent.CopyOnWriteArrayList<>();
 public static final java.util.Set<String> failures=java.util.concurrent.ConcurrentHashMap.newKeySet();
 public static void hit(String name){calls.add(name);if(failures.contains(name))throw new IllegalStateException(name);}
}''',
        'dev/own/dexkit/DexFinder.java': '''package dev.own.dexkit;
public class DexFinder {
 public Class<?> sqliteDbWrapperClass=Object.class; public boolean resolved;
 public void resolveAll(){fixture.Trace.hit("resolveAll");resolved=true;}
 public boolean isResolvedAll(){return resolved;}
 public void resolveDatabaseWrapperApi(){fixture.Trace.hit("databaseWrapper");}
 public void resolveDatabaseApi(){fixture.Trace.hit("databaseLocator");}
 public void resolveConversationMuteApi(){fixture.Trace.hit("muteLocator");}
 public boolean isPrivateConversationMuteApiReady(){return false;}
}''',
        'dev/own/hooks/api/core/WeChatApis.java': '''package dev.own.hooks.api.core;
public class WeChatApis {public static boolean inited; private static dev.own.hooks.api.runtime.WeChatTaskApi task;
 public static void init(Object... values){inited=true;for(Object v:values)if(v instanceof dev.own.hooks.api.runtime.WeChatTaskApi)task=(dev.own.hooks.api.runtime.WeChatTaskApi)v;}
 public static dev.own.hooks.api.runtime.WeChatTaskApi tasks(){return task;} public static void clear(){inited=false;}}
'''
    }
    # Qualified name, number of non-logger constructor arguments, synthetic install methods.
    specs = [
        ('net.WeChatNetworkDispatcher',0,{}), ('runtime.WeChatConfigApi',1,{}),
        ('net.WeChatNetworkApi',1,{'installNetworkHook':'network'}), ('runtime.WeChatDatabaseApi',1,{}),
        ('runtime.WeChatAccountApi',3,{}), ('contact.WeChatContactApi',3,{}),
        ('ui.WeChatNotifyApi',1,{}), ('ui.WeChatUiApi',2,{}),
        ('message.WeChatMessageStoreApi',3,{}), ('message.WeChatMessageApi',6,{}),
        ('message.WeChatLocalMessageApi',1,{'ensureReady':'localMessage'}),
        ('conversation.WeChatConversationApi',4,{}), ('contact.WeChatUserApi',2,{}),
        ('contact.WeChatChatroomApi',4,{}), ('runtime.WeChatStorageApi',1,{}),
        ('message.WeChatMessageParseApi',-1,{}), ('message.WeChatMessageEventApi',4,{'installAddMsgHook':'messageEvent'}),
        ('runtime.WeChatPermissionApi',-1,{}), ('runtime.WeChatDatabaseListenerApi',2,{'install':'databaseChanges'}),
        ('ui.WeChatCurrentActivityApi',0,{'install':'currentActivity'}), ('media.WeChatMediaApi',5,{}),
        ('ui.WeChatActivityStartApi',0,{'install':'activityStart'}),
        ('message.WeChatMessageChangeApi',3,{'install':'messageChanges'}),
        ('conversation.WeChatConversationChangeApi',2,{'install':'conversationChanges'}),
        ('contact.WeChatContactChangeApi',2,{'install':'contactChanges'}),
        ('contact.WeChatChatroomChangeApi',2,{'install':'chatroomChanges'}),
        ('ui.WeChatLifecycleApi',0,{'install':'lifecycle'}), ('runtime.WeChatDiagnosticsApi',1,{}),
        ('runtime.WeChatTaskApi',1,{'shutdown':'shutdown'}),
        ('message.WeChatMessageObserveApi',4,{'install':'messageObserve'}),
        ('ui.WeChatChatPageApi',5,{'install':'chatPage'}),
        ('payment.WeChatTransferApi',2,{}), ('contact.WeChatVerifyUserApi',2,{}),
        ('sns.WeChatSnsApi',8,{'warmupInteraction':'snsInteraction','warmupCachedPosts':'snsCachedPosts','installPostObserver':'snsPostObserver'})
    ]
    for suffix, count, methods in specs:
        group, name = suffix.split('.')
        package = 'dev.own.hooks.api.' + group
        args = ','.join(['Object p'+str(i) for i in range(max(count,0))] + (['fixture.Trace.Log log'] if count>=0 else []))
        body = f'package {package}; public class {name} {{public {name}({args}){{}}'
        for method, trace in methods.items():
            params = 'Object finder' if method == 'installNetworkHook' else ''
            body += f' public void {method}({params}){{fixture.Trace.hit("{trace}");}}'
        if name == 'WeChatDatabaseListenerApi': body += ' public boolean isOperational(){return true;}'
        if name == 'WeChatMessageChangeApi': body += ' public boolean isInstalled(){return true;}'
        body += '}'
        result[package.replace('.','/')+'/'+name+'.java'] = body
    return result


def kotlin_sources():
    return {
        'android/os/Handler.kt': '''package android.os
class Looper { companion object { @JvmStatic fun getMainLooper() = Looper() } }
class Handler(looper: Looper) {
 fun postDelayed(task: Runnable, delay: Long): Boolean { pending.add(task); return true }
 fun removeCallbacks(task: Runnable) { pending.remove(task) }
 companion object { val pending = java.util.concurrent.ConcurrentLinkedQueue<Runnable>() }
}''',
        'dev/own/utils/Helpers.kt': '''package dev.own.utils
object HLog { val errors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
 @JvmStatic fun e(message: String) {}
 @JvmStatic fun e(message: String, error: Throwable) { errors.add(error) }
}
object KavaReflector { @JvmStatic fun loadClass(name: String, loader: ClassLoader?): Class<*>? =
 try { Class.forName(name, false, loader) } catch (_: Throwable) { null } }
''',
        'dev/own/preferences/OwnStorage.kt': '''package dev.own.preferences
object OwnStorage { @JvmStatic fun preferences(context: android.content.Context, name: String): android.content.SharedPreferences = cacheisolation.MemoryPrefs() }
class ConfigStore { fun getGlobalBoolean(key: String, default: Boolean) = default }
''',
        'dev/own/event/Events.kt': '''package dev.own.event
object Events { class FeatureInstalled(val name: String); class DexReady }
class EventBus { val events = java.util.concurrent.CopyOnWriteArrayList<Any>(); fun post(event: Any) { events.add(event) } }
''',
        'dev/own/hooks/items/conversationgroup/ConversationGroupHomeProjection.kt': '''package dev.own.hooks.items.conversationgroup
object ConversationGroupHomeProjection { fun resetAfterUnhookAll() {} }
''',
        'dev/own/compat/xposed/Xposed.kt': '''package dev.own.compat.xposed
open class XC_MethodHook { class Unhook { fun unhook() {} } }
object XposedBridge { fun hookMethod(member: java.lang.reflect.Member, callback: XC_MethodHook) = XC_MethodHook.Unhook() }
''',
        'dev/own/hooks/core/FeatureContext.kt': '''package dev.own.hooks.core
class FeatureContext {
 val finder = dev.own.dexkit.DexFinder(); val bus = dev.own.event.EventBus()
 fun dexFinder() = finder; fun eventBus() = bus; fun hostContext() = android.content.Context()
 fun hostClassLoader() = javaClass.classLoader; fun dexKitBridge(): Any = Any()
 fun configStore() = dev.own.preferences.ConfigStore()
}
'''
    }
