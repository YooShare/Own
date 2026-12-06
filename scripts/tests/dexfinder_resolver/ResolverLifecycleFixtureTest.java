package fixture;

import android.os.Looper;
import dev.own.hooks.core.DexInstallScheduler;

public final class ResolverLifecycleFixtureTest {
    private static int assertions;
    private static void check(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        DexInstallScheduler.reset();
        Looper.main = false;
        ResolverLifecycleFixture direct = new ResolverLifecycleFixture();
        check(direct.markReadyBAfterFailure(), "A failure must not block sibling B");
        check(direct.hasResolverFailure("A"), "A failure is recorded without aborting sibling B");

        DexInstallScheduler.reset();
        Looper.main = true;
        ResolverLifecycleFixture retry = new ResolverLifecycleFixture();
        DexInstallScheduler.failFirst = true;
        check(retry.requestA(), "main thread schedules worker instead of scanning");
        check(retry.scansA() == 0, "main thread does not scan");
        Looper.main = false;
        DexInstallScheduler.runNext("capability:A");
        check(retry.scansA() == 1, "first transient attempt ran");
        check(!DexInstallScheduler.isNoMatch("capability:A"), "transient failure is not permanent no-match");
        check(!retry.hasAttempted("A"), "transient failure clears attempted marker");
        DexInstallScheduler.runNext("capability:A");
        check(retry.scansA() == 2 && retry.isReadyA(), "transient failure gets a bounded retry");
        check(!DexInstallScheduler.isNoMatch("capability:A"), "successful retry is not no-match");

        DexInstallScheduler.reset();
        Looper.main = true;
        ResolverLifecycleFixture empty = new ResolverLifecycleFixture();
        check(empty.requestEmpty(), "empty scan schedules worker");
        Looper.main = false;
        DexInstallScheduler.runNext("capability:empty");
        check(empty.scansEmpty() == 1, "empty scan executed once");
        check(DexInstallScheduler.isNoMatch("capability:empty"), "completed zero match is terminal");
        Looper.main = true;
        empty.requestEmpty();
        Looper.main = false;
        DexInstallScheduler.runNext("capability:empty");
        check(empty.scansEmpty() == 1, "terminal no-match never repeats query");
        System.out.println("DexFinder extracted resolver lifecycle PASS assertions=" + assertions);
    }
}
