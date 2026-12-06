#!/usr/bin/env python3
"""Offline tests of real product catalog, exact QBar policy and manifest process gate."""
from pathlib import Path
import os,subprocess,tempfile
ROOT=Path(__file__).resolve().parents[1]
from run_notice_fix_tests import local_test_jar

def main():
    jars=[local_test_jar(None,'JUNIT_JAR','junit','junit','4.13.2'),
          local_test_jar(None,'HAMCREST_JAR','org.hamcrest','hamcrest-core','1.3')]
    for jar in jars:
        if not jar.is_file(): raise SystemExit('Missing local test jar: '+str(jar))
    sources=[
      'app/src/main/java/dev/own/product/FeatureCatalog.java',
      'app/src/main/java/dev/own/scan/ScanSourcePolicy.java',
      'app/src/main/java/dev/own/OwnHostScope.java',
      'app/src/test/java/dev/own/ProductContractTest.java',
      'app/src/test/java/dev/own/OwnHostScopeTest.java']
    with tempfile.TemporaryDirectory(prefix='wxenh-product-') as d:
        cp=os.pathsep.join(map(str,[Path(d)]+jars))
        subprocess.run(['javac','-encoding','UTF-8','-cp',cp,'-d',d]+[str(ROOT/p) for p in sources],check=True)
        subprocess.run(['java','-cp',cp,'org.junit.runner.JUnitCore','dev.own.ProductContractTest','dev.own.OwnHostScopeTest'],check=True)

if __name__=='__main__': main()
