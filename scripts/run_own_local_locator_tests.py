"""Execute the actual Java local-message locator with synthetic DEX graph/loader boundaries."""
from pathlib import Path
import subprocess,tempfile
from run_own_dynamic_core_tests import ROOT,JDK,REFLECT,SUITE
SOURCES={
'android/os/Looper.java':'''package android.os;public class Looper{public static boolean main;private static final Looper M=new Looper();public static Looper myLooper(){return main?M:null;}public static Looper getMainLooper(){return M;}}''',
'android/content/SharedPreferences.java':'''package android.content;public interface SharedPreferences{String getString(String k,String d);Editor edit();interface Editor{Editor putString(String k,String v);boolean commit();}}''',
'dev/own/utils/HLog.java':'''package dev.own.utils;public class HLog{public static Throwable last;public static void e(String s){}public static void e(String s,Throwable t){last=t;}}''',
'org/luckypray/dexkit/query/matchers/MethodMatcher.java':'''package org.luckypray.dexkit.query.matchers;public class MethodMatcher{public String anchor;public MethodMatcher usingEqStrings(String...s){anchor=s[0];return this;}public MethodMatcher paramCount(int n){return this;}public MethodMatcher returnType(String n){return this;}public MethodMatcher declaredClass(String n){return this;}}''',
'org/luckypray/dexkit/query/FindMethod.java':'''package org.luckypray.dexkit.query;import org.luckypray.dexkit.query.matchers.*;public class FindMethod{public MethodMatcher matcher;public FindMethod matcher(MethodMatcher m){matcher=m;return this;}}''',
'org/luckypray/dexkit/result/MethodData.java':'''package org.luckypray.dexkit.result;
import java.lang.reflect.*;import java.util.*;
public class MethodData {
 public Method method;public Throwable failure;public int resolves;public List<MethodData> callers=new ArrayList<>(),invokes=new ArrayList<>();
 public MethodData(Method m){method=m;}public Method getMethodInstance(ClassLoader l)throws ClassNotFoundException{resolves++;if(failure!=null)throw new ClassNotFoundException("fixture loader failure",failure);return method;}
 public boolean isMethod(){return true;}public String getReturnTypeName(){return method.getReturnType().getName();}
 public List<String> getParamTypeNames(){List<String> p=new ArrayList<>();for(Class<?> c:method.getParameterTypes())p.add(c.getName());return p;}
 public List<MethodData> getCallers(){return callers;}public List<MethodData> getInvokes(){return invokes;}
}''',
'org/luckypray/dexkit/result/FieldData.java':'''package org.luckypray.dexkit.result;import java.util.*;public class FieldData{public List<MethodData> writers=new ArrayList<>();public List<MethodData> getWriters(){return writers;}}''',
'org/luckypray/dexkit/DexKitBridge.java':'''package org.luckypray.dexkit;
import java.util.*;import java.lang.reflect.*;import org.luckypray.dexkit.result.*;import org.luckypray.dexkit.query.*;
public class DexKitBridge {public int queries;public List<MethodData> inserts=new ArrayList<>(),lookups=new ArrayList<>();public Map<String,FieldData> fields=new HashMap<>();
 public List<MethodData> findMethod(FindMethod f){queries++;return f.matcher.anchor.startsWith("MsgInfo")?inserts:lookups;}
 public FieldData getFieldData(Field f){return fields.get(f.getName());}
}''',
'dev/own/dexkit/DexMethodCache.java':'''package dev.own.dexkit;
import java.util.*;import java.lang.reflect.*;import android.content.SharedPreferences;
public class DexMethodCache{public static final DexMethodCache INSTANCE=new DexMethodCache();public static List<Method> saved;public static String identity;
 public List<Method> loadList(SharedPreferences p,String k,ClassLoader l,String n){return k.equals(identity)&&saved!=null?new ArrayList<>(saved):new ArrayList<>();}
 public void saveList(SharedPreferences p,String k,String n,List<Method> m){identity=k;saved=new ArrayList<>(m);}
}''',
 'test/LocalLocatorSuite.java':'''package test;
import java.lang.reflect.*;import java.util.*;import android.os.Looper;import android.content.SharedPreferences;
import dev.own.dexkit.*;import dev.own.compat.*;import org.luckypray.dexkit.*;import org.luckypray.dexkit.result.*;
public class LocalLocatorSuite {
 static int checks;static void check(boolean b,String n){checks++;if(!b)throw new AssertionError(n);}
 public static void nativeCaller(String a,String b){}
 public static class Prefs implements SharedPreferences,SharedPreferences.Editor{Map<String,String> values=new HashMap<>();public String getString(String k,String d){return values.getOrDefault(k,d);}public Editor edit(){return this;}public Editor putString(String k,String v){values.put(k,v);return this;}public boolean commit(){return true;}}
 static DexKitBridge bridge()throws Exception{
  DexKitBridge b=new DexKitBridge();Class<?> rec=DynamicCoreSuite.Record.class;
  MethodData insert=new MethodData(DynamicCoreSuite.Store.class.getMethod("insertRenamed",rec));
  MethodData caller=new MethodData(LocalLocatorSuite.class.getMethod("nativeCaller",String.class,String.class));
  caller.invokes.add(insert);caller.invokes.add(new MethodData(DynamicCoreSuite.Provider.class.getMethod("storageRenamed")));
  caller.invokes.add(new MethodData(DynamicCoreSuite.Registry.class.getMethod("serviceRenamed",Class.class)));
  insert.callers.add(caller);b.inserts.add(insert);
  b.lookups.add(new MethodData(DynamicCoreSuite.Store.class.getMethod("lookupRenamed",String.class,long.class)));
  String[] names={"a","b","c","d","e","f","g"};
  for(int i=0;i<7;i++){FieldData f=new FieldData();f.writers.add(new MethodData(rec.getMethod(names[i],LocalMessageBinding.TYPES[i])));b.fields.put(LocalMessageBinding.FIELDS[i],f);}
  return b;
 }
 static DynamicLocalMessageLocator locator(DexKitBridge b,Prefs p,String key){return new DynamicLocalMessageLocator(b,LocalLocatorSuite.class.getClassLoader(),p,key);}
 public static void main(String[]a)throws Exception{
  DexKitBridge b=bridge();Prefs p=new Prefs();DynamicLocalMessageLocator l=locator(b,p,"runtime-A");
  check(l.resolve()!=null,"unknown renamed graph recognized");int q=b.queries;check(l.resolve()!=null&&b.queries==q,"same instance no duplicate query");
  check(locator(b,p,"runtime-A").resolve()!=null&&b.queries==q,"complete cached graph no search");
  check(locator(b,p,"runtime-B").resolve()!=null&&b.queries>q,"patch/schema mismatch re-search");
  b=bridge();b.inserts.clear();l=locator(b,null,"none");check(l.resolve()==null&&l.isNoMatch(),"completed zero match terminal");q=b.queries;check(l.resolve()==null&&b.queries==q,"negative match not rerun");
  b=bridge();l=locator(b,null,"UI");Looper.main=true;check(l.resolve()==null&&b.queries==0&&!l.isNoMatch(),"main thread does not query or terminate");Looper.main=false;check(l.resolve()!=null,"worker can resolve after UI deferral");
  b=bridge();MethodData valid=b.inserts.get(0),bad=new MethodData(valid.method);bad.failure=new RuntimeException("original");b.inserts.add(0,bad);l=locator(b,null,"transient");
  check(l.resolve()==null&&!l.isNoMatch(),"incomplete candidate list is not a permanent miss");
  check(valid.resolves>0,"bad candidate does not prevent siblings from being inspected");
  check(dev.own.utils.HLog.last!=null&&dev.own.utils.HLog.last.getCause()==bad.failure,"loader cause retained");
  b.inserts.remove(bad);check(l.resolve()!=null,"transient failure retries after loader recovers");
  b=bridge();b.lookups.add(new MethodData(DynamicCoreSuite.Store.class.getMethod("lookupRenamed",String.class,long.class)));l=locator(b,null,"duplicated");check(l.resolve()!=null,"duplicate identical members deduplicated");
  b=bridge();b.fields.remove("field_content");l=locator(b,null,"incomplete");check(l.resolve()==null&&l.isNoMatch(),"missing field-edge role rejected");
  b=bridge();b.fields.get("field_content").writers.add(new MethodData(DynamicCoreSuite.Record.class.getMethod("b",String.class)));l=locator(b,null,"ambiguous");check(l.resolve()==null&&l.isNoMatch(),"ambiguous writer rejected");
  System.out.println("Actual Java dynamic local locator PASS assertions="+checks+"; cached graph, negative result, main deferral, incomplete/ambiguous graph, loader recovery");
 }
}'''
}

def main():
 with tempfile.TemporaryDirectory(prefix='own-local-locator-',dir=ROOT/'.dev-tools/temp') as temp:
  p=Path(temp);sources=[]
  for name,text in {**SOURCES,'dev/own/utils/KavaReflector.java':REFLECT,'test/DynamicCoreSuite.java':SUITE}.items():
   path=p/name;path.parent.mkdir(parents=True,exist_ok=True);path.write_text(text,encoding='utf-8');sources.append(str(path))
  sources.extend(str(ROOT/name) for name in ['app/src/main/java/dev/own/compat/LocalMessageBinding.java','app/src/main/java/dev/own/compat/HostLoadPolicy.java','app/src/main/java/dev/own/dexkit/DynamicLocalMessageLocator.java'])
  subprocess.run([str(JDK/'javac.exe'),'-encoding','UTF-8','--release','21','-d',str(p)]+sources,check=True)
  subprocess.run([str(JDK/'java.exe'),'-cp',str(p),'test.LocalLocatorSuite'],check=True)
if __name__=='__main__':main()
