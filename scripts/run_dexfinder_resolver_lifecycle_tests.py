#!/usr/bin/env python3
"""Compile verbatim DexFinder resolver lifecycle methods against small JVM fixtures (no Gradle)."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
JDK = ROOT / '.dev-tools/jdk-21.0.10/bin'
PROD = ROOT / 'app/src/main/java/dev/own/dexkit/DexFinder.java'
FIX = ROOT / 'scripts/tests/dexfinder_resolver'


def extract_method(source, signature):
    start = source.index(signature)
    brace = source.index('{', start)
    depth = 0
    quote = None
    escaped = False
    i = brace
    while i < len(source):
        ch = source[i]
        if quote:
            if escaped:
                escaped = False
            elif ch == '\\':
                escaped = True
            elif ch == quote:
                quote = None
        elif ch in ('"', "'"):
            quote = ch
        elif ch == '{':
            depth += 1
        elif ch == '}':
            depth -= 1
            if depth == 0:
                return source[start:i + 1]
        i += 1
    raise ValueError('Unclosed method: ' + signature)


def put(root, name, content):
    path = root / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding='utf-8')
    return path


def main():
    source = PROD.read_text(encoding='utf-8')
    methods = '\n\n'.join(extract_method(source, signature) for signature in (
        'private synchronized boolean runResolver(',
        'private synchronized void recordResolverFailure(',
        'public synchronized boolean hasResolverFailure(',
        'private void recordActiveResolverFailure(',
        'private synchronized boolean skipCapability('))
    template = (FIX / 'ResolverLifecycleFixture.java.in').read_text(encoding='utf-8')
    wrapper = put
    with tempfile.TemporaryDirectory(prefix='own-dexfinder-resolver-') as directory:
        out = Path(directory)
        fixture = wrapper(out, 'fixture/ResolverLifecycleFixture.java',
                          template.replace('/*EXTRACTED_METHODS*/', methods))
        files = [
            fixture,
            wrapper(out, 'android/os/Looper.java', '''package android.os; public final class Looper {
                public static volatile boolean main; private static final Looper MAIN=new Looper();
                public static Looper myLooper(){return main?MAIN:null;} public static Looper getMainLooper(){return MAIN;}}
            '''),
            wrapper(out, 'dev/own/utils/HLog.java', '''package dev.own.utils; public final class HLog {
                public static void e(String message,Throwable error) {}}
            '''),
            wrapper(out, 'fixture/ResolverLifecycleFixtureTest.java',
                (FIX / 'ResolverLifecycleFixtureTest.java').read_text(encoding='utf-8')),
        ]
        # Java requires the public scheduler's source filename to match its type.
        scheduler = put(out, 'dev/own/hooks/core/DexInstallScheduler.java',
                        (FIX / 'scheduler_stub.java').read_text(encoding='utf-8'))
        files.append(scheduler)
        classes = out / 'classes'
        classes.mkdir()
        subprocess.run([str(JDK / 'javac.exe'), '-encoding', 'UTF-8', '--release', '17', '-d', str(classes)]
                       + list(map(str, files)), check=True, timeout=30)
        subprocess.run([str(JDK / 'java.exe'), '-cp', str(classes), 'fixture.ResolverLifecycleFixtureTest'],
                       check=True, timeout=15)
    print('PASS: extracted production runResolver/recordResolverFailure/skipCapability methods', flush=True)


if __name__ == '__main__':
    main()
