#!/usr/bin/env python3
"""Offline JDK21 contracts for Own's real cache, feature manager, scheduler and API warmup.

Uses only Own's project-local compiler/dependency cache, no Gradle or downloads.
Android, FastKV preferences and host API effects are fixtures. DexMethod is the
cached production DexKit resolver; separate writer/reader JVMs verify the
persistent descriptor contract, not FastKV binary or Android multiprocess refresh.
"""
from pathlib import Path
import os
import runpy
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
CACHE = ROOT / '.dev-tools/gradle-user-home/caches/modules-2/files-2.1'
FIXTURES = ROOT / 'scripts/tests/cache_isolation'
JDK = ROOT / '.dev-tools/jdk-21.0.10/bin'


def cached(group, name, version=None):
    base = CACHE / group / name
    paths = sorted((base / version).glob('*/*.jar')) if version else sorted(base.glob('*/*/*.jar'))
    paths = [p for p in paths if not p.name.endswith(('-sources.jar', '-javadoc.jar'))]
    if not paths:
        raise SystemExit(f'Missing project-local dependency {group}:{name}:{version or "cached"}; no downloads')
    return paths[-1]


def main():
    compiler = cached('org.jetbrains.kotlin', 'kotlin-compiler-embeddable', '2.4.20')
    compiler_cp = [compiler]
    for name in ('kotlin-stdlib', 'kotlin-script-runtime', 'kotlin-reflect', 'kotlin-daemon-embeddable'):
        compiler_cp.append(cached('org.jetbrains.kotlin', name))
    compiler_cp += [cached('org.jetbrains.kotlinx', 'kotlinx-coroutines-core-jvm'), cached('org.jetbrains', 'annotations')]
    runtime = [cached('org.jetbrains.kotlin', 'kotlin-stdlib', '2.4.20'), cached('org.jetbrains', 'annotations')]
    dexkit = sorted((ROOT / '.dev-tools/gradle-user-home/caches/9.7.1/transforms').glob('*/transformed/dexkit-*-runtime.jar'))
    if not dexkit:
        raise SystemExit('Missing project-local DexKit runtime jar')
    runtime.append(dexkit[-1])
    java, javac = JDK / 'java.exe', JDK / 'javac.exe'
    subprocess.run([str(java), '-version'], check=True)
    production_root = ROOT / 'app/src/main/java/dev/own'
    kotlin = [production_root / p for p in (
        'dexkit/DexCacheIdentity.kt', 'dexkit/DexMethodCache.kt',
        'hooks/core/Feature.kt', 'hooks/core/FeatureManager.kt', 'hooks/core/DexInstallScheduler.kt',
        'hooks/core/HookRegistry.kt', 'hooks/api/model/WeChatVersionInfo.kt')]
    java_sources = [production_root / 'hooks/api/runtime/WeChatVersionApi.java',
                    production_root / 'hooks/api/core/WechatApiFeature.java',
                    ROOT / 'scripts/tests/storage/android/content/SharedPreferences.java']
    fixtures = runpy.run_path(str(FIXTURES / 'api_fixtures.py'))
    with tempfile.TemporaryDirectory(prefix='own-cache-isolation-') as temp:
        work = Path(temp)
        classes = work / 'classes'
        classes.mkdir()
        for suffix, content in fixtures['sources']().items():
            target = work / 'src' / suffix
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content, encoding='utf-8')
            java_sources.append(target)
        for suffix, content in fixtures['kotlin_sources']().items():
            target = work / 'src' / suffix
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content, encoding='utf-8')
            kotlin.append(target)
        kotlin += sorted(FIXTURES.glob('*.kt'))
        cp = os.pathsep.join(map(str, [classes] + runtime))
        subprocess.run([str(java), '-Xmx512m', '-cp', os.pathsep.join(map(str, compiler_cp)),
                        'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler', '-no-stdlib', '-no-reflect',
                        '-jvm-target', '17', '-classpath', cp, '-d', str(classes)]
                       + list(map(str, kotlin + java_sources)), check=True, timeout=90)
        subprocess.run([str(javac), '-encoding', 'UTF-8', '--release', '17', '-classpath', cp,
                        '-d', str(classes)] + list(map(str, java_sources)), check=True, timeout=90)
        command = [str(java), '-Xmx256m', '-Dfixture.classes=' + str(classes), '-cp', cp,
                   'cacheisolation.CacheIsolationContractKt']
        subprocess.run(command, check=True, timeout=45)
        snapshot = work / 'prefs.properties'
        subprocess.run(command + ['write', str(snapshot)], check=True, timeout=15)
        subprocess.run(command + ['read', str(snapshot)], check=True, timeout=15)
    print('PASS production-source JVM cache/isolation suite; no Gradle or device operations', flush=True)


if __name__ == '__main__':
    main()
