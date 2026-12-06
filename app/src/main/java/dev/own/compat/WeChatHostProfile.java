package dev.own.compat;

/** Exact, APK-verified host contracts. A name/code mismatch never falls back to another profile. */
public final class WeChatHostProfile {
    public static final String TARGET_PACKAGE = "com.tencent.mm";
    public static final WeChatHostProfile WX_8078 = new WeChatHostProfile("8.0.78", 3180L, 0);
    public static final WeChatHostProfile WX_8080 = new WeChatHostProfile("8.0.80", 3220L, 1);
    public static final WeChatHostProfile WX_8081 = new WeChatHostProfile("8.0.81", 3220L, 2);

    public final String versionName;
    public final long versionCode;
    public final String messageClassName;
    public final String storageClassName;
    public final String messageServiceClassName;
    public final String messageRegistryClassName;
    public final String messageRegistryGetterName;
    public final String messageServiceOwnerClassName;
    public final String messageClockClassName;
    public final String messageInsertMethodName;
    public final String messageStorageGetterName;
    public final String messageClockMethodName;
    public final String messageLookupMethodName;
    public final String messageFlagGetterName;
    public final String messageFlagSetterName;
    public final String messageSendSetterName;
    public final String messageTalkerSetterName;
    public final String messageStatusSetterName;
    public final String messageContentSetterName;
    public final String messageTimeSetterName;
    public final String localMessageLocatorVersion;
    public final String adapterBindMethodName;
    public final String adapterPayloadBindMethodName;
    public final String adapterHolderClassName;
    public final String adapterItemMethodName;
    public final String quoteMethodName;
    public final String quoteExtraClassName;
    public final String snsRouterClassName;
    public final String qbarHandlerClassName;
    public final String qbarCallbackClassName;
    public final String qbarResultClassName;

    private WeChatHostProfile(String versionName, long versionCode, int contractSet) {
        this.versionName = versionName;
        this.versionCode = versionCode;
        if (contractSet == 2) {
            // Static evidence from the supplied 8.0.81 APK. Do not reuse 8.0.80's
            // descriptors merely because both samples report versionCode 3220.
            messageClassName = "com.tencent.mm.storage.i9";
            storageClassName = "com.tencent.mm.storage.j9";
            messageServiceClassName = "gt3.c4";
            messageRegistryClassName = "jr0.i1";
            messageRegistryGetterName = "v";
            messageServiceOwnerClassName = "com.tencent.mm.plugin.messenger.foundation.h2";
            messageClockClassName = "";
            messageInsertMethodName = "Dc";
            messageStorageGetterName = "hk";
            messageClockMethodName = "";
            messageLookupMethodName = "S3";
            messageFlagGetterName = "w0";
            messageFlagSetterName = "d1";
            messageSendSetterName = "i1";
            messageTalkerSetterName = "r1";
            messageStatusSetterName = "q1";
            messageContentSetterName = "Y0";
            messageTimeSetterName = "a1";
            localMessageLocatorVersion = "wx8081-local-message-v1";

            // Independently verified owners, bridge calls and exact feature anchors
            // in the supplied 8.0.81 APK; see WECHAT_8081_CONTRACTS.md.
            adapterBindMethodName = "E0";
            adapterPayloadBindMethodName = "F0";
            adapterHolderClassName = "p16.s0";
            adapterItemMethodName = "Y0";
            quoteMethodName = "v2";
            quoteExtraClassName = "af5.i";
            snsRouterClassName = "hn4.b";
            qbarHandlerClassName = "xc4.v";
            qbarCallbackClassName = "ic4.d";
            qbarResultClassName = "ci5.cd0";
            return;
        }

        boolean newer = contractSet == 1;
        messageClassName = newer ? "com.tencent.mm.storage.f9" : "com.tencent.mm.storage.e9";
        storageClassName = newer ? "com.tencent.mm.storage.g9" : "com.tencent.mm.storage.f9";
        messageServiceClassName = newer ? "gp3.c4" : "tn3.c4";
        messageRegistryClassName = newer ? "zp0.j1" : "gp0.j1";
        messageRegistryGetterName = "v";
        messageServiceOwnerClassName = "com.tencent.mm.plugin.messenger.foundation.h2";
        messageClockClassName = newer ? "w41.ba" : "b41.aa";
        messageInsertMethodName = newer ? "Zb" : "yb";
        messageStorageGetterName = newer ? "Oj" : "lj";
        messageClockMethodName = newer ? "o" : "n";
        messageLookupMethodName = newer ? "U3" : "O3";
        messageFlagGetterName = newer ? "s0" : "r0";
        messageFlagSetterName = "f1";
        messageSendSetterName = newer ? "j1" : "k1";
        messageTalkerSetterName = newer ? "t1" : "u1";
        messageStatusSetterName = newer ? "s1" : "t1";
        messageContentSetterName = newer ? "a1" : "b1";
        messageTimeSetterName = newer ? "d1" : "e1";
        localMessageLocatorVersion = newer ? "wx8080-native-notice-2" : "wx8078-native-notice-2";
        adapterBindMethodName = newer ? "C0" : "E0";
        adapterPayloadBindMethodName = newer ? "D0" : "F0";
        adapterHolderClassName = newer ? "qw5.s0" : "vv5.s0";
        adapterItemMethodName = newer ? "W0" : "X0";
        quoteMethodName = newer ? "I1" : "V1";
        quoteExtraClassName = newer ? "ga5.i" : "p95.i";
        snsRouterClassName = newer ? "aj4.b" : "hi4.b";
        qbarHandlerClassName = newer ? "r84.v" : "v74.v";
        qbarCallbackClassName = newer ? "b84.d" : "f74.d";
        qbarResultClassName = newer ? "gd5.tc0" : "pc5.kc0";
    }

    /** Public getters independently traced to 8.0.81's private tm.d8 fields. */
    public String messageGetterName(String persistentField) {
        if (this != WX_8081 || persistentField == null) return null;
        switch (persistentField) {
            case "field_msgId": return "getMsgId";
            case "field_msgSvrId": return "G0";
            case "field_type": return "getType";
            case "field_status": return "M0";
            case "field_isSend": return "C0";
            case "field_createTime": return "getCreateTime";
            case "field_talker": return "N0";
            case "field_content": return "j";
            case "field_imgPath": return "B0";
            case "field_reserved": return "K0";
            case "field_transContent": return "T0";
            case "field_flag": return "w0";
            case "field_lvbuffer": return "D0";
            default: return null;
        }
    }

    public static WeChatHostProfile forVersion(String versionName, long versionCode) {
        if (WX_8078.versionCode == versionCode && WX_8078.versionName.equals(versionName)) return WX_8078;
        if (WX_8080.versionCode == versionCode && WX_8080.versionName.equals(versionName)) return WX_8080;
        if (WX_8081.versionCode == versionCode && WX_8081.versionName.equals(versionName)) return WX_8081;
        return null;
    }

    public static boolean supports(String versionName, long versionCode) {
        return forVersion(versionName, versionCode) != null;
    }
}
