package dev.own.dexkit;

import android.content.SharedPreferences;
import android.os.Looper;
import dev.own.compat.LocalMessageBinding;
import dev.own.utils.HLog;
import dev.own.utils.KavaReflector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.FieldData;
import org.luckypray.dexkit.result.MethodData;

/** Bounded, worker-only discovery using native MsgInfoStorage anchors and call/field edges. */
public final class DynamicLocalMessageLocator {
    private final DexKitBridge bridge;
    private final ClassLoader loader;
    private final SharedPreferences prefs;
    private final String key;
    private boolean attempted;
    private LocalMessageBinding result;

    public DynamicLocalMessageLocator(DexKitBridge bridge, ClassLoader loader,
                                      SharedPreferences prefs, String runtimeKey) {
        this.bridge=bridge; this.loader=loader; this.prefs=prefs;
        this.key=runtimeKey + "|" + LocalMessageBinding.SCHEMA;
    }

    public synchronized LocalMessageBinding resolve() {
        if (result != null) return result;
        if (attempted) return null;
        result=restore();
        if (result != null) return result;
        // Main-thread callbacks may read the cache, but never start a native query.
        if (Looper.myLooper() == Looper.getMainLooper() || bridge == null) return null;
        attempted=true;
        try {
            List<LocalMessageBinding> matches=new ArrayList<>();
            List<MethodData> inserts=bridge.findMethod(new FindMethod().matcher(new MethodMatcher()
                    .usingEqStrings("MsgInfo processAddMsg insert db error").paramCount(1).returnType("long")));
            if (inserts.size()>16) return null;
            boolean incomplete=false;
            for (MethodData insertData:inserts) {
                try {
                Method insert=insertData.getMethodInstance(loader);
                if (Modifier.isStatic(insert.getModifiers()) || Modifier.isAbstract(insert.getModifiers())) continue;
                Class<?> message=insert.getParameterTypes()[0];
                Method[] setters=writers(message);
                if (setters == null) continue;
                Method lookup=lookup(insert.getDeclaringClass(),message);
                if (lookup == null || insertData.getCallers().size()>1024) continue;
                // A native two/three-string system-message caller establishes registry -> getter -> insert.
                Set<Method> getters=new LinkedHashSet<>();
                Set<Method> registries=new LinkedHashSet<>();
                for (MethodData caller:insertData.getCallers()) {
                    List<String> params=caller.getParamTypeNames();
                    if (!"void".equals(caller.getReturnTypeName()) || params.size()<2 || params.size()>3) continue;
                    boolean stringArgs=true;
                    for(String type:params) if(!"java.lang.String".equals(type)) stringArgs=false;
                    if(!stringArgs || caller.getInvokes().size()>128) continue;
                    getters.clear();registries.clear();
                    for(MethodData invoked:caller.getInvokes()) {
                        if (!invoked.isMethod()) continue;
                        Method method=invoked.getMethodInstance(loader);
                        if (!Modifier.isStatic(method.getModifiers()) && !Modifier.isAbstract(method.getModifiers())
                                && method.getParameterTypes().length==0 && method.getReturnType()==insert.getDeclaringClass()) getters.add(method);
                        if (Modifier.isStatic(method.getModifiers()) && method.getParameterTypes().length==1
                                && method.getParameterTypes()[0]==Class.class && method.getReturnType().isInterface()) registries.add(method);
                    }
                    for(Method getter:getters) for(Method registry:registries) {
                        List<Class<?>> interfaces=new ArrayList<>();
                        for(Class<?> type:getter.getDeclaringClass().getInterfaces()) {
                            if(registry.getReturnType().isAssignableFrom(type)) interfaces.add(type);
                        }
                        if(interfaces.size()!=1) continue;
                        try {
                            LocalMessageBinding binding=new LocalMessageBinding(insert,lookup,registry,getter,interfaces.get(0),setters);
                            boolean duplicate=false;
                            for(LocalMessageBinding prior:matches) if(prior.insert.equals(binding.insert)
                                    && prior.registry.equals(binding.registry) && prior.storageGetter.equals(binding.storageGetter)
                                    && prior.serviceType==binding.serviceType) duplicate=true;
                            if(!duplicate) matches.add(binding);
                        } catch(IllegalArgumentException invalid) { /* This caller is not the full capability. */ }
                    }
                }
                } catch (java.util.concurrent.CancellationException cancelled) {
                    throw cancelled;
                } catch (Throwable candidateFailure) {
                    incomplete=true;
                    HLog.e("[Own:LocalMessage] 一个候选解析失败，继续核对兄弟候选", candidateFailure);
                }
            }
            // Unresolved candidates may hide another valid graph. Retain the original
            // failure and retry through the bounded scheduler; never claim uniqueness
            // or a permanent miss from an incomplete search.
            if (incomplete) { attempted=false; return null; }
            if(matches.size()==1) { result=matches.get(0); save(result); }
            else HLog.e("[Own:LocalMessage] 动态调用链未唯一匹配，跳过此能力: candidates="+matches.size());
        } catch (java.util.concurrent.CancellationException cancelled) {
            attempted=false;
            throw cancelled;
        } catch(Throwable failure) {
            attempted=false; // A bridge/loader failure is transient, not a proved zero-match.
            HLog.e("[Own:LocalMessage] 动态定位失败，仅跳过本地提示",failure);
        }
        return result;
    }

    public synchronized boolean isNoMatch() { return attempted && result == null; }

    private Method lookup(Class<?> storage,Class<?> message) throws Exception {
        List<Method> candidates=new ArrayList<>();
        for(MethodData data:bridge.findMethod(new FindMethod().matcher(new MethodMatcher()
                .declaredClass(storage.getName()).usingEqStrings("getBySvrId").paramCount(2).returnType(message.getName())))) {
            Method method=data.getMethodInstance(loader);
            if(!Modifier.isStatic(method.getModifiers()) && java.util.Arrays.equals(method.getParameterTypes(),
                    new Class<?>[]{String.class,long.class}) && !candidates.contains(method)) candidates.add(method);
        }
        return candidates.size()==1 ? candidates.get(0) : null;
    }
    private Method[] writers(Class<?> message) throws Exception {
        Method[] result=new Method[LocalMessageBinding.FIELDS.length];
        for(int i=0;i<result.length;i++) {
            Field field=KavaReflector.findFieldRecursive(message,LocalMessageBinding.FIELDS[i]);
            if(field==null || field.getType()!=LocalMessageBinding.TYPES[i]) return null;
            FieldData data=bridge.getFieldData(field);
            if(data==null) return null;
            List<Method> candidates=new ArrayList<>();
            for(MethodData writer:data.getWriters()) {
                if (!writer.isMethod()) continue;
                Method method=writer.getMethodInstance(loader);
                if(!Modifier.isStatic(method.getModifiers()) && !Modifier.isAbstract(method.getModifiers())
                        && method.getDeclaringClass().isAssignableFrom(message) && method.getReturnType()==void.class
                        && java.util.Arrays.equals(method.getParameterTypes(),new Class<?>[]{field.getType()})
                        && !candidates.contains(method)) candidates.add(method);
            }
            if(candidates.size()!=1) return null;
            result[i]=candidates.get(0);
        }
        return result;
    }
    private LocalMessageBinding restore() {
        if(prefs==null) return null;
        try {
            List<Method> methods=DexMethodCache.INSTANCE.loadList(prefs,key,loader,"graph");
            if(methods.size()!=4+LocalMessageBinding.FIELDS.length) return null;
            String name=prefs.getString("service","");
            Class<?> service=KavaReflector.loadClass(name,loader);
            return new LocalMessageBinding(methods.get(0),methods.get(1),methods.get(2),methods.get(3),service,
                    methods.subList(4,methods.size()).toArray(new Method[0]));
        } catch(Throwable invalid) { return null; }
    }
    private void save(LocalMessageBinding binding) {
        if(prefs==null) return;
        List<Method> methods=new ArrayList<>();
        methods.add(binding.insert);methods.add(binding.lookup);methods.add(binding.registry);methods.add(binding.storageGetter);
        java.util.Collections.addAll(methods,binding.setterMethods());
        DexMethodCache.INSTANCE.saveList(prefs,key,"graph",methods);
        // DexMethodCache may clear an old runtime namespace. Publish the type after
        // that reset; restore validates the complete type/method graph before use.
        prefs.edit().putString("service",binding.serviceType.getName()).commit();
    }
}
