/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration;

import static mockit.internal.reflection.ParameterReflection.getParameterCount;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.invocation.UnexpectedInvocation;
import mockit.internal.expectations.mocking.FieldTypeRedefinitions;
import mockit.internal.expectations.mocking.ParameterTypeRedefinitions;
import mockit.internal.expectations.mocking.TypeRedefinitions;
import mockit.internal.faking.FakeStates;
import mockit.internal.injection.InjectionProvider;
import mockit.internal.injection.TestedClassInstantiations;
import mockit.internal.injection.TestedParameters;
import mockit.internal.state.SavePoint;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;
import mockit.internal.util.ParameterNameExtractor;
import mockit.internal.util.StackTrace;
import mockit.internal.util.TestMethod;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Base class for "test runner decorators", which provide integration between JMockit and specific test runners from
 * JUnit and TestNG.
 */
public class TestRunnerDecorator {
    /** The save point for test class. */
    @Nullable
    private static SavePoint savePointForTestClass;
    /** The save point for test. */
    @Nullable
    private static SavePoint savePointForTest;

    /**
     * A "volatile boolean" is as good as a java.util.concurrent.atomic.AtomicBoolean here, since we only need the basic
     * get/set operations.
     */
    protected volatile boolean shouldPrepareForNextTest;

    /**
     * Instantiates a new test runner decorator.
     */
    protected TestRunnerDecorator() {
        shouldPrepareForNextTest = true;
    }

    /** Verify and restore only tests that actually used a dynamically selected helper. */
    public static void finishDeferredJUnitTest() {
        try (TestSession session = TestSession.finishDeferredTest()) {
            if (session == null) {
                return;
            }
            try {
                concludeTestMethodExecution(session.deferredPoint(), null, false);
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new AssertionError(failure);
            } finally {
                TestRun.finishCurrentTestExecution();
            }
        }
    }

    /**
     * Finish persistence scope.
     */
    public static void finishPersistenceScope() {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();
        if (testedClasses != null) {
            testedClasses.finishPersistenceScope();
        }
    }

    /**
     * Update test class state.
     *
     * @param target
     *            the target
     * @param testClass
     *            the test class
     */
    protected static void updateTestClassState(@Nullable Object target, @NonNull Class<?> testClass) {
        testClass = getActualTestClass(testClass);

        try {
            handleSwitchToNewTestClassIfApplicable(testClass);

            if (target != null) {
                handleMockFieldsForWholeTestClass(target);
            }
        } catch (RuntimeException | Error failure) {
            try {
                rollbackForTestClass();
            } catch (RuntimeException | Error restoration) {
                if (!sameInstance(failure, restoration)) {
                    failure.addSuppressed(restoration);
                }
            }
            StackTrace.filterStackTrace(failure);
            throw failure;
        }
    }

    /**
     * Get actual test class.
     *
     * @param testClass
     *            the test class
     *
     * @return the class
     */
    @NonNull
    private static Class<?> getActualTestClass(@NonNull Class<?> testClass) {
        return testClass.isSynthetic() ? testClass.getSuperclass() : testClass;
    }

    /**
     * Handle switch to new test class if applicable.
     *
     * @param testClass
     *            the test class
     */
    private static void handleSwitchToNewTestClassIfApplicable(@NonNull Class<?> testClass) {
        Class<?> currentTestClass = TestRun.getCurrentTestClass();

        if (testClass != currentTestClass) {
            if (currentTestClass == null) {
                savePointForTestClass = new SavePoint();
            } else if (!currentTestClass.isAssignableFrom(testClass)) {
                cleanUpMocksFromPreviousTestClass();
                savePointForTestClass = new SavePoint();
            }

            TestRun.setCurrentTestClass(testClass);
        }
    }

    /**
     * Clean up mocks from previous test class.
     */
    public static void cleanUpMocksFromPreviousTestClass() {
        cleanUpMocks(true);
    }

    /**
     * Clean up mocks from previous test.
     */
    protected static void cleanUpMocksFromPreviousTest() {
        cleanUpMocks(false);
    }

    /**
     * Clean up all mocks.
     */
    public static void cleanUpAllMocks() {
        try {
            cleanUpMocks(true);
            TestRun.getFakeClasses().discardStartupFakes();
        } finally {
            // A subsequent engine execution can start with the same class, but its save point is gone.
            TestRun.clearCurrentTestInstance();
            TestRun.setCurrentTestClass(null);
        }
    }

    /**
     * Clean up mocks.
     *
     * @param forTestClassAsWell
     *            the for test class as well
     */
    private static void cleanUpMocks(boolean forTestClassAsWell) {
        discardTestLevelMockedTypes();

        if (forTestClassAsWell) {
            rollbackForTestClass();
        }

        clearFieldTypeRedefinitions();
    }

    /**
     * Rollback for test class.
     */
    private static void rollbackForTestClass() {
        SavePoint savePoint = savePointForTestClass;

        if (savePoint != null) {
            savePoint.rollback();
            savePointForTestClass = null;
        }
    }

    /**
     * Clear field type redefinitions.
     */
    protected static void clearFieldTypeRedefinitions() {
        TypeRedefinitions fieldTypeRedefinitions = TestRun.getFieldTypeRedefinitions();

        if (fieldTypeRedefinitions != null) {
            fieldTypeRedefinitions.cleanUp();
            TestRun.setFieldTypeRedefinitions(null);
        }
        TypeRedefinitions.clearMockCaches();
    }

    /**
     * Prepare for next test.
     */
    protected static void prepareForNextTest() {
        if (savePointForTest == null) {
            savePointForTest = new SavePoint();
        }

        TestRun.prepareForNextTest();
    }

    /**
     * Discard test level mocked types.
     */
    protected static void discardTestLevelMockedTypes() {
        SavePoint savePoint = savePointForTest;

        if (savePoint != null) {
            savePoint.rollback();
            savePointForTest = null;
        }
    }

    /**
     * Handle mock fields for whole test class.
     *
     * @param target
     *            the target
     */
    protected static void handleMockFieldsForWholeTestClass(@NonNull Object target) {
        Class<?> testClass = getActualTestClass(target.getClass());
        FieldTypeRedefinitions fieldTypeRedefinitions = TestRun.getFieldTypeRedefinitions();

        if (fieldTypeRedefinitions == null) {
            ParameterNameExtractor.extractNames(testClass);

            fieldTypeRedefinitions = new FieldTypeRedefinitions(testClass);
            TestRun.setFieldTypeRedefinitions(fieldTypeRedefinitions);

            TestedClassInstantiations testedClassInstantiations = new TestedClassInstantiations();

            if (!testedClassInstantiations.findTestedAndInjectableMembers(testClass)) {
                testedClassInstantiations = null;
            }

            TestRun.setTestedClassInstantiations(testedClassInstantiations);
        }

        // noinspection ObjectEquality
        if (!sameInstance(target, TestRun.getCurrentTestInstance())) {
            fieldTypeRedefinitions.assignNewInstancesToMockFields(target);
        }
    }

    /**
     * Create instances for tested fields from base classes.
     *
     * @param testClassInstance
     *            the test class instance
     */
    protected static void createInstancesForTestedFieldsFromBaseClasses(@NonNull Object testClassInstance) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses != null) {
            TestRun.enterNoMockingZone();

            try {
                testedClasses.assignNewInstancesToTestedFieldsFromBaseClasses(testClassInstance);
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    /**
     * Create instances for tested fields before setup.
     *
     * @param testClassInstance
     *            the test class instance
     */
    protected static void createInstancesForTestedFieldsBeforeSetup(@NonNull Object testClassInstance) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses != null) {
            TestRun.enterNoMockingZone();

            try {
                testedClasses.assignNewInstancesToTestedFields(testClassInstance, true, List.of());
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    /**
     * Create instances for tested fields.
     *
     * @param testClassInstance
     *            the test class instance
     */
    protected static void createInstancesForTestedFields(@NonNull Object testClassInstance) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses != null) {
            List<InjectionProvider> injectableParameters = new ArrayList<>();
            for (ParameterTypeRedefinitions parameters : TestRun.getExecutingTest().getParameterRedefinitions()) {
                injectableParameters.addAll(parameters.getInjectableParameters());
            }

            TestRun.enterNoMockingZone();

            try {
                testedClasses.assignNewInstancesToTestedFields(testClassInstance, false, injectableParameters);
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    /**
     * Create instances for annotated parameters.
     *
     * @param testClassInstance
     *            the test class instance
     * @param testMethod
     *            the test method
     * @param parameterValues
     *            the parameter values
     *
     * @return the object[]
     */
    protected static Object @Nullable [] createInstancesForAnnotatedParameters(@NonNull Object testClassInstance,
            @NonNull Method testMethod, Object @Nullable [] parameterValues) {
        int numParameters = getParameterCount(testMethod);

        if (numParameters == 0) {
            return null;
        }

        if (parameterValues == null || parameterValues.length != numParameters) {
            // noinspection AssignmentToMethodParameter
            parameterValues = new Object[numParameters];
        }

        TestMethod methodInfo = new TestMethod(testMethod, parameterValues);

        TestRun.enterNoMockingZone();

        try {
            ParameterTypeRedefinitions redefinitions = new ParameterTypeRedefinitions(methodInfo, parameterValues);
            TestRun.getExecutingTest().addParameterRedefinitions(redefinitions);

            TestedParameters testedParameters = new TestedParameters(methodInfo);
            List<? extends InjectionProvider> injectableParameters = redefinitions.getInjectableParameters();
            testedParameters.createTestedParameters(testClassInstance, injectableParameters);
        } finally {
            TestRun.exitNoMockingZone();
        }

        return parameterValues;
    }

    /**
     * Conclude test method execution.
     *
     * @param savePoint
     *            the save point
     * @param thrownByTest
     *            the thrown by test
     * @param thrownAsExpected
     *            the thrown as expected
     *
     * @throws Throwable
     *             the throwable
     */
    @SuppressWarnings("Finally")
    protected static void concludeTestMethodExecution(@NonNull SavePoint savePoint, @Nullable Throwable thrownByTest,
            boolean thrownAsExpected) throws Throwable {
        TestRun.enterNoMockingZone();

        Error expectationsFailure;
        Throwable primary = thrownAsExpected ? null : thrownByTest;
        try {
            expectationsFailure = RecordAndReplayExecution.endCurrentReplayIfAny();
            if (primary == null) {
                primary = expectationsFailure;
            }
            FakeStates fakeStates = TestRun.getFakeStates();
            try {
                clearTestedObjectsIfAny();
                if (primary == null) {
                    fakeStates.verifyMissingInvocations();
                }
            } finally {
                fakeStates.resetExpectations();
            }
        } catch (RuntimeException | Error failure) {
            if (primary == null) {
                primary = failure;
            } else if (!sameInstance(failure, primary)) {
                primary.addSuppressed(failure);
            }
            throw primary;
        } finally {
            try {
                savePoint.rollback();
            } catch (RuntimeException | Error restoration) {
                if (primary == null) {
                    throw restoration;
                }
                if (!sameInstance(primary, restoration)) {
                    primary.addSuppressed(restoration);
                }
            } finally {
                TestRun.exitNoMockingZone();
            }
        }

        if (thrownByTest != null) {
            if (expectationsFailure == null || !thrownAsExpected || isUnexpectedOrMissingInvocation(thrownByTest)) {
                throw thrownByTest;
            }

            Throwable expectationsFailureCause = expectationsFailure.getCause();

            if (expectationsFailureCause != null) {
                expectationsFailureCause.initCause(thrownByTest);
            }
        }

        if (expectationsFailure != null) {
            throw expectationsFailure;
        }
    }

    /**
     * Clear tested objects if any.
     */
    protected static void clearTestedObjectsIfAny() {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses != null) {
            testedClasses.clearTestedObjects();
        }
    }

    /**
     * Clear tested objects created during setup.
     */
    protected static void clearTestedObjectsCreatedDuringSetup() {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses != null) {
            testedClasses.clearTestedObjectsCreatedDuringSetup();
        }
    }

    /**
     * Is unexpected or missing invocation.
     *
     * @param error
     *            the error
     *
     * @return true, if successful
     */
    private static boolean isUnexpectedOrMissingInvocation(@NonNull Throwable error) {
        Class<?> errorType = error.getClass();
        return errorType == UnexpectedInvocation.class || errorType == MissingInvocation.class;
    }
}
