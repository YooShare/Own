package dev.own.compat;

import dev.own.utils.KavaReflector;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** A resolved local-message capability, independent of a WeChat version or obfuscated name. */
public final class LocalMessageBinding {
    public static final String SCHEMA = "local-message-graph-v1";
    public static final String[] FIELDS = {"field_isSend", "field_talker", "field_status",
            "field_content", "field_createTime", "field_type", "field_flag"};
    public static final Class<?>[] TYPES = {int.class, String.class, int.class,
            String.class, long.class, int.class, int.class};
    public final Method insert;
    public final Method lookup;
    public final Method registry;
    public final Method storageGetter;
    public final Class<?> serviceType;
    public final Class<?> messageType;
    public final Constructor<?> constructor;
    private final Method[] setters;

    public LocalMessageBinding(Method insert, Method lookup, Method registry, Method storageGetter,
                               Class<?> serviceType, Method[] setters) {
        if (insert == null || lookup == null || registry == null || storageGetter == null
                || serviceType == null || setters == null || setters.length != FIELDS.length) {
            throw new IllegalArgumentException("Incomplete message graph");
        }
        this.insert = insert;
        this.lookup = lookup;
        this.registry = registry;
        this.storageGetter = storageGetter;
        this.serviceType = serviceType;
        this.setters = setters.clone();
        if (insert.getParameterTypes().length != 1) throw new IllegalArgumentException("Message arity");
        messageType = insert.getParameterTypes()[0];
        constructor = KavaReflector.findConstructor(messageType);
        if (!valid()) throw new IllegalArgumentException("Message graph shape mismatch");
    }

    public Method[] setterMethods() { return setters.clone(); }

    public boolean valid() {
        if (!instance(insert) || insert.getReturnType() != long.class || constructor == null
                || Modifier.isAbstract(messageType.getModifiers()) || !instance(lookup)
                || lookup.getDeclaringClass() != insert.getDeclaringClass()
                || lookup.getReturnType() != messageType
                || !java.util.Arrays.equals(lookup.getParameterTypes(), new Class<?>[]{String.class,long.class})
                || !Modifier.isStatic(registry.getModifiers()) || Modifier.isAbstract(registry.getModifiers())
                || !java.util.Arrays.equals(registry.getParameterTypes(), new Class<?>[]{Class.class})
                || registry.getReturnType() == void.class || !serviceType.isInterface()
                || !registry.getReturnType().isAssignableFrom(serviceType)
                || !serviceType.isAssignableFrom(storageGetter.getDeclaringClass())
                || !instance(storageGetter) || storageGetter.getParameterTypes().length != 0
                || storageGetter.getReturnType() != insert.getDeclaringClass()) return false;
        for (int i = 0; i < FIELDS.length; i++) {
            Field field = KavaReflector.findFieldRecursive(messageType, FIELDS[i]);
            Method setter = setters[i];
            if (field == null || field.getType() != TYPES[i] || setter == null || !instance(setter)
                    || !setter.getDeclaringClass().isAssignableFrom(messageType)
                    || setter.getReturnType() != void.class
                    || !java.util.Arrays.equals(setter.getParameterTypes(), new Class<?>[]{TYPES[i]})) return false;
        }
        return rawField("field_msgId",long.class) && rawField("field_msgSvrId",long.class);
    }

    private boolean rawField(String name, Class<?> type) {
        Field field = KavaReflector.findFieldRecursive(messageType,name);
        return field != null && !Modifier.isStatic(field.getModifiers()) && field.getType() == type;
    }
    private static boolean instance(Method method) {
        return method != null && !Modifier.isStatic(method.getModifiers()) && !Modifier.isAbstract(method.getModifiers());
    }
    private Object storage() throws Exception {
        Object service = KavaReflector.invokeOrThrow(registry,null,serviceType);
        if (service == null || !storageGetter.getDeclaringClass().isInstance(service)) return null;
        return KavaReflector.invokeOrThrow(storageGetter,service);
    }
    public long insert(String talker,String content,long time) throws Exception {
        if (talker == null || talker.isEmpty() || content == null || content.isEmpty() || time <= 0L || !valid()) return 0L;
        Object message = KavaReflector.newInstance(constructor);
        if (message == null) return 0L;
        Object flag = KavaReflector.readField(message,"field_flag");
        if (!(flag instanceof Number)) return 0L;
        Object[] values = {0,talker,6,content,time,10000,((Number)flag).intValue() | 8};
        for (int i=0;i<setters.length;i++) KavaReflector.invokeOrThrow(setters[i],message,values[i]);
        Object store = storage();
        if (store == null) return 0L;
        Object result = KavaReflector.invokeOrThrow(insert,store,message);
        return result instanceof Number && ((Number)result).longValue()>0L ? ((Number)result).longValue() : 0L;
    }
    public long storedTime(String talker,long serverId) throws Exception {
        if (talker == null || talker.isEmpty() || serverId<=0L || !valid()) return 0L;
        Object store=storage();
        if (store == null) return 0L;
        Object row=KavaReflector.invokeOrThrow(lookup,store,talker,serverId);
        if (row == null) return 0L;
        Object local=KavaReflector.readField(row,"field_msgId");
        Object remote=KavaReflector.readField(row,"field_msgSvrId");
        if (!talker.equals(KavaReflector.readField(row,"field_talker")) || !(local instanceof Number)
                || ((Number)local).longValue()<=0L || !(remote instanceof Number)
                || ((Number)remote).longValue()!=serverId) return 0L;
        // Never dispatch through i9.getCreateTime(): share messages override its semantics.
        Object time=KavaReflector.readField(row,"field_createTime");
        return time instanceof Number ? Math.max(0L,((Number)time).longValue()) : 0L;
    }
}
