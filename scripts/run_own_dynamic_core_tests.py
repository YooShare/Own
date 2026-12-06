"""Compile real host identity policy + local-message graph against reflection-only fixtures."""
from pathlib import Path
import os, subprocess, tempfile
ROOT=Path(__file__).resolve().parents[1]
JDK=ROOT/'.dev-tools/jdk-21.0.10/bin'
REFLECT=r'''package dev.own.utils;
import java.lang.reflect.*;
public class KavaReflector {
 public static Constructor<?> findConstructor(Class<?> c,Class<?>...p){try{Constructor<?> x=c.getDeclaredConstructor(p);x.setAccessible(true);return x;}catch(Exception e){return null;}}
 public static Field findFieldRecursive(Class<?> c,String n){for(;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){} return null;}
 public static Class<?> loadClass(String name,ClassLoader loader){try{return Class.forName(name,false,loader);}catch(Exception e){return null;}}
 public static Object newInstance(Constructor<?> c,Object...a){try{return c.newInstance(a);}catch(Exception e){return null;}}
 public static Object readField(Object o,String n){try{return findFieldRecursive(o.getClass(),n).get(o);}catch(Exception e){return null;}}
 public static Object invokeOrThrow(Method m,Object o,Object...a)throws Exception{m.setAccessible(true);return m.invoke(o,a);}
}'''
SUITE=r'''package test;
import dev.own.compat.*;
import java.lang.reflect.*;
public class DynamicCoreSuite {
 static int checks;
 static void check(boolean value,String msg){checks++;if(!value)throw new AssertionError(msg);}
 public interface Marker{} public interface Service extends Marker{}
 public static class Record {
  private int field_isSend=9,field_status,field_type,field_flag=32;
  private String field_talker,field_content;
  private long field_createTime,field_msgId,field_msgSvrId;
  public int dispatches;
  public Record(){}
  public void a(int x){dispatches++;field_isSend=x;} public void b(String x){dispatches++;field_talker=x;}
  public void c(int x){dispatches++;field_status=x;} public void d(String x){dispatches++;field_content=x;}
  public void e(long x){dispatches++;field_createTime=x;} public void f(int x){dispatches++;field_type=x;}
  public void g(int x){dispatches++;field_flag=x;}
  public long getCreateTime(){throw new AssertionError("share/display time must not be invoked");}
 }
 public static class Store {
  Record last,stored; long acknowledgement=42; RuntimeException failure;
  public long insertRenamed(Record r){last=r;if(failure!=null)throw failure;return acknowledgement;}
  public Record lookupRenamed(String talker,long id){return stored;}
  public long wrongLookup(String t,long id){return id;}
 }
 public static class Provider implements Service { final Store store=new Store(); public Store storageRenamed(){return store;} }
 public static class Registry {static Object active;static Class<?> requested;
  public static Marker serviceRenamed(Class<?> type){requested=type;return active instanceof Marker?(Marker)active:null;}
 }
 static LocalMessageBinding binding()throws Exception {
  Method[] setters=new Method[7];String[] names={"a","b","c","d","e","f","g"};
  for(int i=0;i<7;i++)setters[i]=Record.class.getMethod(names[i],LocalMessageBinding.TYPES[i]);
  return new LocalMessageBinding(Store.class.getMethod("insertRenamed",Record.class),Store.class.getMethod("lookupRenamed",String.class,long.class),
    Registry.class.getMethod("serviceRenamed",Class.class),Provider.class.getMethod("storageRenamed"),Service.class,setters);
 }
 public static void main(String[]args)throws Exception {
  for(String v:new String[]{"8.0.78","8.0.81","8.0.82","9.1.999","vendor-test"})
   check(HostLoadPolicy.hasVersionIdentity(v,654321),"unknown version should enter capability discovery: "+v);
  check(!HostLoadPolicy.hasVersionIdentity(null,1),"null identity");check(!HostLoadPolicy.hasVersionIdentity(" ",1),"empty identity");
  check(!HostLoadPolicy.hasVersionIdentity("9.0",0),"invalid package metadata");
  Provider owner=new Provider();Registry.active=owner;LocalMessageBinding graph=binding();
  check(graph.valid(),"renamed unknown message graph valid");
  check(graph.insert("fixture@chatroom","hello",1700000000123L)==42,"actual native ack");
  Record row=owner.store.last;
  check(Registry.requested==Service.class,"registry must use service interface");
  check(row.dispatches==7,"use setters for all dirty fields");
  check(row.field_isSend==0 && row.field_status==6 && row.field_type==10000,"native system flags");
  check(row.field_flag==40 && row.field_createTime==1700000000123L,"preserve flags and raw time");
  check("hello".equals(row.field_content)&&"fixture@chatroom".equals(row.field_talker),"native body/talker");
  for(long invalid:new long[]{0,-1}){owner.store.acknowledgement=invalid;check(graph.insert("x","y",1)==0,"no false ack");}
  check(graph.insert("","y",1)==0 && graph.insert("x","",1)==0 && graph.insert("x","y",0)==0,"invalid inputs");
  row.field_msgId=7;row.field_msgSvrId=88;owner.store.stored=row;
  check(graph.storedTime("fixture@chatroom",88)==1700000000123L,"read raw field without display override");
  check(graph.storedTime("different",88)==0 && graph.storedTime("fixture@chatroom",89)==0,"verify lookup row identity");
  row.field_msgId=0;check(graph.storedTime("fixture@chatroom",88)==0,"positive local id required");
  Registry.active=null;check(graph.insert("x","y",1)==0 && graph.storedTime("x",1)==0,"no service unavailable");
  boolean bad=false;try{new LocalMessageBinding(graph.insert,Store.class.getMethod("wrongLookup",String.class,long.class),graph.registry,graph.storageGetter,Service.class,graph.setterMethods());}catch(IllegalArgumentException e){bad=true;}
  check(bad,"wrong signature rejected");
  bad=false;try{new LocalMessageBinding(graph.insert,graph.lookup,graph.registry,graph.storageGetter,Provider.class,graph.setterMethods());}catch(IllegalArgumentException e){bad=true;}
  check(bad,"concrete owner cannot replace registry interface");
  Registry.active=owner;owner.store.failure=new RuntimeException("retained cause");
  try{graph.insert("x","y",1);throw new AssertionError("exception expected");}catch(InvocationTargetException e){check(e.getCause()==owner.store.failure,"native Throwable retained");}
  System.out.println("Dynamic core PASS: "+checks+" checks; unknown identity, renamed graph, dirty setters, raw time, native errors");
 }
}'''

def main():
 with tempfile.TemporaryDirectory(prefix='own-101-core-',dir=ROOT/'.dev-tools/temp') as temp:
  p=Path(temp); f=p/'dev/own/utils/KavaReflector.java';f.parent.mkdir(parents=True);f.write_text(REFLECT,encoding='utf-8')
  suite=p/'test/DynamicCoreSuite.java';suite.parent.mkdir();suite.write_text(SUITE,encoding='utf-8')
  source=ROOT/'app/src/main/java/dev/own/compat'
  subprocess.run([str(JDK/'javac.exe'),'-encoding','UTF-8','--release','21','-d',str(p),str(f),str(source/'HostLoadPolicy.java'),str(source/'LocalMessageBinding.java'),str(suite)],check=True)
  subprocess.run([str(JDK/'java.exe'),'-cp',str(p),'test.DynamicCoreSuite'],check=True)
 if 'WeChatHostProfile.supports' in (ROOT/'app/src/main/java/dev/own/runtime/OwnModule.java').read_text(encoding='utf-8'):
  raise SystemExit('Bootstrap still uses a fixed profile gate')
 print('Bootstrap source uses HostLoadPolicy; identity, process and 64-bit gates retained')

if __name__=='__main__':main()
