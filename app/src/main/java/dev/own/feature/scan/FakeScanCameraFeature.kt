package dev.own.feature.scan


import dev.own.hooks.items.fakescancamera.FakeScanCameraSettings
import dev.own.compat.xposed.XC_MethodHook
import dev.own.dexkit.HostFeatureLocator
import dev.own.event.Events
import dev.own.hooks.core.BaseFeature
import dev.own.hooks.core.DexInstallScheduler
import dev.own.hooks.core.FeatureContext
import dev.own.hooks.core.HookRegistry
import dev.own.preferences.OwnStorage
import dev.own.utils.HLog
import java.lang.reflect.Method

class FakeScanCameraFeature : BaseFeature() {
    private var hooker: FakeScanCameraHooker? = null

    override fun featureId(): String = ID

    override fun name(): String = "模拟相机扫码"

    override fun onFeatureInit(context: FeatureContext) {
        registerSettingsProvider(FakeScanCameraSettingsProvider())
    }

    override fun onFeatureInstall(context: FeatureContext) {
        hooker = FakeScanCameraHooker(context)
        if (hooker?.install(allowDexSearch = false) != true) {
            scheduleInstall()
        }
        subscribe(Events.DexReady::class.java) {
            scheduleInstall()
        }
    }

    private fun scheduleInstall() {
        DexInstallScheduler.schedule(ID, name(), priority = -100) {
            hooker?.install(allowDexSearch = true) == true
        }
    }

    companion object {
        const val ID = "fake_scan_camera"
    }
}

private class FakeScanCameraHooker(
    private val context: FeatureContext
) {
    private val prefs = OwnStorage.preferences(context.hostContext(), FakeScanCameraSettings.PREFS_NAME)

    @Volatile
    private var qbarStringHandlerInstalled = false

    @Synchronized
    fun install(allowDexSearch: Boolean): Boolean {
        if (qbarStringHandlerInstalled) return true
        var installedAny = false
        locateQBarStringHandlerMethods(allowDexSearch).forEach { method ->
            try {
                checkNotNull(HookRegistry.get().hook(method, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!isEnabled()) return
                        dev.own.scan.ScanSourcePolicy.patch(param.args)
                    }
                })) { "QBar Hook没有返回句柄" }
                qbarStringHandlerInstalled = true
                installedAny = true
            } catch (e: Throwable) {
                HLog.e("$TAG 安装 QBarStringHandler Hook 失败: ${e.message}", e)
            }
        }
        return installedAny || qbarStringHandlerInstalled
    }

    private fun locateQBarStringHandlerMethods(allowDexSearch: Boolean): List<Method> {
        if (!allowDexSearch) return emptyList()
        return listOfNotNull(HostFeatureLocator.qbar(context))
    }

    private fun isEnabled(): Boolean {
        return prefs.getBoolean(FakeScanCameraSettings.KEY_ENABLE, FakeScanCameraSettings.DEFAULT_ENABLE)
    }

    companion object {
        private const val TAG = "[Own:ScanCamera]"
    }
}
