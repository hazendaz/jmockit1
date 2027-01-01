/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit3;

import mockit.Invocation;
import mockit.JUnitScope;
import mockit.Mock;
import mockit.MockUp;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.faking.FakeInvocation;
import mockit.internal.state.TestSession;

import junit.extensions.TestSetup;
import junit.framework.Protectable;
import junit.framework.Test;
import junit.framework.TestResult;

/** Covers TestCase.runBare and TestSetup inside JUnit 3's own failure handling. */
public final class FakeTestResult extends MockUp<TestResult> {
    /** Installed by the startup agent when JUnit 3 is available. */
    public FakeTestResult() {
    }

    /**
     * Keep verification inside the protected action so JUnit records it against the test.
     *
     * @param invocation
     *            original call
     * @param test
     *            owning test or decorator
     * @param action
     *            setup, execution and teardown
     */
    @Mock
    public static void runProtected(Invocation invocation, Test test, Protectable action) {
        TestResult result = invocation.getInvokedInstance();
        ((FakeInvocation) invocation).prepareToProceedFromNonRecursiveMock();
        result.runProtected(test, () -> {
            if (test instanceof TestSetup) {
                try (JUnitScope ignored = JUnitScope.open(test.getClass())) {
                    action.protect();
                }
            } else {
                TestSession.deferJUnitTest();
                try (AutoCloseable ignored = TestRunnerDecorator::finishDeferredJUnitTest) {
                    action.protect();
                }
            }
        });
    }
}
