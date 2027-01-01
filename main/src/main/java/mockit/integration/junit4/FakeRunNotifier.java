/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Set;
import java.util.WeakHashMap;

import mockit.Invocation;
import mockit.Mock;
import mockit.MockUp;
import mockit.coverage.testRedundancy.JUnitListener;
import mockit.coverage.testRedundancy.TestCoverage;
import mockit.integration.JUnitTestClass;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.faking.FakeInvocation;
import mockit.internal.injection.PersistenceResources;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;

import org.jspecify.annotations.NonNull;
import org.junit.runner.Description;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;
import org.junit.runner.notification.RunNotifier;

/**
 * Startup fake which works in conjunction with {@link JUnit4TestRunnerDecorator} to provide JUnit 4.5+ integration.
 * <p>
 * This class is not supposed to be accessed from user code. JMockit will automatically load it at startup.
 */
public final class FakeRunNotifier extends MockUp<RunNotifier> {
    /** The active. */
    private static final Set<RunNotifier> ACTIVE = Collections
            .synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** The tests. */
    private static final ThreadLocal<Deque<TestSession>> TESTS = ThreadLocal.withInitial(ArrayDeque::new);

    /**
     * Instantiates a new fake run notifier.
     */
    public FakeRunNotifier() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Start tracking before class rules and class setup run.
     *
     * @param invocation
     *            intercepted suite notification
     * @param description
     *            suite about to run
     */
    @Mock
    public static void fireTestSuiteStarted(Invocation invocation, Description description) {
        if (!JUnitTestClass.usesJMockit(description.getTestClass())) {
            TestSession.deferJUnitClass(description.getTestClass());
        }
        prepareToProceed(invocation);
        RunNotifier notifier = invocation.getInvokedInstance();
        notifier.fireTestSuiteStarted(description);
    }

    /**
     * Restore class fakes after user teardown, even if setup failed.
     *
     * @param invocation
     *            intercepted suite notification
     * @param description
     *            completed suite
     */
    @Mock
    public static void fireTestSuiteFinished(Invocation invocation, Description description) {
        RunNotifier notifier = invocation.getInvokedInstance();
        if (!JUnitTestClass.usesJMockit(description.getTestClass())) {
            finishDeferred(notifier, description);
        }
        prepareToProceed(invocation);
        notifier.fireTestSuiteFinished(description);
    }

    /**
     * Attribute verification failures to the correct test or suite.
     *
     * @param notifier
     *            active runner
     * @param description
     *            completed test or suite
     */
    private static void finishDeferred(RunNotifier notifier, Description description) {
        try {
            TestRunnerDecorator.finishDeferredJUnitTest();
        } catch (RuntimeException | Error failure) {
            notifier.fireTestFailure(new Failure(description, failure));
        }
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

        if (hasParticipatingTests(description)) {
            ACTIVE.add(it);
            openPersistenceRun(it);
        }

        TestCoverage testCoverage = TestCoverage.INSTANCE;
        if (testCoverage != null) {
            it.addListener(new JUnitListener(testCoverage));
        }

        prepareToProceed(invocation);
        it.fireTestRunStarted(description);
    }

    /**
     * Has participating tests.
     *
     * @param description
     *            the description
     *
     * @return true, if successful
     */
    private static boolean hasParticipatingTests(Description description) {
        if (description.isTest()) {
            return !isLegacyTest(description) && JUnitTestClass.usesJMockit(description.getTestClass());
        }
        for (Description child : description.getChildren()) {
            if (hasParticipatingTests(child)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Open persistence run.
     *
     * @param it
     *            the it
     */
    private static void openPersistenceRun(RunNotifier it) {
        PersistenceResources run = PersistenceResources.openRun();
        it.addListener(new RunListener() {
            @Override
            public void testRunFinished(Result result) {
                it.removeListener(this);
                run.close();
            }
        });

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
     * Let TestResult own the method when the JUnit 3 adapter forwards notifications.
     *
     * @param description
     *            test reported by JUnit
     *
     * @return whether JUnit 3 handles execution
     */
    private static boolean isLegacyTest(Description description) {
        Class<?> type = description.getTestClass();
        return type != null && junit.framework.TestCase.class.isAssignableFrom(type)
                && !type.isAnnotationPresent(org.junit.runner.RunWith.class);
    }

    /**
     * Fire test started.
     *
     * @param invocation
     *            the invocation
     * @param description
     *            the description
     */
    @SuppressWarnings("LockOnNonEnclosingClassLiteral")
    @Mock
    public static void fireTestStarted(Invocation invocation, Description description) {
        RunNotifier notifier = invocation.getInvokedInstance();
        boolean legacy = isLegacyTest(description);
        if (legacy || !JUnitTestClass.usesJMockit(description.getTestClass())) {
            if (ACTIVE.contains(notifier)) {
                // A parallel plain test must never roll back another thread's mocks.
                synchronized (TestSession.class) {
                    if (!TestSession.isActive() && TestRun.getCurrentTestClass() != null) {
                        TestRunnerDecorator.cleanUpMocksFromPreviousTestClass();
                        TestRun.clearCurrentTestInstance();
                        TestRun.setCurrentTestClass(null);
                    }
                }
            }
            if (!legacy) {
                TestSession.deferJUnitTest();
            }
            prepareToProceed(invocation);
            notifier.fireTestStarted(description);
            return;
        }
        TestSession session = TestSession.enterJUnitTest();
        ACTIVE.add(notifier);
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
        boolean legacy = isLegacyTest(description);
        boolean participates = !legacy && JUnitTestClass.usesJMockit(description.getTestClass());
        try {
            RunNotifier it = invocation.getInvokedInstance();
            assert it != null;
            if (!legacy && !participates) {
                finishDeferred(it, description);
            }
            prepareToProceed(invocation);
            it.fireTestFinished(description);
        } finally {
            if (participates) {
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
        RunNotifier notifier = invocation.getInvokedInstance();
        if (!ACTIVE.remove(notifier)) {
            prepareToProceed(invocation);
            notifier.fireTestRunFinished(result);
            return;
        }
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
