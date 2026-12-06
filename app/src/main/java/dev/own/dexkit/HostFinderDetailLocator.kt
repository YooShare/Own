package dev.own.dexkit

import android.os.Looper
import dev.own.compat.FinderDetailContract
import dev.own.hooks.core.FeatureContext
import dev.own.hooks.core.DexInstallScheduler
import dev.own.utils.HLog
import dev.own.utils.KavaReflector
import org.luckypray.dexkit.query.matchers.MethodMatcher
import org.luckypray.dexkit.result.MethodData
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/** Discovery is intentionally limited to the independently proven 34-slot CGI shape. */
internal object HostFinderDetailLocator {
    data class Located(val constructor: Constructor<*>, val callback: Method,
                       val dispatch: Method?, val contract: FinderDetailContract)
    private const val URI = "/cgi-bin/micromsg-bin/findergetcommentdetail"
    private const val SCHEMA = "finder-structural34-v1"

    fun locate(context: FeatureContext): Located? {
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        val loader = context.hostClassLoader()
        val prefs = DexMethodCache.prefs(context.hostContext(), "Own_dynamic_finder_contract")
        val key = DexMethodCache.runtimeKey(context.hostContext(), loader)
            .takeIf { it.isNotBlank() }?.let { "$it|$SCHEMA" } ?: return null
        val old = FinderDetailContract.forHost(context.dexFinder().hostProfile)
        val constructor = DexMethodCache.loadConstructor(prefs, key, loader, "constructor")
        val callback = DexMethodCache.load(prefs, key, loader, "callback")
        val dispatch = DexMethodCache.load(prefs, key, loader, "dispatch")
        if (constructor != null && callback != null) {
            if (old != null && old.matchesConstructor(constructor) && old.matchesCallback(callback) &&
                (!old.usesCgi || old.matchesDispatch(dispatch))) return Located(constructor, callback, dispatch, old)
            if (dispatch != null) FinderDetailContract.discovered(constructor, callback, dispatch)?.let {
                return Located(constructor, callback, dispatch, it)
            }
        }
        return try {
            val fast = old?.let { exact ->
                val owner = KavaReflector.loadClass(exact.requestClassName, loader) ?: return@let null
                val ctor = KavaReflector.declaredConstructors(owner).singleOrNull(exact::matchesConstructor) ?: return@let null
                val cb = KavaReflector.declaredMethods(owner).singleOrNull(exact::matchesCallback) ?: return@let null
                val run = if (exact.usesCgi) KavaReflector.declaredMethods(owner).singleOrNull(exact::matchesDispatch)
                    ?: return@let null else null
                Located(ctor, cb, run, exact)
            }
            val located = fast ?: discover(context) ?: return null
            DexMethodCache.saveConstructor(prefs, key, "constructor", located.constructor)
            DexMethodCache.save(prefs, key, "callback", located.callback)
            if (located.dispatch != null) DexMethodCache.save(prefs, key, "dispatch", located.dispatch)
            else DexMethodCache.clear(prefs, key, "dispatch")
            located
        } catch (error: Throwable) {
            HLog.e("[Own:FinderDetail] 动态详情合同定位失败", error)
            null
        }
    }

    private fun discover(context: FeatureContext): Located? {
        val bridge = context.dexKitBridge()
        val callers = HostFeatureLocator.query(context, MethodMatcher()
            .usingStrings("tryGetFinderObject").usingNumbers(-8256)
            .paramTypes("long", "java.lang.String", "int"))
        val candidates = HostFeatureLocator.query(context, MethodMatcher().usingEqStrings(URI))
            .filter { it.isConstructor }.mapNotNull { data ->
                val ctor = data.getConstructorInstance(context.hostClassLoader())
                    .takeIf(FinderDetailContract::sameCgi34Shape) ?: return@mapNotNull null
                val owner = ctor.declaringClass
                val callbacks = KavaReflector.declaredMethods(owner).filter { FinderDetailContract.cgiCallbackShape(it, owner) }
                    .filter { callsParent(context, it) }
                val callback = callbacks.singleOrNull() ?: return@mapNotNull null
                val dispatches = KavaReflector.declaredMethods(owner).filter { FinderDetailContract.cgiDispatchShape(it, owner) }
                    .filter { callsParent(context, it) }.filter { run ->
                        // Same native caller constructs this request and dispatches it; the mask must be present there.
                        val runDescriptor = bridge.getMethodData(run)?.descriptor ?: return@filter false
                        callers.any { caller ->
                            val invoked = caller.invokes.map { it.descriptor }.toSet()
                            data.descriptor in invoked && runDescriptor in invoked
                        }
                    }
                val dispatch = dispatches.singleOrNull() ?: return@mapNotNull null
                val contract = FinderDetailContract.discovered(ctor, callback, dispatch) ?: return@mapNotNull null
                Located(ctor, callback, dispatch, contract)
            }.distinctBy { it.constructor.toGenericString() }
        if (candidates.size != 1) {
            DexInstallScheduler.markNoMatch("shared:finder_feed_detail")
            HLog.e("[Own:FinderDetail] 无唯一34参数合同，跳过详情请求: candidates=${candidates.size}")
        }
        return candidates.singleOrNull()
    }

    private fun callsParent(context: FeatureContext, method: Method): Boolean {
        val data = context.dexKitBridge().getMethodData(method) ?: return false
        return data.invokes.any { call ->
            call.name == method.name && call.paramTypeNames == data.paramTypeNames &&
                call.returnTypeName == data.returnTypeName && call.declaredClassName != data.declaredClassName &&
                KavaReflector.loadClass(call.declaredClassName, context.hostClassLoader())
                    ?.isAssignableFrom(method.declaringClass) == true
        }
    }
}
