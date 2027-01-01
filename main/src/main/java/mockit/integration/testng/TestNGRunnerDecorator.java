/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.testng;

import static mockit.internal.util.StackTrace.filterStackTrace;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Method;

import mockit.Expectations;
import mockit.coverage.testRedundancy.TestCoverage;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.injection.PersistenceResources;
import mockit.internal.state.SavePoint;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.testng.IClassListener;
import org.testng.IExecutionListener;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestClass;
import org.testng.ITestNGMethod;
import org.testng.ITestResult;
import org.testng.TestException;
import org.testng.annotations.Test;

/**
 * Provides callbacks to be called by the TestNG 6.2+ test runner for each test execution. JMockit will then assert any
 * expectations recorded in {@link Expectations} subclasses during the test.
 * <p>
 * This class is not supposed to be accessed from user code; it will be automatically loaded at startup.
 */
public final class TestNGRunnerDecorator extends TestRunnerDecorator
        implements IInvokedMethodListener, IExecutionListener, IClassListener {
    /** The save point. */
    @Nullable
    private SavePoint savePoint;
    /** The session. */
    @Nullable
    private volatile TestSession session;
    /** The persistence run. */
    private PersistenceResources persistenceRun;
    /** The invoked. */
    private volatile boolean invoked;

    /**
     * Instantiates a new test ng runner decorator.
     */
    public TestNGRunnerDecorator() {
    }

    @Override
    public void onBeforeClass(@NonNull ITestClass testClass) {
        // A previous @Capturing Runnable can intercept TestNG's workers before their first beforeInvocation.
        try (TestSession ignored = TestSession.enterTestNG()) {
            TestRun.enterNoMockingZone();
            try {
                updateTestClassState(null, testClass.getRealClass());
                invoked = true;
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    @Override
    public void beforeInvocation(@NonNull IInvokedMethod invokedMethod, @NonNull ITestResult testResult) {
        TestSession active = session;
        if (active == null || !active.isOwner()) {
            session = TestSession.enterTestNG();
            invoked = true;
        }
        try {
            prepareInvocation(invokedMethod, testResult);
        } catch (RuntimeException | Error failure) {
            savePoint = null;
            shouldPrepareForNextTest = true;
            releaseSession();
            throw failure;
        }
    }

    /**
     * Prepare invocation.
     *
     * @param invokedMethod
     *            the invoked method
     * @param testResult
     *            the test result
     */
    private void prepareInvocation(IInvokedMethod invokedMethod, ITestResult testResult) {
        ITestNGMethod testNGMethod = testResult.getMethod();
        Class<?> testClass = testResult.getTestClass().getRealClass();

        TestRun.clearNoMockingZone();

        if (!invokedMethod.isTestMethod()) {
            beforeConfigurationMethod(testNGMethod, testClass);
            return;
        }

        Method method = testNGMethod.getConstructorOrMethod().getMethod();
        exportCurrentTestMethodIfApplicable(method);

        Object testInstance = testResult.getInstance();

        if (testInstance == null || testInstance.getClass() != testClass) {
            // Happens when TestNG is running a JUnit test class, for which "TestResult#getInstance()" erroneously
            // returns a
            // org.junit.runner.Description object.
            return;
        }

        TestRun.enterNoMockingZone();

        try {
            updateTestClassState(testInstance, testClass);
            TestRun.setRunningIndividualTest(testInstance);

            savePoint = new SavePoint();

            if (shouldPrepareForNextTest) {
                TestRun.prepareForNextTest();
                shouldPrepareForNextTest = false;
                clearTestedObjectsCreatedDuringSetup();
            }

            createInstancesForTestedFieldsFromBaseClasses(testInstance);
            createInstancesForTestedFields(testInstance);
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * Export current test method if applicable.
     *
     * @param testMethod
     *            the test method
     */
    private static void exportCurrentTestMethodIfApplicable(@Nullable Method testMethod) {
        TestCoverage testCoverage = TestCoverage.INSTANCE;

        if (testCoverage != null) {
            testCoverage.setCurrentTestMethod(testMethod);
        }
    }

    /**
     * Before configuration method.
     *
     * @param method
     *            the method
     * @param testClass
     *            the test class
     */
    private void beforeConfigurationMethod(@NonNull ITestNGMethod method, @NonNull Class<?> testClass) {
        TestRun.enterNoMockingZone();

        try {
            updateTestClassState(null, testClass);

            if (method.isBeforeMethodConfiguration()) {
                if (shouldPrepareForNextTest) {
                    discardTestLevelMockedTypes();
                    clearTestedObjectsCreatedDuringSetup();
                }

                Object testInstance = method.getInstance();
                updateTestClassState(testInstance, testClass);

                if (shouldPrepareForNextTest) {
                    prepareForNextTest();
                    shouldPrepareForNextTest = false;
                    createInstancesForTestedFieldsBeforeSetup(testInstance);
                }

                TestRun.setRunningIndividualTest(testInstance);
            } else if (method.isAfterClassConfiguration()) {
                TestRun.getExecutingTest().setRecordAndReplay(null);
                cleanUpMocksFromPreviousTest();
                TestRun.clearCurrentTestInstance();
            } else if (!method.isAfterMethodConfiguration() && !method.isBeforeClassConfiguration()) {
                TestRun.getExecutingTest().setRecordAndReplay(null);
                cleanUpMocksFromPreviousTestClass();
                TestRun.clearCurrentTestInstance();
                TestRun.setCurrentTestClass(null);
            }
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    @Override
    public void afterInvocation(@NonNull IInvokedMethod invokedMethod, @NonNull ITestResult testResult) {
        TestSession active = session;
        if (active == null || !active.isOwner()) {
            return;
        }
        try {
            finishInvocation(invokedMethod, testResult);
        } finally {
            if (endsSession(invokedMethod, testResult)) {
                releaseSession();
            }
        }
    }

    // Keep setup, the test body and teardown in the same session.
    /**
     * Ends session.
     *
     * @param invoked
     *            the invoked
     * @param result
     *            the result
     *
     * @return true, if successful
     */
    private static boolean endsSession(IInvokedMethod invoked, ITestResult result) {
        ITestNGMethod method = result.getMethod();
        if (method.isBeforeMethodConfiguration()) {
            return !result.isSuccess();
        }
        if (!invoked.isTestMethod() && !method.isAfterMethodConfiguration()) {
            return true;
        }
        ITestNGMethod[] teardown = method.getTestClass().getAfterTestMethods();
        return teardown.length == 0 || method.equals(teardown[teardown.length - 1]);
    }

    /**
     * Release session.
     */
    private void releaseSession() {
        TestSession active = session;
        if (active != null) {
            session = null;
            try (TestSession ignored = active) {
                finishPersistenceScope();
            }
        }
    }

    /**
     * Finish invocation.
     *
     * @param invokedMethod
     *            the invoked method
     * @param testResult
     *            the test result
     */
    private void finishInvocation(IInvokedMethod invokedMethod, ITestResult testResult) {
        if (!invokedMethod.isTestMethod()) {
            afterConfigurationMethod(testResult);
            return;
        }

        exportCurrentTestMethodIfApplicable(null);

        SavePoint testMethodSavePoint = savePoint;

        if (testMethodSavePoint == null) {
            return;
        }

        TestRun.enterNoMockingZone();
        shouldPrepareForNextTest = true;
        savePoint = null;

        Throwable thrownByTest = testResult.getThrowable();

        try {
            if (thrownByTest == null) {
                concludeTestExecutionWithNothingThrown(testMethodSavePoint, testResult);
            } else if (thrownByTest instanceof TestException) {
                concludeTestExecutionWithExpectedExceptionNotThrown(invokedMethod, testMethodSavePoint, testResult);
            } else if (testResult.isSuccess()) {
                concludeTestExecutionWithExpectedExceptionThrown(testMethodSavePoint, testResult, thrownByTest);
            } else {
                concludeTestExecutionWithUnexpectedExceptionThrown(testMethodSavePoint, thrownByTest);
            }
        } finally {
            TestRun.finishCurrentTestExecution();
            TestRun.clearCurrentTestInstance();
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * After configuration method.
     *
     * @param testResult
     *            the test result
     */
    private static void afterConfigurationMethod(@NonNull ITestResult testResult) {
        TestRun.enterNoMockingZone();

        try {
            ITestNGMethod method = testResult.getMethod();

            if (method.isAfterMethodConfiguration()) {
                Throwable thrownAfterTest = testResult.getThrowable();

                if (thrownAfterTest != null) {
                    filterStackTrace(thrownAfterTest);
                }
            }
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * Conclude test execution with nothing thrown.
     *
     * @param testMethodSavePoint
     *            the test method save point
     * @param testResult
     *            the test result
     */
    private static void concludeTestExecutionWithNothingThrown(@NonNull SavePoint testMethodSavePoint,
            @NonNull ITestResult testResult) {
        try {
            concludeTestMethodExecution(testMethodSavePoint, null, false);
        } catch (Throwable t) {
            filterStackTrace(t);
            testResult.setThrowable(t);
            testResult.setStatus(ITestResult.FAILURE);
        }
    }

    /**
     * Conclude test execution with expected exception not thrown.
     *
     * @param invokedMethod
     *            the invoked method
     * @param testMethodSavePoint
     *            the test method save point
     * @param testResult
     *            the test result
     */
    private static void concludeTestExecutionWithExpectedExceptionNotThrown(@NonNull IInvokedMethod invokedMethod,
            @NonNull SavePoint testMethodSavePoint, @NonNull ITestResult testResult) {
        try {
            concludeTestMethodExecution(testMethodSavePoint, null, false);
        } catch (Throwable t) {
            filterStackTrace(t);

            if (isExpectedException(invokedMethod, t)) {
                testResult.setThrowable(null);
                testResult.setStatus(ITestResult.SUCCESS);
            } else {
                filterStackTrace(testResult.getThrowable());
            }
        }
    }

    /**
     * Conclude test execution with expected exception thrown.
     *
     * @param testMethodSavePoint
     *            the test method save point
     * @param testResult
     *            the test result
     * @param thrownByTest
     *            the thrown by test
     */
    private static void concludeTestExecutionWithExpectedExceptionThrown(@NonNull SavePoint testMethodSavePoint,
            @NonNull ITestResult testResult, @NonNull Throwable thrownByTest) {
        filterStackTrace(thrownByTest);

        try {
            concludeTestMethodExecution(testMethodSavePoint, thrownByTest, true);
        } catch (Throwable t) {
            if (!sameInstance(t, thrownByTest)) {
                filterStackTrace(t);
                testResult.setThrowable(t);
                testResult.setStatus(ITestResult.FAILURE);
            }
        }
    }

    /**
     * Conclude test execution with unexpected exception thrown.
     *
     * @param testMethodSavePoint
     *            the test method save point
     * @param thrownByTest
     *            the thrown by test
     */
    private static void concludeTestExecutionWithUnexpectedExceptionThrown(@NonNull SavePoint testMethodSavePoint,
            @NonNull Throwable thrownByTest) {
        filterStackTrace(thrownByTest);

        try {
            concludeTestMethodExecution(testMethodSavePoint, thrownByTest, false);
        } catch (Throwable ignored) {
            // Preserve the original test failure.
        }
    }

    /**
     * Is expected exception.
     *
     * @param invokedMethod
     *            the invoked method
     * @param thrownByTest
     *            the thrown by test
     *
     * @return true, if successful
     */
    private static boolean isExpectedException(@NonNull IInvokedMethod invokedMethod, @NonNull Throwable thrownByTest) {
        Method testMethod = invokedMethod.getTestMethod().getConstructorOrMethod().getMethod();
        Class<?>[] expectedExceptions = testMethod.getAnnotation(Test.class).expectedExceptions();
        Class<? extends Throwable> thrownExceptionType = thrownByTest.getClass();

        for (Class<?> expectedException : expectedExceptions) {
            if (expectedException.isAssignableFrom(thrownExceptionType)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void onExecutionStart() {
        persistenceRun = PersistenceResources.openRun();
    }

    @Override
    public void onExecutionFinish() {
        try (PersistenceResources run = persistenceRun) {
            persistenceRun = null;
            cleanUpExecution();
        }
    }

    /**
     * Clean up execution.
     */
    private void cleanUpExecution() {
        // Platform discovery also starts empty TestNG executions. They own no state to clean up.
        if (!invoked) {
            return;
        }
        invoked = false;
        shouldPrepareForNextTest = true;
        // TestNG may omit a configuration callback when an invocation is skipped.
        releaseSession();
        try (TestSession ignored = TestSession.enter()) {
            finishExecution();
        }
    }

    /**
     * Finish execution.
     */
    private static void finishExecution() {
        TestRun.enterNoMockingZone();

        try {
            TestRunnerDecorator.cleanUpAllMocks();
        } finally {
            // Maven Surefire, somehow, runs these methods twice per test run.
            TestRun.clearNoMockingZone();
        }
    }
}
