#!/usr/bin/env python3
"""Compile production OwnIdentity and HLog; use only a recording XposedBridge boundary."""
from pathlib import Path
import os, shlex, subprocess, tempfile

ROOT = Path(__file__).resolve().parents[1]
BRIDGE = '''package dev.own.compat.xposed;
public final class XposedBridge {
    public static Throwable last;
    public static void log(Throwable value) { last = value; }
}
'''
SUITE = '''package fixtures;
import dev.own.product.OwnIdentity;
import dev.own.utils.HLog;
import dev.own.compat.xposed.XposedBridge;
public final class OwnIdentitySuite {
    private static int count;
    private static void check(boolean condition) {
        count++;
        if (!condition) throw new AssertionError("Own identity contract #" + count);
    }
    public static void main(String[] args) {
        check("Own".equals(OwnIdentity.NAME));
        check(OwnIdentity.diagnosticMessage(null) == null);
        check("".equals(OwnIdentity.diagnosticMessage("")));
        check("[Own:Test] message".equals(OwnIdentity.diagnosticMessage("[Own:Test] message")));
        check("[Own:Test] message".equals(OwnIdentity.diagnosticMessage("[Wx-enh:Test] message")));
        String next = "[Own:Test] message";
        check(OwnIdentity.diagnosticMessage(next) == next);
        String data = "data dev.own.wx8078 Own8078/ [Own:literal]";
        check(OwnIdentity.diagnosticMessage(data) == data);
        String source = "[Other:Test]";
        check(OwnIdentity.diagnosticMessage(source) == source);
        HLog.e("[Own:Old] details");
        check("[Own:Old] details".equals(XposedBridge.last.getMessage()));
        RuntimeException cause = new RuntimeException("original cause");
        HLog.e("[Own:Old] details", cause);
        check(XposedBridge.last.getCause() == cause);
        check("[Own:Old] details".equals(XposedBridge.last.getMessage()));
        HLog.e("[Wx-enh:UI] details", null);
        check("[Own:UI] details".equals(XposedBridge.last.getMessage()));
        HLog.e(data, cause);
        check(XposedBridge.last.getMessage() == data && XposedBridge.last.getCause() == cause);
        HLog.e(null);
        check(XposedBridge.last.getMessage() == null);
        if (count != 14) throw new AssertionError("contract count changed: " + count);
        System.out.println("Own identity contracts PASS: " + count + " assertions; production identity/logger; host absent");
    }
}
'''

def main():
    with tempfile.TemporaryDirectory(prefix='own-identity-') as temp:
        root = Path(temp)
        bridge = root/'dev/own/compat/xposed/XposedBridge.java'
        suite = root/'fixtures/OwnIdentitySuite.java'
        bridge.parent.mkdir(parents=True); suite.parent.mkdir(parents=True)
        bridge.write_text(BRIDGE); suite.write_text(SUITE)
        classes = root/'classes'; classes.mkdir()
        javac = shlex.split(os.environ.get('JAVAC', 'javac'))
        java = shlex.split(os.environ.get('JAVA', 'java'))
        subprocess.run(javac+['-encoding', 'UTF-8', '--release', '17', '-d', str(classes),
            str(ROOT/'app/src/main/java/dev/own/product/OwnIdentity.java'),
            str(ROOT/'app/src/main/java/dev/own/utils/HLog.java'),str(bridge),str(suite)], check=True)
        subprocess.run(java+['-cp',str(classes),'fixtures.OwnIdentitySuite'],check=True)

if __name__ == '__main__': main()
