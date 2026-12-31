/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.Deque;

import mockit.Invocation;
import mockit.Mock;
import mockit.MockUp;
import mockit.coverage.testRedundancy.JUnitListener;
import mockit.coverage.testRedundancy.TestCoverage;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.faking.FakeInvocation;
import mockit.internal.injection.PersistenceResources;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;

import org.junit.runner.Description;
import org.junit.runner.Result;
import org.junit.runner.notification.RunListener;
import org.junit.runner.notification.RunNotifier;

/**
 * Startup fake which works in conjunction with {@link JUnit4TestRunnerDecorator} to provide JUnit 4.5+ integration.
 * <p>
 * This class is not supposed to be accessed from user code. JMockit will automatically load it at startup.
 */
public final class FakeRunNotifier extends MockUp<RunNotifier> {
    /** The tests. */
    private static final ThreadLocal<Deque<TestSession>> TESTS = ThreadLocal.withInitial(ArrayDeque::new);

    /**
     * Instantiates a new fake run notifier.
     */
    public FakeRunNotifier() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Fire test run started.
     *
     * @param invocation
     *            the invocation
     * @param description
     *            the description
     */
    @Mock
    public static void fireTestRunStarted(Invocation invocation, Description description) {
        RunNotifier it = invocation.getInvokedInstance();
        assert it != null;

        PersistenceResources run = PersistenceResources.openRun();
        it.addListener(new RunListener() {
            @Override
            public void testRunFinished(Result result) {
                it.removeListener(this);
                run.close();
            }
        });

        TestCoverage testCoverage = TestCoverage.INSTANCE;

        if (testCoverage != null) {
            it.addListener(new JUnitListener(testCoverage));
        }

        prepareToProceed(invocation);
        it.fireTestRunStarted(description);
    }

    /**
     * Prepare to proceed.
     *
     * @param invocation
     *            the invocation
     */
    private static void prepareToProceed(@NonNull Invocation invocation) {
        ((FakeInvocation) invocation).prepareToProceedFromNonRecursiveMock();
    }

    /**
     * Fire test started.
     *
     * @param invocation
     *            the invocation
     * @param description
     *            the description
     */
    @Mock
    public static void fireTestStarted(Invocation invocation, Description description) {
        TestSession session = TestSession.enterJUnitTest();
        try {
            startTest(invocation, description);
            TESTS.get().push(session);
        } catch (RuntimeException | Error e) {
            session.close();
            throw e;
        }
    }

    /**
     * Start test.
     *
     * @param invocation
     *            the invocation
     * @param description
     *            the description
     */
    private static void startTest(Invocation invocation, Description description) {
        Class<?> currentTestClass = TestRun.getCurrentTestClass();

        if (currentTestClass != null) {
            Class<?> newTestClass = description.getTestClass();

            if (newTestClass == null || !currentTestClass.isAssignableFrom(newTestClass)) {
                TestRunnerDecorator.cleanUpMocksFromPreviousTestClass();
            }
        }

        prepareToProceed(invocation);

        RunNotifier it = invocation.getInvokedInstance();
        assert it != null;
        it.fireTestStarted(description);
    }

    /**
     * Fire test finished.
     *
     * @param invocation
     *            the invocation
     * @param description
     *            the description
     */
    @Mock
    public static void fireTestFinished(Invocation invocation, Description description) {
        try {
            prepareToProceed(invocation);
            RunNotifier it = invocation.getInvokedInstance();
            assert it != null;
            it.fireTestFinished(description);
        } finally {
            Deque<TestSession> tests = TESTS.get();
            if (!tests.isEmpty()) {
                try (TestSession ignored = tests.pop()) {
                    TestRunnerDecorator.finishPersistenceScope();
                }
            }
            if (tests.isEmpty()) {
                TESTS.remove();
            }
        }
    }

    /**
     * Fire test run finished.
     *
     * @param invocation
     *            the invocation
     * @param result
     *            the result
     */
    @Mock
    public static void fireTestRunFinished(Invocation invocation, Result result) {
        try (TestSession ignored = TestSession.enter()) {
            finishRun(invocation, result);
        }
    }

    /**
     * Finish run.
     *
     * @param invocation
     *            the invocation
     * @param result
     *            the result
     */
    private static void finishRun(Invocation invocation, Result result) {
        TestRun.enterNoMockingZone();
        try {
            TestRunnerDecorator.cleanUpAllMocks();

            prepareToProceed(invocation);

            RunNotifier it = invocation.getInvokedInstance();
            assert it != null;
            it.fireTestRunFinished(result);
        } finally {
            TestRun.exitNoMockingZone();
        }
    }
}
