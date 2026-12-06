#!/usr/bin/env python3
"""Compile real structural contracts against independent renamed/noise JVM fixtures. No Gradle."""
import argparse
from pathlib import Path
import os
import shutil
import subprocess
import tempfile
ROOT = Path(__file__).resolve().parents[1]
PROD = ROOT / 'app/src/main/java/dev/own'
def run(args):
    subprocess.run([str(x) for x in args], check=True, timeout=90)
def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--compile', action='store_true', help='Also typecheck changed Kotlin against existing build classes and local SDK/dependencies')
    parser.add_argument('--locator', action='store_true', help='Exercise actual Kotlin locators with a synthetic DEX result provider')
    args=parser.parse_args()
    jdk=ROOT/'.dev-tools/jdk-21.0.10/bin'
    with tempfile.TemporaryDirectory(prefix='own-dynamic-feature-') as temp:
        temp=Path(temp); files=[]
        def put(name, body):
            path=temp/name; path.parent.mkdir(parents=True,exist_ok=True)
            path.write_text(body,encoding='utf-8'); files.append(path)
        stubs=['android.app.Activity','android.os.Bundle','android.view.View','com.tencent.mm.protobuf.g',
               'com.tencent.mm.plugin.finder.storage.R','kotlin.jvm.internal.Marker','com.tencent.qbar.ScanIdentifyReportInfo']
        for name in stubs:
            pkg,cls=name.rsplit('.',1); put(name.replace('.','/')+'.java',f'package {pkg}; public final class {cls} {{}}')
        put('com/tencent/mm/protobuf/f.java','package com.tencent.mm.protobuf; public class f {}')
        put('com/tencent/mm/plugin/scanner/view/s.java','package com.tencent.mm.plugin.scanner.view; public interface s {}')
        put('dev/own/utils/KavaReflector.java','''package dev.own.utils; import java.lang.reflect.*; public class KavaReflector {
            public static java.util.List<Method> declaredMethods(Class<?> c){return java.util.Arrays.asList(c.getDeclaredMethods());}
            public static Field findFieldRecursive(Class<?> c,String n){for(;c!=null;c=c.getSuperclass())try{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}return null;}
            public static Method findDeclaredMethod(Class<?> c,String n,Class<?>...p){try{return c.getDeclaredMethod(n,p);}catch(NoSuchMethodException e){return null;}}
            public static Method findMethodRecursive(Class<?> c,String n,Class<?>...p){for(;c!=null;c=c.getSuperclass()){var m=findDeclaredMethod(c,n,p);if(m!=null)return m;}return null;}
        }''')
        put('fixture/P.java','package fixture; public class P extends com.tencent.mm.protobuf.f {public String getMd5(){return "";} public int getEndIndex(){return 0;}}')
        put('fixture/Scene.java','package fixture; public class Scene {public int getType(){return 1;}}')
        put('fixture/Token.java','package fixture; public class Token {}')
        put('fixture/Holder.java','package fixture; public class Holder {public final android.view.View itemView=null;}')
        put('com/tencent/mm/view/recyclerview/WxRecyclerAdapter.java','''package com.tencent.mm.view.recyclerview; public class WxRecyclerAdapter {
            public void payload(fixture.Holder h,int p,java.util.List<?> list){} public void full(fixture.Holder h,int p){} }''')
        put('fixture/Message.java','''package fixture; public class Message {private long field_msgId;private int field_type;
            private String field_content;private String field_talker;}''')
        put('fixture/ChildMessage.java','package fixture; public class ChildMessage extends Message {}')
        put('fixture/Adapter.java','''package fixture; public class Adapter extends com.tencent.mm.view.recyclerview.WxRecyclerAdapter {
            public void full(Holder h,int p){} public Message renamed(int p){return null;}
            public static void noise(Holder h,int p){} public int wrong(int p){return 0;} }''')
        put('com/tencent/mm/pluginsdk/ui/chat/ChatFooter.java','''package com.tencent.mm.pluginsdk.ui.chat; public class ChatFooter {
            public void renamed(String s,long id,fixture.P p){} public static void wrong(String s,long id,fixture.P p){} }''')
        put('fixture/Router.java','''package fixture; public class Router {public boolean futureGate(){return true;} public boolean duplicate(){return false;}
            public static boolean noise(){return true;} public int wrong(){return 0;}}''')
        put('fixture/Emoji.java','package fixture; public class Emoji {public static int futureLimit(){return 0;} public int wrong(){return 0;}}')
        qargs='android.app.Activity a,String b,int c,int d,int e,String f,int g,int h,Callback i,com.tencent.mm.plugin.scanner.view.s j,android.os.Bundle k,boolean l,int m,boolean n,com.tencent.qbar.ScanIdentifyReportInfo o,P p'
        put('fixture/Callback.java','package fixture; public interface Callback {void result(int i,android.os.Bundle b);}')
        put('fixture/Qbar.java','package fixture; public class Qbar {public void future('+qargs+'){} public static void wrong('+qargs+'){} }')
        put('fixture/Base.java','''package fixture; public class Base {public void callback(int a,int b,String c,com.tencent.mm.protobuf.f d,Scene e){} public Token dispatch(){return null;}}''')
        types=['long','String','int','int','String','boolean','com.tencent.mm.protobuf.g','com.tencent.mm.plugin.finder.storage.R','long','String','boolean','boolean','String','P','int','P','boolean','P','com.tencent.mm.protobuf.g','String','P','String','int','int','String','Integer','com.tencent.mm.protobuf.g','P','boolean','String','P','P','int','kotlin.jvm.internal.Marker']
        params=','.join(t+' p'+str(i) for i,t in enumerate(types))
        put('fixture/Future.java','package fixture; public class Future extends Base {public Future('+params+'){} public Future(long id,String s,int a,int b){} public void callback(int a,int b,String c,com.tencent.mm.protobuf.f d,Scene e){} public Token dispatch(){return null;}}')
        badtypes=types.copy();badtypes[22]='long'
        put('fixture/Changed.java','package fixture; public class Changed extends Base {public Changed('+','.join(t+' p'+str(i) for i,t in enumerate(badtypes))+'){} }')
        put('Suite.java','''import dev.own.compat.*; import fixture.*; import java.util.*; public class Suite {
            static int count; static void check(boolean value,String m){count++;if(!value)throw new AssertionError(m);}
            public static void main(String[] a)throws Exception {
                check(WeChatHostProfile.forVersion("99.99.99",99999)==null,"fixture unknown name/code");
                check(DynamicFeatureContracts.messageClass(ChildMessage.class),"private inherited fields");
                check(!DynamicFeatureContracts.messageClass(String.class),"non message rejected");
                var full=Adapter.class.getDeclaredMethod("full",Holder.class,int.class);
                check(DynamicFeatureContracts.adapterBind(full),"renamed binder");
                check(!DynamicFeatureContracts.adapterBind(Adapter.class.getDeclaredMethod("noise",Holder.class,int.class)),"static binder noise");
                var payload=com.tencent.mm.view.recyclerview.WxRecyclerAdapter.class.getDeclaredMethod("payload",Holder.class,int.class,List.class);
                check(DynamicFeatureContracts.payloadBind(payload,full),"matching holder and ancestor payload");
                check(DynamicFeatureContracts.adapterItem(Adapter.class.getDeclaredMethod("renamed",int.class),Adapter.class),"renamed item private message shape");
                check(!DynamicFeatureContracts.adapterItem(Adapter.class.getDeclaredMethod("wrong",int.class),Adapter.class),"wrong item return");
                for(var m:com.tencent.mm.pluginsdk.ui.chat.ChatFooter.class.getDeclaredMethods())check(DynamicFeatureContracts.quote(m)==m.getName().equals("renamed"),"quote static noise");
                for(var m:Qbar.class.getDeclaredMethods())check(DynamicFeatureContracts.qbar(m)==m.getName().equals("future"),"qbar complete shape");
                check(DynamicFeatureContracts.sns(Router.class.getDeclaredMethod("futureGate")),"unknown SNS member");
                check(!DynamicFeatureContracts.sns(Router.class.getDeclaredMethod("noise")),"static SNS rejected");
                check(!DynamicFeatureContracts.sns(Router.class.getDeclaredMethod("wrong")),"wrong SNS return");
                check(DynamicFeatureContracts.emoji(Emoji.class.getDeclaredMethod("futureLimit")),"unknown emoji member");
                check(!DynamicFeatureContracts.emoji(Emoji.class.getDeclaredMethod("wrong")),"instance emoji rejected");
                check(DynamicFeatureContracts.unique(List.of(full,full))==full,"descriptor duplicates deduped");
                check(DynamicFeatureContracts.unique(List.of(full,payload))==null,"ambiguity rejected");
                check(DynamicFeatureContracts.unique(List.of())==null,"empty rejected");
                var ctor=Arrays.stream(Future.class.getConstructors()).filter(x->x.getParameterCount()==34).findFirst().orElseThrow();
                var cb=Future.class.getDeclaredMethod("callback",int.class,int.class,String.class,com.tencent.mm.protobuf.f.class,Scene.class);
                var dispatch=Future.class.getDeclaredMethod("dispatch");
                check(FinderDetailContract.sameCgi34Shape(ctor),"renamed34 shape");
                check(!FinderDetailContract.sameCgi34Shape(Future.class.getConstructor(long.class,String.class,int.class,int.class)),"unknown4 CGI rejected");
                check(!FinderDetailContract.sameCgi34Shape(Changed.class.getConstructors()[0]),"changed34 slot rejected");
                var c=FinderDetailContract.discovered(ctor,cb,dispatch);check(c!=null,"renamed complete contract");
                check(c.matchesConstructor(ctor)&&c.matchesCallback(cb)&&c.matchesDispatch(dispatch),"exact discovered member tuple");
                var values=c.arguments(77L,"nonce",21,999);check(values.length==34,"34 args");
                check(values[0].equals(77L)&&values[1].equals("nonce")&&values[2].equals(21)&&values[3].equals(2),"native request leading args");
                check(values[32].equals(-8256)&&values[33]==null,"proven mask only");
                check(FinderDetailContract.forHost(WeChatHostProfile.WX_8078)!=null,"legacy78 retained");
                check(FinderDetailContract.forHost(WeChatHostProfile.WX_8080)!=null,"legacy80 retained");
                check(FinderDetailContract.forHost(WeChatHostProfile.WX_8081)!=null,"legacy81 retained");
                System.out.println("Dynamic production contracts PASS assertions="+count);
            }}''')
        out=temp/'classes'
        production=[PROD/'compat'/n for n in ['DynamicFeatureContracts.java','FinderDetailContract.java','WeChatHostProfile.java']]
        run([jdk/'javac.exe','-encoding','UTF-8','-d',out,*production,*files])
        run([jdk/'java.exe','-cp',out,'Suite'])
        if args.compile:
            compile_sources(jdk,temp)
        if args.locator:
            from dynamic_feature_locator_fixtures import check_locators
            check_locators(ROOT,jdk,temp,out)

def compile_sources(jdk,temp):
    cache=ROOT/'.dev-tools/gradle-user-home/caches/modules-2/files-2.1'
    def jar(group,module,version):
        values=list((cache/group/module/version).glob('*/*.jar'))
        if len(values)!=1: raise RuntimeError('Required existing jar missing/ambiguous: '+module)
        return values[0]
    kotlin=jar('org.jetbrains.kotlin','kotlin-stdlib','2.4.20')
    compiler=jar('org.jetbrains.kotlin','kotlin-compiler-embeddable','2.4.20')
    compiler_deps=[compiler,kotlin]
    for mod in ['kotlin-script-runtime','kotlin-reflect','kotlin-daemon-embeddable']:
        versions=sorted((cache/'org.jetbrains.kotlin'/mod).glob('*/*/*.jar'))
        if versions:compiler_deps.append(versions[-1])
    for group,mod in [('org.jetbrains.kotlinx','kotlinx-coroutines-core-jvm'),('org.jetbrains','annotations')]:
        versions=sorted((cache/group/mod).glob('*/*/*.jar'))
        if versions:compiler_deps.append(versions[-1])
    androids=list((ROOT/'.dev-tools').glob('**/platforms/android-37*/android.jar'))
    if not androids: raise RuntimeError('Local SDK android-37 missing')
    baseline=[ROOT/'app/build/intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes',ROOT/'app/build/intermediates/javac/release/compileReleaseJavaWithJavac/classes']
    dexkit=list((ROOT/'.dev-tools/gradle-user-home/caches/9.7.1/transforms').glob('*/transformed/dexkit-*-api.jar'))
    cp=baseline+[androids[0],kotlin,*dexkit]
    out=temp/'typecheck';out.mkdir()
    run([jdk/'javac.exe','-encoding','UTF-8','-classpath',os.pathsep.join(map(str,cp)),'-d',out,PROD/'compat/DynamicFeatureContracts.java',PROD/'compat/FinderDetailContract.java'])
    cp.insert(0,out)
    sources=['dexkit/HostFeatureLocator.kt','dexkit/HostFinderDetailLocator.kt','feature/gesture/SwipeQuoteFeature.kt','feature/scan/FakeScanCameraFeature.kt','hooks/items/moments/SnsAntiRecallFeature.kt','hooks/items/shortvideo/FinderFeedDetailResolver.kt','hooks/items/emojilimit/EmojiCollectionLimitFeature.kt','hooks/core/DexInstallScheduler.kt']
    run([jdk/'java.exe','-cp',os.pathsep.join(map(str,compiler_deps)),'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler','-no-stdlib','-no-reflect','-jvm-target','17','-Xfriend-paths='+str(baseline[0]),'-classpath',os.pathsep.join(map(str,cp)),'-d',out,*[PROD/s for s in sources]])
    print('Changed feature Kotlin/Java isolated typecheck PASS (existing baseline dependencies; not a project build)')
if __name__=='__main__':main()
