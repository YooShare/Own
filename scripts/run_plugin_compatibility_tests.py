#!/usr/bin/env python3
"""Compile real class-name/reflection compatibility contracts offline; no native or plugin execution."""
from pathlib import Path
import os
import shlex
import subprocess
import tempfile
from run_notice_fix_tests import local_test_jar

ROOT = Path(__file__).resolve().parents[1]


def main():
    jars = [local_test_jar(None, 'JUNIT_JAR', 'junit', 'junit', '4.13.2'),
            local_test_jar(None, 'HAMCREST_JAR', 'org.hamcrest', 'hamcrest-core', '1.3')]
    sources = [ROOT / 'app/src/main/java/bshrs/PluginCompatibility.java',
               ROOT / 'app/src/test/java/bshrs/PluginCompatibilityTest.java']
    with tempfile.TemporaryDirectory(prefix='own-plugin-class-compat-') as temporary:
        classes = Path(temporary)
        launcher = classes / 'PluginClassCompatibilitySuite.java'
        launcher.write_text('''public final class PluginClassCompatibilitySuite {
 public static void main(String[] args) throws Exception {
  Class<?> type = Class.forName("bshrs.PluginCompatibilityTest");
  org.junit.runner.Result result = org.junit.runner.JUnitCore.runClasses(type);
  for (org.junit.runner.notification.Failure failure : result.getFailures())
   System.err.println(failure.getTrace());
  if (!result.wasSuccessful() || result.getRunCount() != 5 || result.getIgnoreCount() != 0
      || result.getAssumptionFailureCount() != 0) throw new AssertionError("Incomplete compatibility suite");
  System.out.println("Own plugin class compatibility PASS: ran=5; ignored=0; assumptions=0");
 }
}
''', encoding='utf-8')
        classpath = os.pathsep.join(map(str, [classes] + jars))
        subprocess.run(shlex.split(os.environ.get('JAVAC', 'javac')) +
                       ['-encoding', 'UTF-8', '--release', '17', '-cp', classpath, '-d', str(classes)] +
                       list(map(str, sources + [launcher])), check=True)
        subprocess.run(shlex.split(os.environ.get('JAVA', 'java')) +
                       ['-cp', classpath, 'PluginClassCompatibilitySuite'], check=True)


if __name__ == '__main__':
    main()
