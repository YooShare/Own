"""Verify the actual Own Release APK identity, retained script API and first-party JNI."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import struct
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from scripts.apk_evidence.dex import Dex

RETAINED = [
    'Ldev/own/runtime/OwnModule;',
    'Ldev/own/crash/NativeCrashBridge;',
    'Ldev/own/hooks/items/script/engine/RustScriptInterpreter;',
    'Ldev/own/hooks/items/script/ScriptPluginRuntime;',
    'Ldev/own/hooks/items/script/ScriptPluginBridge;',
    'Ldev/own/hooks/items/script/ScriptMessageBean;',
    'Ldev/own/hooks/api/core/WeChatApis;',
    'Ldev/own/hooks/api/model/WeChatMessage;',
    'Ldev/own/utils/KavaReflector;',
    'Lbshrs/PluginCompatibility;',
    'Lme/yun/bsh/rust/Native;',
    'Lme/yun/silk/SilkCodec;',
    'Lorg/luckypray/dexkit/DexKitBridge;',
]


def require(condition, text):
    if not condition: raise ValueError(text)


def elf_symbols(blob):
    require(blob[:6] == b'\x7fELF\x02\x01', 'native payload is not little-endian ELF64')
    require(struct.unpack_from('<H',blob,18)[0] == 183, 'native payload is not AArch64')
    shoff=struct.unpack_from('<Q',blob,40)[0]
    shsize, shcount = struct.unpack_from('<HH',blob,58)
    sections=[struct.unpack_from('<IIQQQQIIQQ',blob,shoff+i*shsize) for i in range(shcount)]
    result=[]
    for section in sections:
        if section[1] != 11: continue
        strings=sections[section[6]]
        names=blob[strings[4]:strings[4]+strings[5]]
        for offset in range(section[4],section[4]+section[5],section[9]):
            name,info,_,index,_,_=struct.unpack_from('<IBBHQQ',blob,offset)
            if index != 0 and info >> 4 in (1,2):
                end=names.index(b'\0',name)
                result.append(names[name:end].decode('ascii','replace'))
    phoff=struct.unpack_from('<Q',blob,32)[0]
    phsize,phcount=struct.unpack_from('<HH',blob,54)
    alignments=[]
    for i in range(phcount):
        values=struct.unpack_from('<IIQQQQQQ',blob,phoff+i*phsize)
        if values[0] == 1: alignments.append(values[7])
    return result, alignments


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk',type=Path)
    parser.add_argument('--certificate',required=True)
    parser.add_argument('--report',type=Path)
    parser.add_argument('--version-name', default='1.0.1')
    parser.add_argument('--version-code', type=int, default=2)
    args=parser.parse_args()
    apk=args.apk.resolve(strict=True)
    sdk=ROOT/'.dev-tools/android-sdk/build-tools/36.0.0'
    badging=subprocess.run([str(sdk/'aapt.exe'),'dump','badging',str(apk)],capture_output=True,check=True).stdout.decode('utf-8','replace')
    require(f"package: name='dev.own' versionCode='{args.version_code}' versionName='{args.version_name}'" in badging,'incorrect final APK package/version')
    require("native-code: 'arm64-v8a'" in badging,'incorrect final APK native ABI')
    verify=subprocess.run([str(sdk/'apksigner.bat'),'verify','--verbose','--print-certs',str(apk)],capture_output=True,check=True)
    signature=verify.stdout.decode('utf-8','replace')
    expected=args.certificate.lower().replace(':','')
    require('certificate SHA-256 digest: '+expected in signature,'final certificate is not the expected new Own signer')
    require('Verified using v2 scheme (APK Signature Scheme v2): true' in signature,'APK v2 signature was not verified')
    classes=set()
    final_strings=set()
    bootstrap_strings=None
    with zipfile.ZipFile(apk) as archive:
        names=archive.namelist()
        require(len(names)==len(set(names)),'APK contains duplicate ZIP paths')
        entry=archive.read('META-INF/xposed/java_init.list').decode().strip()
        require(entry=='dev.own.runtime.OwnModule','stale Xposed entry')
        if args.version_name == '1.0.1':
            license_path = 'assets/third_party/Hchat-alt-entry/LICENSE'
            require(license_path in names,'reference MIT notice missing from delivery APK')
            require(b'Copyright (c) 2026 Hchat contributors' in archive.read(license_path),'reference copyright notice changed')
        native=[name for name in names if name.startswith('lib/') and name.endswith('.so')]
        require(all(name.startswith('lib/arm64-v8a/') for name in native),'unexpected native ABI directory')
        required_libraries={'libown_crash.so','libbsh_rs.so','libdexkit.so','libsilk_codec.so'}
        require(required_libraries.issubset({Path(name).name for name in native}),'required native library missing')
        require(not any(Path(name).name in {'libyoo_crash.so','libhchat_crash.so'} for name in native),'old crash library was packaged')
        for name in names:
            if re.fullmatch(r'classes\d*\.dex',name):
                dex = Dex(archive.read(name),name)
                final_strings.update(dex.strings)
                for definition,class_data in dex.classes():
                    classes.add(definition['descriptor'])
                    if definition['descriptor'] == 'Ldev/own/runtime/OwnModule;':
                        for index,access,code in dex.members(class_data)[1]:
                            if '->isSupportedHostVersion(Ljava/lang/String;J)Z' in dex.method(index):
                                bootstrap_strings = dex.evidence(index,access,code)['strings']
        require(set(RETAINED).issubset(classes),'R8 removed/renamed required dynamic types: '+str(sorted(set(RETAINED)-classes)))
        old_classes=sorted(c for c in classes if c.startswith(('Ldev/yoo/','Lh/Hchat/','Ldev/wxenh/')))
        require(not old_classes,'stale first-party class definitions: '+str(old_classes[:10]))
        exports,alignments=elf_symbols(archive.read('lib/arm64-v8a/libown_crash.so'))
        require('Java_dev_own_crash_NativeCrashBridge_nativeInstall' in exports,'new JNI export missing')
        require(not any('dev_yoo' in name or 'h_Hchat' in name for name in exports),'stale crash JNI exports')
        require(alignments and min(alignments)>=16384,'Own crash JNI LOAD segments are not 16KiB aligned')
    cross_version = {}
    if args.version_name == '1.0.1':
        # R8 folds the schema separator into these constants. Emoji collection limit
        # is retained source but not a registered Own product feature, so its unused
        # locator may be removed without affecting the active fourteen features.
        required_features = {'own-dex-v2','|own_dynamic_features_v1','|local-message-graph-v1',
                             '|finder-structural34-v1','sqlite-anchor-v1','key_offline_scan_show_tips',
                             'invalid quote msg id','MsgInfo processAddMsg insert db error'}
        require(required_features.issubset(final_strings),'R8 discarded required locator/cache schema: '+str(required_features-final_strings))
        require(bootstrap_strings is not None,'public host policy entry is missing')
        require(not any(re.fullmatch(r'8\.0\.\d+',text) for text in bootstrap_strings),
                'bootstrap policy contains a fixed WeChat version literal')
        cross_version={'locatorSchemasAndAnchorsRetained':sorted(required_features),
                       'bootstrapHasFixedWechatVersionLiteral':False}
    result={
        'result':'PASS','package':'dev.own','versionName':args.version_name,'versionCode':args.version_code,
        'apkBytes':apk.stat().st_size,'apkSha256':hashlib.sha256(apk.read_bytes()).hexdigest(),
        'certificateSha256':expected,'apkV2Verified':True,'entry':entry,
        'nativeLibraries':native,'requiredDynamicClasses':RETAINED,
        'staleFirstPartyClasses':old_classes,'ownCrashExports':exports,
        'ownCrashLoadAlignments':alignments,'crossVersionChecks':cross_version,
        'boundary':'APK structure, signature, R8 retention and native ABI only; no installation, ART or device behavior tested'
    }
    if args.report:
        args.report.parent.mkdir(parents=True,exist_ok=True)
        args.report.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(result,ensure_ascii=False,indent=2))


if __name__=='__main__': main()
