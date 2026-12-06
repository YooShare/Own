"""Read-only graph/field-edge evidence for the three supplied WeChat APKs.

Uses exact native log anchors rather than a version->owner table. This static
check does not run DexKit JNI, Android ART, the module or private databases.
"""
from pathlib import Path
import hashlib, re, sys, zipfile
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT))
from scripts.apk_evidence.dex import Dex
FIELDS={'field_isSend':'I','field_talker':'Ljava/lang/String;','field_status':'I',
        'field_content':'Ljava/lang/String;','field_createTime':'J','field_type':'I','field_flag':'I'}

def require(value,msg):
 if not value:raise AssertionError(msg)

def verify(apk):
 print('SAMPLE',apk.name,flush=True)
 with zipfile.ZipFile(apk) as z:
  dexes=[Dex(z.read(n),n) for n in z.namelist() if re.fullmatch(r'classes\d*\.dex',n)]
  classes={};records={}
  for d in dexes:
   for definition,cd in d.classes():
    fields,methods=d.members(cd)
    classes[definition['descriptor']]=(d,definition,fields,methods)
    for index,flags,code in methods:records[d.method(index)]=(d,index,flags,code)
  inserts=[];lookups=[];wrapper=[]
  for d in dexes:
   targets={i for i,s in enumerate(d.strings) if s in {'MsgInfo processAddMsg insert db error','getBySvrId','MicroMsg.SqliteDB','sql is null '}}
   if not targets:continue
   for definition,cd in d.classes():
    ownerstrings=set()
    for index,flags,code in d.members(cd)[1]:
     if not code:continue
     hits=[]
     for _,op,_,off,_ in d.instructions(code):
      if op in (0x1a,0x1b):
       idx=d.u16(off+2) if op==0x1a else d.u32(off+2)
       if idx in targets:hits.append(d.strings[idx])
     ownerstrings.update(hits)
     sig=d.method(index)
     if 'MsgInfo processAddMsg insert db error' in hits:inserts.append(sig)
     if 'getBySvrId' in hits:lookups.append(sig)
    if {'MicroMsg.SqliteDB','sql is null '}.issubset(ownerstrings):wrapper.append(definition['descriptor'])
  require(len(inserts)==1,'insertion anchor must be unique')
  insert=inserts[0];storage=insert.split('->')[0];message=insert.split('(',1)[1].split(')',1)[0]
  require(insert.endswith(')J') and message.startswith('L') and message.count(';')==1,'insert full shape')
  require(len([q for q in lookups if q.startswith(storage+'->') and q.endswith('(Ljava/lang/String;J)'+message)])==1,'same-owner server-ID query')
  family=[];type=message
  while type in classes:
   family.append(type);type=classes[type][1]['super']
  writers={field:[] for field in FIELDS}
  for owner in family:
   d,_,fields,methods=classes[owner]
   for index,flags,code in methods:
    sig=d.method(index)
    if flags&8 or not code:continue
    for field,kind in FIELDS.items():
     if not sig.endswith('('+kind+')V'):continue
     e=d.evidence(index,flags,code)
     if any(v['target'].endswith('->'+field+':'+kind) and 0x59<=v['opcode']<=0x5f for v in e['fields']):writers[field].append(sig)
  for field,methods in writers.items():require(len(methods)==1,'field writer must be unique: '+field+' '+str(methods))
  graphs=set();callers=0
  for sig,(d,index,flags,code) in records.items():
   if not code:continue
   # Production filters registry/storage edges in a two/three-String native caller.
   shape=sig.split('(',1)[1]
   if shape not in ('Ljava/lang/String;Ljava/lang/String;)V','Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V'):continue
   e=d.evidence(index,flags,code)
   if insert not in e['invokes']:continue
   callers+=1;getters=[];registries=[]
   for invoke in e['invokes']:
    if invoke not in records:continue
    _,_,access,_=records[invoke]
    if not access&8 and invoke.endswith('()'+storage):getters.append(invoke)
    if access&8 and '(Ljava/lang/Class;)L' in invoke:registries.append(invoke)
   for getter in getters:
    owner=getter.split('->')[0]
    for registry in registries:
     marker=registry.split(')',1)[1]
     interfaces=[]
     for service in classes[owner][1]['interfaces']:
      if service in classes and marker in classes[service][1]['interfaces']:interfaces.append(service)
     if len(interfaces)==1:graphs.add((insert,getter,registry,interfaces[0]))
  require(len(graphs)==1,'native registry/getter graph not unique: '+str(graphs))
  require(len(wrapper)==1,'SQLite log anchor class not unique: '+str(wrapper))
  print('  INSERT',insert,'; graph_candidates=',len(graphs),'; native_string_callers=',callers)
  print('  GRAPH',next(iter(graphs)))
  print('  SETTERS','; '.join(v[0] for v in writers.values()))
  print('  SQLITE',wrapper[0])
  print('  SHA256',hashlib.sha256(apk.read_bytes()).hexdigest(),flush=True)

if __name__=='__main__':
 for file in ('微信_8.0.78.apk','微信_8.0.80.apk','weixin8081android3220_0x28005111_arm64.apk'):verify(ROOT/'WX'/file)
 print('PASS: 78/80/81 same feature/field-edge rules; no future-version or device behavior claim')
