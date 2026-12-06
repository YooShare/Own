package dev.own.runtime;

import dev.own.BuildConfig;
import dev.own.OwnHostScope;

import android.app.Application;
import android.content.Context;
import android.os.Process;
import dev.own.compat.xposed.HostPackage;
import dev.own.compat.xposed.XC_MethodHook;
import dev.own.compat.xposed.XposedBridge;
import dev.own.crash.CrashReportRuntime;
import dev.own.dexkit.DexBridgeHolder;
import dev.own.dexkit.DexFinder;
import dev.own.event.EventBus;
import dev.own.hooks.api.media.WeChatImageApi;
import dev.own.hooks.core.DexInstallScheduler;
import dev.own.hooks.core.FeatureContext;
import dev.own.hooks.core.FeatureManager;
import dev.own.hooks.core.FeatureRegistry;
import dev.own.hooks.core.HookRegistry;
import dev.own.loader.utils.NativeLibraryLoader;
import dev.own.preferences.ConfigStore;
import dev.own.ui.UIRegistry;
import dev.own.utils.HLog;
import dev.own.utils.KavaReflector;
import org.luckypray.dexkit.DexKitBridge;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Normal initialization coordinator, called only by ModernEntry after target validation.
 * Native/DexKit/config/feature initialization retain their original ordering.
 * FeatureRegistry owns main-process features. Declared AppBrand processes only load enabled
 * local plugins; they do not create shared DexKit, task senders or other feature hooks.
 */
public final class HostRuntime {
    private static final String TAG = "[Own:Runtime]";
    private static final Object DEXKIT_CREATE_LOCK = new Object();
    private static final Map<String, DexKitBridge> DEXKIT_BRIDGES = new ConcurrentHashMap<>();
    private final EventBus eventBus = EventBus.get();
    private final UIRegistry uiRegistry = UIRegistry.get();
    private final AtomicBoolean entryInstalled = new AtomicBoolean();
    private final AtomicBoolean initializationStarted = new AtomicBoolean();
    private FeatureManager featureManager;
    private FeatureContext featureContext;

    public void onPackageReady(HostPackage host) {
        if (!OwnModule.TARGET_PACKAGE.equals(host.packageName)
                || !OwnHostScope.isSupportedProcess(host.processName)
                || !OwnModule.isSupportedHostVersion(host.versionName, host.versionCode)
                || !Process.is64Bit() || !entryInstalled.compareAndSet(false, true)) return;

        final boolean appBrandProcess = OwnHostScope.isAppBrandProcess(host.processName);
        // Mars is only required by main-process media APIs, not by the AppBrand plugin bootstrap.
        if (!appBrandProcess) {
            isolate("Mars capture", () -> WeChatImageApi.installMarsCdnManagerHook(host.classLoader,
                    message -> HLog.e("[Own:WechatApi] " + message)));
        }
        String applicationName = host.appInfo.className;
        Class<?> applicationType = Application.class;
        if (applicationName != null && !applicationName.isEmpty()) {
            if (applicationName.startsWith(".")) applicationName = host.packageName + applicationName;
            else if (!applicationName.contains(".")) applicationName = host.packageName + "." + applicationName;
            applicationType = KavaReflector.loadClass(applicationName, host.classLoader);
            if (applicationType == null || !Application.class.isAssignableFrom(applicationType)) {
                throw new IllegalStateException("Invalid host Application: " + applicationName);
            }
        }
        Method onCreate = KavaReflector.findMethodRecursive(applicationType, "onCreate");
        if (onCreate == null) throw new NoSuchMethodError(applicationType.getName() + ".onCreate()");
        // Hook the actual override (or its inherited implementation), not an intermediate super call.
        HookRegistry.get().add(XposedBridge.hookMethod(onCreate, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam param) {
                        Application app = (Application) param.thisObject;
                        if (!appBrandProcess && OwnModule.TARGET_PACKAGE.equals(app.getPackageName())) {
                            isolate("Crash prepare", () -> CrashReportRuntime.prepare(app));
                        }
                    }
                    @Override protected void afterHookedMethod(MethodHookParam param) {
                        Application app = (Application) param.thisObject;
                        if (param.hasThrowable() || !OwnModule.TARGET_PACKAGE.equals(app.getPackageName())
                                || !initializationStarted.compareAndSet(false, true)) return;
                        if (appBrandProcess) {
                            try {
                                dev.own.hooks.items.script.ScriptPluginRuntime.installAppBrandProcess(
                                        app, resolveHostClassLoader(app, host), host.processName);
                            } catch (Throwable failure) {
                                HLog.e("[Own:Entry] 本地小程序插件初始化失败", failure);
                            }
                            return;
                        }
                        isolate("Crash install", () -> CrashReportRuntime.install(app, HostRuntime.this.getClass().getClassLoader()));
                        new Thread(() -> initModule(app, host), "Own-Init").start();
                    }
                }));
    }

    private void initModule(Context hostContext, HostPackage host) {
        try {
            NativeLibraryLoader nativeLibraryLoader = new NativeLibraryLoader();
            nativeLibraryLoader.loadDexKit(hostContext, getClass().getClassLoader());
            isolate("Silk native", () -> nativeLibraryLoader.loadSilkCodec(hostContext, getClass().getClassLoader()));
            Context moduleContext = createModuleContext(hostContext);
            ConfigStore configStore = new ConfigStore(hostContext);

            DexInstallScheduler.runDexKitTask(() -> {
                String apkPath = host.appInfo.sourceDir;
                ClassLoader hostClassLoader = resolveHostClassLoader(hostContext, host);
                DexKitBridge dexKit = createDexKitBridge(apkPath);
                DexFinder finder = new DexFinder(dexKit, hostClassLoader, hostContext);
                isolate("Mars API", () -> WeChatImageApi.installMarsCdnManagerHook(finder.marsCdnManagerClass,
                        message -> HLog.e("[Own:WechatApi] " + message)));
                DexBridgeHolder dexBridgeHolder = new DexBridgeHolder(
                        dexKit, finder, hostClassLoader, apkPath);
                featureContext = new FeatureContext(hostContext,
                        moduleContext != null ? moduleContext : hostContext,
                        hostClassLoader, host, dexKit, finder, eventBus, configStore,
                        dexBridgeHolder, uiRegistry);
                featureManager = FeatureRegistry.createDefaultManager();
                featureManager.installAll(featureContext);
            });
        } catch (Throwable failure) {
            HLog.e(TAG + " 初始化失败", failure);
        }
    }

    private static void isolate(String stage, Runnable action) {
        try { action.run(); }
        catch (Throwable failure) { HLog.e(TAG + " 可选能力失败，继续初始化: " + stage, failure); }
    }

    private Context createModuleContext(Context hostContext) {
        try {
            return dev.own.hooks.items.script.agent.ModuleResourceContext.createModuleContext(hostContext);
        } catch (Throwable failure) {
            HLog.e(TAG + " 创建模块 Context 失败", failure);
            return null;
        }
    }

    private ClassLoader resolveHostClassLoader(Context hostContext, HostPackage host) {
        ClassLoader contextClassLoader = null;
        ClassLoader threadClassLoader = null;
        try { contextClassLoader = hostContext.getClassLoader(); }
        catch (Throwable ignored) {}
        try { threadClassLoader = Thread.currentThread().getContextClassLoader(); }
        catch (Throwable ignored) {}
        if (isTinkerClassLoader(contextClassLoader)) return contextClassLoader;
        if (isTinkerClassLoader(threadClassLoader)) return threadClassLoader;
        if (contextClassLoader != null) return contextClassLoader;
        if (threadClassLoader != null) return threadClassLoader;
        return host.classLoader;
    }

    private DexKitBridge createDexKitBridge(String apkPath) {
        synchronized (DEXKIT_CREATE_LOCK) {
            String key = apkPath != null ? apkPath : "";
            DexKitBridge cached = DEXKIT_BRIDGES.get(key);
            if (cached != null) return cached;
            DexKitBridge bridge = DexKitBridge.createManaged(apkPath, 30_000L);
            DEXKIT_BRIDGES.put(key, bridge);
            return bridge;
        }
    }

    private boolean isTinkerClassLoader(ClassLoader classLoader) {
        if (classLoader == null) return false;
        String text = String.valueOf(classLoader);
        return text.contains("/tinker/") || text.contains("DelegateLastClassLoader");
    }
}
