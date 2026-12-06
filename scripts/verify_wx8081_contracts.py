#!/usr/bin/env python3
"""Check the reviewed 8.0.81 APK contracts; optional JVM fixtures compile real contracts.

Read-only APK analysis with the standard-library DEX parser. No Gradle, device,
ART hook, network request, private data or plugin execution is involved.
"""
import argparse
import hashlib
import os
from pathlib import Path
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from scripts.apk_evidence.dex import Dex

SHA256 = '4b79d12f6ef12b396d3ba766553563f5010d8886057f37de01abc615f6a36b7a'
FINDER_TYPES = [
    'long', 'java.lang.String', 'int', 'int', 'java.lang.String', 'boolean',
    'com.tencent.mm.protobuf.g', 'com.tencent.mm.plugin.finder.storage.zp0', 'long',
    'java.lang.String', 'boolean', 'boolean', 'java.lang.String', 'ci5.t33', 'int',
    'ci5.wb2', 'boolean', 'ci5.yr6', 'com.tencent.mm.protobuf.g', 'java.lang.String',
    'ci5.ke4', 'java.lang.String', 'int', 'int', 'java.lang.String', 'java.lang.Integer',
    'com.tencent.mm.protobuf.g', 'ci5.w53', 'boolean', 'java.lang.String', 'ci5.bt2',
    'ci5.mt2', 'int', 'kotlin.jvm.internal.j',
]
GETTERS = {
    'getMsgId()J': 'field_msgId:J', 'G0()J': 'field_msgSvrId:J',
    'getType()I': 'field_type:I', 'M0()I': 'field_status:I', 'C0()I': 'field_isSend:I',
    'getCreateTime()J': 'field_createTime:J', 'N0()Ljava/lang/String;': 'field_talker:Ljava/lang/String;',
    'j()Ljava/lang/String;': 'field_content:Ljava/lang/String;',
    'B0()Ljava/lang/String;': 'field_imgPath:Ljava/lang/String;',
    'K0()Ljava/lang/String;': 'field_reserved:Ljava/lang/String;',
    'T0()Ljava/lang/String;': 'field_transContent:Ljava/lang/String;',
    'w0()I': 'field_flag:I', 'D0()[B': 'field_lvbuffer:[B',
}


def require(value, message):
    if not value:
        raise AssertionError(message)


def descriptor(name):
    return {'long': 'J', 'int': 'I', 'boolean': 'Z', 'void': 'V'}.get(name, 'L' + name.replace('.', '/') + ';')


CTOR = 'Ltk2/h4;-><init>(' + ''.join(map(descriptor, FINDER_TYPES)) + ')V'
QBAR = 'Lxc4/v;->g(Landroid/app/Activity;Ljava/lang/String;IIILjava/lang/String;IILic4/d;Lcom/tencent/mm/plugin/scanner/view/s;Landroid/os/Bundle;ZIZLcom/tencent/qbar/ScanIdentifyReportInfo;Lci5/cd0;)V'


def linear_trace(dex, record, parameter_types, stop_method):
    """Trace only straight-line register moves/constants up to a selected native call.

    This deliberately refuses branches before that call rather than interpreting
    control flow, and therefore never executes the target bytecode.
    """
    _, access, code = record
    registers = dex.u16(code)
    inputs = dex.u16(code + 2)
    state = {}
    r = registers - inputs
    if not access & 8:
        state[r] = ('this',)
        r += 1
    for i, kind in enumerate(parameter_types):
        state[r] = ('arg', i)
        if kind in ('long', 'double'):
            state[r + 1] = ('wide-tail', i)
            r += 1
        r += 1
    calls = []
    for pc, op, word, off, _ in dex.instructions(code):
        a, b = (word >> 8) & 15, (word >> 12) & 15
        if op in (1, 4, 7):
            state[a] = state.get(b)
            if op == 4:
                state[a + 1] = state.get(b + 1)
        elif op in (2, 5, 8):
            dst, src = word >> 8, dex.u16(off + 2)
            state[dst] = state.get(src)
            if op == 5:
                state[dst + 1] = state.get(src + 1)
        elif op in (3, 6, 9):
            dst, src = dex.u16(off + 2), dex.u16(off + 4)
            state[dst] = state.get(src)
            if op == 6:
                state[dst + 1] = state.get(src + 1)
        elif op == 0x12:
            state[a] = b if b < 8 else b - 16
        elif op in (0x13, 0x16):
            state[word >> 8] = struct.unpack_from('<h', dex.b, off + 2)[0]
            if op == 0x16:
                state[(word >> 8) + 1] = 0
        elif op == 0x14:
            state[word >> 8] = struct.unpack_from('<i', dex.b, off + 2)[0]
        elif op in (0x1a, 0x1b):
            state[word >> 8] = dex.strings[dex.u16(off + 2) if op == 0x1a else dex.u32(off + 2)]
        elif op == 0x22:
            state[word >> 8] = ('new', dex.types[dex.u16(off + 2)])
        elif op in (0xa, 0xb, 0xc):
            state[word >> 8] = ('result',)
        elif 0x28 <= op <= 0x3d:
            raise AssertionError('unexpected control flow before selected call at pc=' + str(pc))
        elif 0x6e <= op <= 0x72 or 0x74 <= op <= 0x78:
            target = dex.method(dex.u16(off + 2))
            if op >= 0x74:
                regs = list(range(dex.u16(off + 4), dex.u16(off + 4) + (word >> 8)))
            else:
                values = dex.u16(off + 4)
                regs = [(values >> (4 * j)) & 15 for j in range(4)] + [a]
                regs = regs[:b]
            values = [state.get(v) for v in regs]
            calls.append((target, values))
            if target == stop_method:
                return values, calls
    raise AssertionError('selected native call not found: ' + stop_method)


def apk_checks(apk):
    with apk.open('rb') as stream:
        require(hashlib.file_digest(stream, 'sha256').hexdigest() == SHA256, 'wrong APK SHA-256')
    owners = {
        'Ltm/d8;', 'Lcom/tencent/mm/ui/chatting/adapter/k;', 'Lcy3/z1;',
        'Lcom/tencent/mm/view/recyclerview/WxRecyclerAdapter;', 'Lp16/s0;', 'Lp16/r0;', 'Lp16/n0;',
        'Lcom/tencent/mm/pluginsdk/ui/chat/ChatFooter;', 'Lhn4/b;', 'Lxc4/v;',
        'Ltk2/h4;', 'Lcom/tencent/mm/plugin/a8;', 'Lym5/d0;',
        'Lcom/tencent/mm/protocal/protobuf/SnsObject;', 'Lci5/dk6;',
        'Lcom/tencent/mm/storage/i9;', 'Lcom/tencent/mm/plugin/messenger/foundation/b3;',
    }
    classes = {}
    with zipfile.ZipFile(apk) as archive:
        for name in sorted(n for n in archive.namelist() if re.fullmatch(r'classes(?:\d+)?\.dex', n)):
            dex = Dex(archive.read(name), name)
            for definition, data in dex.classes():
                if definition['descriptor'] in owners:
                    classes[definition['descriptor']] = dex, data, definition
    require(owners <= classes.keys(), 'missing target owners')

    def record(signature, instance=True):
        owner = signature.split('->')[0]
        dex, data, _ = classes[owner]
        for item in dex.members(data)[1]:
            if dex.method(item[0]) == signature:
                require(item[1] & 1 and not item[1] & 0x400 and (not instance or not item[1] & 8), 'not public concrete matching method: ' + signature)
                return dex, item, dex.evidence(*item)
        raise AssertionError('missing method: ' + signature)

    dex, data, _ = classes['Ltm/d8;']
    fields = {f['signature'].split('->')[1]: f['access'] for f in dex.members(data)[0]}
    for getter, field in GETTERS.items():
        _, _, evidence = record('Ltm/d8;->' + getter)
        require(fields[field] & 2, 'expected private backing field: ' + field)
        require(any(f['target'] == 'Ltm/d8;->' + field and f['opcode'] in (0x52, 0x53, 0x54)
                    for f in evidence['fields']), 'getter does not read exact backing field: ' + getter)
    # The message override returns a share display timestamp when msgsource has one.
    # The row-sort API must read the raw inherited private field before any getter.
    _, _, evidence = record('Lcom/tencent/mm/storage/i9;->getCreateTime()J')
    require('.msgsource.share_msg.createtime' in evidence['strings'] and
            'Ltm/d8;->getCreateTime()J' in evidence['invokes'], 'message display-time override changed')
    source = (ROOT / 'app/src/main/java/dev/own/hooks/api/message/WeChatLocalMessageApi.kt').read_text(encoding='utf-8')
    helper = source.split('private fun readStoredValue(', 1)[1].split('private fun set(', 1)[0]
    row_read = 'if (field == "field_createTime") return KavaReflector.readField(message, field)'
    require(row_read in helper and helper.index(row_read) < helper.index('messageGetterName(field)'), 'row sort time must bypass virtual share-time getter')
    bdex, brecord, _ = record('Lcom/tencent/mm/plugin/messenger/foundation/b3;->a(Ljava/lang/String;Ljava/lang/String;)V', instance=False)
    instructions = {pc: (op, word, off) for pc, op, word, off, _ in bdex.instructions(brecord[2])}
    op, word, off = instructions[62]
    require(op == 0x1c and word >> 8 == 3 and bdex.types[bdex.u16(off + 2)] == 'Lgt3/c4;', 'native service const-class must be gt3.c4 in v3')
    op, word, off = instructions[64]
    require(op == 0x71 and word == 0x1071 and bdex.u16(off + 4) == 3 and
            bdex.method(bdex.u16(off + 2)) == 'Ljr0/i1;->v(Ljava/lang/Class;)Lor0/a;', 'registry must receive the native interface class directly')
    op, word, off = instructions[70]
    require(op == 0x1f and bdex.types[bdex.u16(off + 2)] == 'Lcom/tencent/mm/plugin/messenger/foundation/h2;', 'service result concrete owner cast changed')
    adapter = 'Lcom/tencent/mm/ui/chatting/adapter/k;'
    base = 'Lcom/tencent/mm/view/recyclerview/WxRecyclerAdapter;'
    require(classes['Lcy3/z1;'][2]['super'] == base, 'adapter superclass path changed')
    _, _, evidence = record(adapter + '->E0(Lp16/s0;I)V')
    require(base + '->E0(Lp16/s0;I)V' in evidence['invokes'], 'full bind no longer delegates to base')
    record(base + '->F0(Lp16/s0;ILjava/util/List;)V')
    _, _, evidence = record(adapter + '->getItem(I)Ljava/lang/Object;')
    require(adapter + '->Y0(I)Lcom/tencent/mm/storage/i9;' in evidence['invokes'], 'getItem bridge changed')
    _, _, evidence = record(adapter + '->Y0(I)Lcom/tencent/mm/storage/i9;')
    require(any(f['target'] == 'Lus5/a;->b:Lcom/tencent/mm/storage/i9;' for f in evidence['fields']), 'item message field changed')
    require(classes['Lp16/s0;'][2]['super'] == 'Lp16/r0;' and
            classes['Lp16/r0;'][2]['super'] == 'Landroidx/recyclerview/widget/k3;', 'holder superclass chain changed')
    _, _, evidence = record('Lcom/tencent/mm/pluginsdk/ui/chat/ChatFooter;->v2(Ljava/lang/String;JLaf5/i;)V')
    require('invalid quote msg id:%s' in evidence['strings'] and
            'Lpz0/i0;->k2(Ljava/lang/String;J)Lcom/tencent/mm/storage/i9;' in evidence['invokes'], 'quote anchor/lookup changed')
    _, _, evidence = record('Lhn4/b;->c()Z')
    require({'enableFlutterSNSPage', 'com.tencent.mm.plugin.sns.router.SnsRouter'} <= set(evidence['strings']), 'SNS router anchors changed')
    sdex, srecord, sevidence = record('Lcom/tencent/mm/protocal/protobuf/SnsObject;->op(I[Ljava/lang/Object;)I')
    last_new = None
    comment_node = False
    for pc, op, _, off, _ in sdex.instructions(srecord[2]):
        if op == 0x22:
            last_new = sdex.types[sdex.u16(off + 2)]
        elif op == 0x54 and sdex.field(sdex.u16(off + 2)) == 'Lcom/tencent/mm/protocal/protobuf/SnsObject;->CommentUserList:Ljava/util/LinkedList;' and last_new == 'Lci5/dk6;':
            comment_node = True
    require(comment_node, 'SnsObject parser no longer creates dk6 for CommentUserList')
    _, _, evidence = record('Lci5/dk6;->op(I[Ljava/lang/Object;)I')
    require({'Lci5/dk6;->d:Ljava/lang/String;', 'Lci5/dk6;->h:Ljava/lang/String;', 'Lci5/dk6;->i:I', 'Lci5/dk6;->m:I', 'Lci5/dk6;->r:J'} <= {f['target'] for f in evidence['fields']}, 'SNS comment field layout changed')
    qdex, qrecord, evidence = record(QBAR)
    require({'MicroMsg.QBarStringHandler', 'key_offline_scan_show_tips'} <= set(evidence['strings']), 'QBar anchors changed')
    # The only prologue branch substitutes an empty URL for null; the four int
    # boxes read the untouched incoming registers directly. Lock the reviewed
    # body and check these calls rather than pretending to interpret that branch.
    require(evidence['code_sha256'] == 'd01196a001d2aceca5010945d23d1c3df0611e0e021a36cf64c36e9147f50d83', 'QBar body changed; re-review argument mapping')
    boxes = []
    for pc, op, word, off, _ in qdex.instructions(qrecord[2]):
        if pc > 50:
            break
        if op == 0x77 and qdex.method(qdex.u16(off + 2)) == 'Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;':
            require(word >> 8 == 1, 'QBar integer box arity changed')
            boxes.append(qdex.u16(off + 4))
    first_arg = qdex.u16(qrecord[2]) - qdex.u16(qrecord[2] + 2) + 1
    require(boxes == [first_arg + i for i in (2, 3, 7, 4)], 'QBar source/scene incoming registers changed')
    _, _, evidence = record(CTOR)
    require('/cgi-bin/micromsg-bin/findergetcommentdetail' in evidence['strings'], 'Finder endpoint changed')
    _, _, evidence = record('Ltk2/h4;->F(IILjava/lang/String;Lcom/tencent/mm/protobuf/f;Lcom/tencent/mm/modelbase/o1;)V')
    require('Lha3/s;->F(IILjava/lang/String;Lcom/tencent/mm/protobuf/f;Lcom/tencent/mm/modelbase/o1;)V' in evidence['invokes'], 'Finder callback superclass changed')
    _, _, evidence = record('Ltk2/h4;->l()Lg56/g;')
    require('Lha3/n;->l()Lg56/g;' in evidence['invokes'], 'Finder dispatch changed')
    dex, native, _ = record('Lcom/tencent/mm/plugin/a8;->Bm(JLjava/lang/String;I)Leg6/l;')
    values, _ = linear_trace(dex, native, ['long', 'object', 'int'], CTOR)
    # Constructor invoke/range has receiver + 34 parameters + the second word of two longs.
    expected = [('new', 'Ltk2/h4;'), ('arg', 0), ('wide-tail', 0), ('arg', 1), ('arg', 2), 2, '', 1] + [0] * 29
    expected[35] = -8256
    require(values == expected, 'native Finder constructor argument words changed: ' + repr(values))
    print('APK contracts PASS: 13 private-field getters, adapter/quote/SNS/QBar, Finder ABI and native argument words')


def jvm_checks():
    jdk = ROOT / '.dev-tools/jdk-21.0.10/bin'
    javac = str(jdk / 'javac.exe') if (jdk / 'javac.exe').is_file() else shutil.which('javac')
    java = str(jdk / 'java.exe') if (jdk / 'java.exe').is_file() else shutil.which('java')
    require(javac and java, 'existing JDK required for --jvm')
    with tempfile.TemporaryDirectory(prefix='own-wx81-contract-') as folder:
        folder = Path(folder)
        files = []

        def put(name, text):
            path = folder / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding='utf-8')
            files.append(str(path))

        names = set(FINDER_TYPES) - {'long', 'int', 'boolean', 'java.lang.String', 'java.lang.Integer'}
        names |= {'com.tencent.mm.protobuf.f', 'com.tencent.mm.modelbase.o1', 'g56.g', 'f06.g', 'android.content.ContentValues'}
        for name in sorted(names):
            package, cls = name.rsplit('.', 1)
            put(name.replace('.', '/') + '.java', f'package {package}; public class {cls} {{}}')
        parameters = ','.join(kind + ' p' + str(i) for i, kind in enumerate(FINDER_TYPES))
        methods = f'''public h4({parameters}) {{}}
            public h4(long id,String nonce,int scene,int key) {{}}
            public void F(int a,int b,String c,com.tencent.mm.protobuf.f d,com.tencent.mm.modelbase.o1 e) {{}}
            public void A(int a,int b,String c,com.tencent.mm.protobuf.f d,com.tencent.mm.modelbase.o1 e) {{}}
            public g56.g l() {{return null;}} public f06.g k() {{return null;}}'''
        put('tk2/h4.java', 'package tk2; public class h4 {' + methods + '}')
        put('fixture/Wrong.java', 'package fixture; public class Wrong {' + methods.replace('h4(', 'Wrong(') + '}')
        put('android/view/View.java', 'package android.view; public class View {}')
        put('android/app/Activity.java', 'package android.app; public class Activity {}')
        put('android/os/Bundle.java', 'package android.os; public class Bundle {}')
        put('dev/own/utils/KavaReflector.java', '''package dev.own.utils; public class KavaReflector {
            public static java.util.List<java.lang.reflect.Method> declaredMethods(Class<?> c) { return java.util.Arrays.asList(c.getDeclaredMethods()); }
            public static java.lang.reflect.Field findFieldRecursive(Class<?> c,String n) { for(;c!=null;c=c.getSuperclass())try{return c.getDeclaredField(n);}catch(NoSuchFieldException e){}return null; }
            public static java.lang.reflect.Method findDeclaredMethod(Class<?> c,String n,Class<?>...p){try{return c.getDeclaredMethod(n,p);}catch(NoSuchMethodException e){return null;}}
            public static java.lang.reflect.Method findMethodRecursive(Class<?> c,String n,Class<?>...p){for(;c!=null;c=c.getSuperclass()){java.lang.reflect.Method m=findDeclaredMethod(c,n,p);if(m!=null)return m;}return null;}
        }''')
        put('ym5/d0.java', 'package ym5; public class d0 { public long m(String a,String b,android.content.ContentValues c){return 0;} public int q(String a,android.content.ContentValues b,String c,String[] d){return 0;} }')
        getter_assertions = '\n'.join('check("' + getter.split('(')[0] + '".equals(p.messageGetterName("' + field.split(':')[0] + '")),"getter ' + getter + '");' for getter, field in GETTERS.items())
        put('Suite.java', '''import dev.own.compat.*; public class Suite {
            static class Row { private long field_createTime=1700000000123L; public long getCreateTime(){return field_createTime;} }
            static class Shared extends Row { @Override public long getCreateTime(){return 1500000000000L;} }
            static int count; static void check(boolean v,String s){count++;if(!v)throw new AssertionError(s);}
            public static void main(String[] ignored) throws Exception {
                WeChatHostProfile p=WeChatHostProfile.WX_8081;
                check(WeChatHostProfile.forVersion("8.0.81",3220)==p,"exact profile");
                check(WeChatHostProfile.forVersion("8.0.81",3180)==null,"mismatch rejected");
                check(WeChatHostProfile.forVersion("8.0.80",3220)!=p,"same code separate profile");
                check(FinderDetailContract.forHost(null)==null,"unknown rejected");
                check("gt3.c4".equals(p.messageServiceClassName) && "com.tencent.mm.plugin.messenger.foundation.h2".equals(p.messageServiceOwnerClassName),"native registry interface versus concrete method owner");
                Shared shared=new Shared();
                check((Long)Row.class.getDeclaredMethod("getCreateTime").invoke(shared)==1500000000000L,"base Method.invoke still dispatches share override");
                var raw=Row.class.getDeclaredField("field_createTime"); raw.setAccessible(true);
                check(raw.getLong(shared)==1700000000123L,"private inherited row sort time remains raw");
                FinderDetailContract c=FinderDetailContract.forHost(p);
                check(c!=null && c.usesCgi && "tk2.h4".equals(c.requestClassName),"Finder profile");
                for(var ctor:tk2.h4.class.getDeclaredConstructors()) check(c.matchesConstructor(ctor)==(ctor.getParameterCount()==34),"constructor ABI");
                for(var ctor:fixture.Wrong.class.getDeclaredConstructors()) check(!c.matchesConstructor(ctor),"wrong constructor owner");
                check(c.matchesCallback(tk2.h4.class.getDeclaredMethod("F",int.class,int.class,String.class,com.tencent.mm.protobuf.f.class,com.tencent.mm.modelbase.o1.class)),"callback");
                check(!c.matchesCallback(tk2.h4.class.getDeclaredMethod("A",int.class,int.class,String.class,com.tencent.mm.protobuf.f.class,com.tencent.mm.modelbase.o1.class)),"wrong callback");
                check(c.matchesDispatch(tk2.h4.class.getDeclaredMethod("l")),"dispatch");
                check(!c.matchesDispatch(tk2.h4.class.getDeclaredMethod("k")),"old dispatch rejected");
                check(!FinderDetailContract.forHost(WeChatHostProfile.WX_8080).matchesDispatch(tk2.h4.class.getDeclaredMethod("l")),"cross version rejected");
                Object[] a=c.arguments(77L,"nonce",21,123456);
                Object[] expected={77L,"nonce",21,2,"",true,null,null,0L,null,false,false,null,null,0,null,false,null,null,null,null,null,0,0,null,null,null,null,false,null,null,null,-8256,null};
                check(a.length==expected.length,"argument count");
                for(int i=0;i<a.length;i++)check(java.util.Objects.equals(a[i],expected[i]),"argument "+i);
                check(c.errorTypeIndex()==0 && c.errorCodeIndex()==1 && c.responseIndex()==3 && c.rawResponseIndex()==-1,"callback indexes");
                check(DatabaseWrapperContract.accepts(ym5.d0.class,p),"DB wrapper");
                check(!DatabaseWrapperContract.accepts(ym5.d0.class,WeChatHostProfile.WX_8080),"old DB rejects new owner");
                check("E0".equals(p.adapterBindMethodName)&&"F0".equals(p.adapterPayloadBindMethodName)&&"p16.s0".equals(p.adapterHolderClassName)&&"Y0".equals(p.adapterItemMethodName),"adapter");
                check("v2".equals(p.quoteMethodName)&&"af5.i".equals(p.quoteExtraClassName),"quote");
                check("hn4.b".equals(p.snsRouterClassName),"SNS");
                check("xc4.v".equals(p.qbarHandlerClassName)&&"ic4.d".equals(p.qbarCallbackClassName)&&"ci5.cd0".equals(p.qbarResultClassName),"QBar");
                ''' + getter_assertions + '''
                check(p.messageGetterName("unknown")==null,"unknown field rejected");
                check(WeChatHostProfile.WX_8080.messageGetterName("field_content")==null,"no old getter guess");
                System.out.println("Actual production Java contracts JVM PASS assertions="+count);
            }}''')
        production = ROOT / 'app/src/main/java/dev/own/compat'
        files += [str(production / name) for name in ['WeChatHostProfile.java', 'FinderDetailContract.java', 'DatabaseWrapperContract.java', 'DynamicFeatureContracts.java']]
        output = folder / 'classes'
        subprocess.run([javac, '-encoding', 'UTF-8', '-d', str(output)] + files, check=True, timeout=60)
        subprocess.run([java, '-cp', str(output), 'Suite'], check=True, timeout=30)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk', nargs='?', type=Path, default=ROOT / 'WX/weixin8081android3220_0x28005111_arm64.apk')
    parser.add_argument('--jvm', action='store_true', help='Also compile actual production contracts against independent host fixtures')
    args = parser.parse_args()
    apk_checks(args.apk)
    if args.jvm:
        jvm_checks()
    print('Scope: static DEX + optional isolated JVM only; ART, device behavior and live responses remain unverified')


if __name__ == '__main__':
    main()
