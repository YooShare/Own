"""Synthetic DEX result provider for exercising the actual Kotlin locators, never a host APK."""
from pathlib import Path
import os
import subprocess

def check_locators(root, jdk, temp, output):
    paths=[]
    def put(name, text):
        path=temp/name;path.parent.mkdir(parents=True,exist_ok=True);path.write_text(text,encoding='utf-8');paths.append(path)
    put('locator/Looper.kt','''package android.os
object Looper { var main = false; private val token=Any(); @JvmStatic fun myLooper():Any?=if(main)token else null; @JvmStatic fun getMainLooper():Any=token }
''')
    put('locator/Matcher.kt','''package org.luckypray.dexkit.query.matchers
class MethodMatcher {
 var strings=listOf<String>(); var exact=false; var numbers=listOf<Number>();var params:List<String>?=null
 fun usingStrings(vararg s:String)=apply{strings=s.toList();exact=false}
 fun usingStrings(s:Collection<String>)=apply{strings=s.toList();exact=false}
 fun usingEqStrings(vararg s:String)=apply{strings=s.toList();exact=true}
 fun usingNumbers(vararg n:Number)=apply{numbers=n.toList()}
 fun paramTypes(vararg p:String)=apply{params=p.toList()}
}
''')
    put('locator/FindMethod.kt','''package org.luckypray.dexkit.query
import org.luckypray.dexkit.query.matchers.MethodMatcher
class FindMethod { lateinit var value:MethodMatcher; fun matcher(m:MethodMatcher)=apply{value=m} }
''')
    put('locator/MethodData.kt','''package org.luckypray.dexkit.result
import java.lang.reflect.*
class MethodData(val member:Member,val usingStrings:List<String> = emptyList(), val invokes:List<MethodData> = emptyList(),val numbers:List<Number> = emptyList()) {
 var unresolved=false
 val isMethod get()=member is Method;val isConstructor get()=member is Constructor<*>
 val descriptor get()=member.toString();val declaredClassName get()=member.declaringClass.name
 val name get()=if(member is Constructor<*>)"<init>" else member.name
 val paramTypeNames get()=when(member){is Method->member.parameterTypes;is Constructor<*>->member.parameterTypes;else->emptyArray()}.map{it.name}
 val returnTypeName get()=if(member is Method)member.returnType.name else "void"
 fun getMethodInstance(loader:ClassLoader):Method {if(unresolved)throw ClassNotFoundException("synthetic dependency");return member as Method}
 fun getConstructorInstance(loader:ClassLoader):Constructor<*> {if(unresolved)throw ClassNotFoundException("synthetic dependency");return member as Constructor<*>}
}
''')
    put('locator/Bridge.kt','''package org.luckypray.dexkit
import org.luckypray.dexkit.result.MethodData
import org.luckypray.dexkit.query.FindMethod
import java.lang.reflect.*
class DexKitBridge(val methods:MutableList<MethodData>) {
 var queries=0; var fail=false
 fun findMethod(q:FindMethod):List<MethodData>{queries++;check(!fail){"transient bridge failure"};val m=q.value
 return methods.filter{d->m.strings.all{needle->d.usingStrings.any{if(m.exact)it==needle else it.contains(needle)}} && m.numbers.all{n->d.numbers.any{it.toInt()==n.toInt()}} && (m.params==null||m.params==d.paramTypeNames)}}
 fun getMethodData(m:Method)=methods.firstOrNull{it.member==m}
 fun getMethodData(c:Constructor<*>)=methods.firstOrNull{it.member==c}
}
''')
    put('locator/Context.kt','''package dev.own.hooks.core
import dev.own.compat.WeChatHostProfile
import org.luckypray.dexkit.DexKitBridge
class Finder {var hostProfile:WeChatHostProfile?=null}
class FeatureContext(val identity:String,val bridge:DexKitBridge) {val finder=Finder();fun dexFinder()=finder;fun hostContext()=identity;fun hostClassLoader()=javaClass.classLoader;fun dexKitBridge()=bridge}
object DexInstallScheduler {val noMatches=mutableSetOf<String>();fun markNoMatch(key:String){noMatches.add(key)}}
''')
    put('locator/Cache.kt','''package dev.own.dexkit
import java.lang.reflect.*
object DexMethodCache {
 class Prefs {var runtime="";val members=mutableMapOf<String,Member>()}
 private val values=mutableMapOf<String,Prefs>()
 fun prefs(context:String,name:String)=values.getOrPut(context+":"+name){Prefs()}
 fun runtimeKey(context:String,loader:ClassLoader)=context
 private fun prepare(p:Prefs,r:String){if(p.runtime!=r){p.runtime=r;p.members.clear()}}
 fun load(p:Prefs,r:String,l:ClassLoader,n:String):Method?{prepare(p,r);return p.members[n] as? Method}
 fun loadConstructor(p:Prefs,r:String,l:ClassLoader,n:String):Constructor<*>?{prepare(p,r);return p.members[n] as? Constructor<*>}
 fun save(p:Prefs,r:String,n:String,m:Method){prepare(p,r);p.members[n]=m}
 fun saveConstructor(p:Prefs,r:String,n:String,m:Constructor<*>){prepare(p,r);p.members[n]=m}
 fun clear(p:Prefs,r:String,n:String){prepare(p,r);p.members.remove(n)}
}
''')
    put('locator/Log.kt','''package dev.own.utils
object HLog {fun e(message:String,error:Throwable?=null) {}}
''')
    put('fixture/Lookup.java','package fixture; public class Lookup {public static Message lookup(String s,long id){return null;} public static Token nativeGet(long id,String s,int scene){return null;} public static int secondLimit(){return 0;}}')
    put('com/tencent/mm/plugin/sns/ui/monitor/SnsMethodCalculate.java','package com.tencent.mm.plugin.sns.ui.monitor; public class SnsMethodCalculate {public static void markStartTimeMs(String s,String owner){}}')
    put('dev/own/utils/KavaReflector.java','''package dev.own.utils;import java.lang.reflect.*;import java.util.*;public class KavaReflector {
 public static Class<?> loadClass(String n,ClassLoader l){try{return Class.forName(n,false,l);}catch(Exception e){return null;}}
 public static List<Method> declaredMethods(Class<?> c){return Arrays.asList(c.getDeclaredMethods());}
 public static List<Constructor<?>> declaredConstructors(Class<?> c){return Arrays.asList(c.getDeclaredConstructors());}
 public static Field findFieldRecursive(Class<?> c,String n){for(;c!=null;c=c.getSuperclass())try{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(Exception e){}return null;}
 public static Method findDeclaredMethod(Class<?> c,String n,Class<?>...p){try{return c.getDeclaredMethod(n,p);}catch(Exception e){return null;}}
 public static Method findMethodRecursive(Class<?> c,String n,Class<?>...p){for(;c!=null;c=c.getSuperclass()){var m=findDeclaredMethod(c,n,p);if(m!=null)return m;}return null;}
}''')
    # Add the stable bridge to the independently declared renamed adapter.
    put('fixture/Adapter.java','''package fixture;public class Adapter extends com.tencent.mm.view.recyclerview.WxRecyclerAdapter {
 public void full(Holder h,int p){} public Message renamed(int p){return null;} public Object getItem(int p){return renamed(p);}
 public static void noise(Holder h,int p){} public int wrong(int p){return 0;}}
''')
    put('locator/Suite.kt','''package dev.own.dexkit
import dev.own.hooks.core.*
import org.luckypray.dexkit.*
import org.luckypray.dexkit.result.*
import fixture.*
private var assertions=0
private fun expect(value:Boolean,label:String){assertions++;check(value){label}}
fun main(){
 val int=Int::class.javaPrimitiveType!!;val long=Long::class.javaPrimitiveType!!
 val methods=mutableListOf<MethodData>();fun add(d:MethodData):MethodData{methods.add(d);return d}
 val full=Adapter::class.java.getDeclaredMethod("full",Holder::class.java,int)
 val parent=add(MethodData(full.declaringClass.superclass.getDeclaredMethod("full",Holder::class.java,int)))
 add(MethodData(full,listOf("MicroMsg.ChattingDataAdapterV3","_onBindViewHolder[","msgInfo"),listOf(parent)))
 val item=add(MethodData(Adapter::class.java.getDeclaredMethod("renamed",int)))
 add(MethodData(Adapter::class.java.getDeclaredMethod("getItem",int),invokes=listOf(item)))
 val payload=add(MethodData(full.declaringClass.superclass.getDeclaredMethod("payload",Holder::class.java,int,java.util.List::class.java),listOf("holder","payloads")))
 val lookup=add(MethodData(Lookup::class.java.getDeclaredMethod("lookup",String::class.java,long)))
 val quote=com.tencent.mm.pluginsdk.ui.chat.ChatFooter::class.java.getDeclaredMethod("renamed",String::class.java,long,P::class.java)
 add(MethodData(quote,listOf("invalid quote msg id:%s"),listOf(lookup)))
 val trace=add(MethodData(com.tencent.mm.plugin.sns.ui.monitor.SnsMethodCalculate::class.java.getDeclaredMethod("markStartTimeMs",String::class.java,String::class.java)))
 val sns=Router::class.java.getDeclaredMethod("futureGate")
 val snsStrings=listOf("enableFlutterSNSPage","com.tencent.mm.plugin.sns.router.SnsRouter")
 add(MethodData(sns,snsStrings,listOf(trace)))
 val ownGate=MethodData(Router::class.java.getDeclaredMethod("duplicate"))
 add(MethodData(Router::class.java.getDeclaredMethod("duplicate"),snsStrings,listOf(trace,ownGate)))
 val qbar=Qbar::class.java.declaredMethods.single{it.name=="future"}
 val qStrings=listOf("MicroMsg.QBarStringHandler","key_offline_scan_show_tips")
 add(MethodData(qbar,qStrings));add(MethodData(Qbar::class.java.declaredMethods.single{it.name=="wrong"},qStrings))
 val emoji=Emoji::class.java.getDeclaredMethod("futureLimit")
 add(MethodData(emoji,listOf("CustomEmojiMaxSize")));add(MethodData(Emoji::class.java.getDeclaredMethod("wrong"),listOf("CustomEmojiMaxSize")))
 val ctor=Future::class.java.constructors.single{it.parameterCount==34}
 val cb=Future::class.java.getDeclaredMethod("callback",int,int,String::class.java,com.tencent.mm.protobuf.f::class.java,Scene::class.java)
 val cbBase=add(MethodData(Base::class.java.getDeclaredMethod("callback",*cb.parameterTypes)))
 add(MethodData(cb,invokes=listOf(cbBase)))
 val run=Future::class.java.getDeclaredMethod("dispatch")
 val runBase=add(MethodData(Base::class.java.getDeclaredMethod("dispatch")))
 val runData=add(MethodData(run,invokes=listOf(runBase)))
 val ctorData=add(MethodData(ctor,listOf("/cgi-bin/micromsg-bin/findergetcommentdetail")))
 add(MethodData(Lookup::class.java.getDeclaredMethod("nativeGet",long,String::class.java,int),listOf("tryGetFinderObject"),listOf(ctorData,runData),listOf(-8256)))
 val bridge=DexKitBridge(methods);val context=FeatureContext("unknown-name-code",bridge)
 expect(context.dexFinder().hostProfile==null,"unknown profile fixture")
 expect(HostFeatureLocator.adapterBind(context)==full,"unknown binder by anchors/parent call")
 expect(HostFeatureLocator.payloadBind(context,full)==payload.member,"matched holder payload")
 expect(HostFeatureLocator.adapterItem(context,full)==item.member,"actual bridge target")
 expect(HostFeatureLocator.quote(context)==quote,"unknown quote extra/message call")
 expect(HostFeatureLocator.snsRouter(context)==sns,"SNS inline noise excluded")
 expect(HostFeatureLocator.qbar(context)==qbar,"Qbar static noise excluded")
 expect(HostFeatureLocator.emoji(context)==emoji,"emoji instance noise excluded")
 val finder=HostFinderDetailLocator.locate(context)
 expect(finder?.constructor==ctor&&finder.callback==cb&&finder.dispatch==run,"unknown34 full dynamic tuple")
 val before=bridge.queries
 expect(HostFeatureLocator.emoji(context)==emoji,"restore validated emoji")
 expect(HostFinderDetailLocator.locate(context)?.constructor==ctor,"restore validated Finder tuple")
 expect(bridge.queries==before,"valid cache performs no search")
 for(profile in listOf(dev.own.compat.WeChatHostProfile.WX_8078,dev.own.compat.WeChatHostProfile.WX_8080,dev.own.compat.WeChatHostProfile.WX_8081)) {
  val existing=FeatureContext("known-"+profile.versionName,bridge);existing.finder.hostProfile=profile
  expect(HostFinderDetailLocator.locate(existing)?.constructor==ctor,"known profile failed fast path falls back: $profile")
 }
 val afterKnown=bridge.queries
 val prefs=DexMethodCache.prefs(context.hostContext(),"Own_dynamic_feature_methods")
 DexMethodCache.save(prefs,"unknown-name-code|own_dynamic_features_v1","emoji",Emoji::class.java.getDeclaredMethod("wrong"))
 expect(HostFeatureLocator.emoji(context)==emoji&&bridge.queries==afterKnown+1,"invalid cached structure rejected and rescanned")
 val finderPrefs=DexMethodCache.prefs(context.hostContext(),"Own_dynamic_finder_contract")
 DexMethodCache.save(finderPrefs,"unknown-name-code|finder-structural34-v1","callback",sns)
 val beforeFinder=bridge.queries
 expect(HostFinderDetailLocator.locate(context)?.constructor==ctor&&bridge.queries>beforeFinder,"invalid cached Finder tuple rejected and rescanned")
 val ambiguous=DexKitBridge((methods+MethodData(Lookup::class.java.getDeclaredMethod("secondLimit"),listOf("CustomEmojiMaxSize"))).toMutableList())
 expect(HostFeatureLocator.emoji(FeatureContext("ambiguous",ambiguous))==null,"two full candidates rejected")
 expect("emoji_collection_limit" in DexInstallScheduler.noMatches,"ambiguous item marks no-match")
 DexInstallScheduler.noMatches.clear()
 val isolated=FeatureContext("isolated",DexKitBridge(methods.filterNot{it.member==emoji}.toMutableList()))
 expect(HostFeatureLocator.emoji(isolated)==null,"zero matching emoji rejected")
 expect(HostFeatureLocator.qbar(isolated)==qbar,"missing emoji does not block Qbar")
 expect(DexInstallScheduler.noMatches==setOf("emoji_collection_limit"),"only failing item terminated")
 val missingMask=DexKitBridge(methods.filterNot{it.member.name=="nativeGet"}.toMutableList())
 expect(HostFinderDetailLocator.locate(FeatureContext("no-mask",missingMask))==null,"unknown34 without native mask/caller rejected")
 expect("shared:finder_feed_detail" in DexInstallScheduler.noMatches,"only Finder task stopped")
 DexInstallScheduler.noMatches.clear()
 val transient=DexKitBridge(methods);transient.fail=true
 expect(HostFeatureLocator.emoji(FeatureContext("transient",transient))==null,"transient bridge failure isolated")
 expect(DexInstallScheduler.noMatches.isEmpty(),"transient failure not permanent no-match")
 val unresolvedMethod=MethodData(emoji,listOf("CustomEmojiMaxSize")).apply{unresolved=true}
 expect(HostFeatureLocator.emoji(FeatureContext("loader-method",DexKitBridge(mutableListOf(unresolvedMethod))))==null,"unresolved method is transient")
 expect(DexInstallScheduler.noMatches.isEmpty(),"method loader failure not marked no-match")
 val unresolvedCtor=MethodData(ctor,listOf("/cgi-bin/micromsg-bin/findergetcommentdetail")).apply{unresolved=true}
 val loaderFinder=DexKitBridge(methods.map{if(it.member==ctor)unresolvedCtor else it}.toMutableList())
 expect(HostFinderDetailLocator.locate(FeatureContext("loader-constructor",loaderFinder))==null,"unresolved constructor is transient")
 expect(DexInstallScheduler.noMatches.isEmpty(),"constructor loader failure not marked no-match")
 android.os.Looper.main=true
 expect(HostFeatureLocator.emoji(context)==null,"main thread refuses query and cache discovery")
 expect(HostFinderDetailLocator.locate(context)==null,"main thread refuses Finder discovery")
 android.os.Looper.main=false
 println("Actual Kotlin feature locators PASS assertions=$assertions")
}
''')
    java_files=[p for p in paths if p.suffix=='.java']
    subprocess.run([str(jdk/'javac.exe'),'-encoding','UTF-8','-cp',str(output),'-d',str(output),*map(str,java_files)],check=True,timeout=60)
    cache=root/'.dev-tools/gradle-user-home/caches/modules-2/files-2.1'
    def existing(group,module,version=None):
        base=cache/group/module
        return sorted((base/version).glob('*/*.jar') if version else base.glob('*/*/*.jar'))[-1]
    std=existing('org.jetbrains.kotlin','kotlin-stdlib','2.4.20')
    compiler=[existing('org.jetbrains.kotlin','kotlin-compiler-embeddable','2.4.20'),std,
              existing('org.jetbrains.kotlin','kotlin-script-runtime'),existing('org.jetbrains.kotlin','kotlin-reflect'),
              existing('org.jetbrains.kotlin','kotlin-daemon-embeddable'),existing('org.jetbrains.kotlinx','kotlinx-coroutines-core-jvm'),existing('org.jetbrains','annotations')]
    kotlin_files=[p for p in paths if p.suffix=='.kt']
    kotlin_files += [root/'app/src/main/java/dev/own/dexkit'/name for name in ['HostFeatureLocator.kt','HostFinderDetailLocator.kt']]
    subprocess.run([str(jdk/'java.exe'),'-cp',os.pathsep.join(map(str,compiler)),'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler','-no-stdlib','-no-reflect','-jvm-target','17','-classpath',os.pathsep.join(map(str,[output,std])),'-d',str(output),*map(str,kotlin_files)],check=True,timeout=90)
    subprocess.run([str(jdk/'java.exe'),'-cp',os.pathsep.join(map(str,[output,std])),'dev.own.dexkit.SuiteKt'],check=True,timeout=30)
