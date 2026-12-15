/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.expectations.mocking.FieldTypeRedefinitions;
import mockit.internal.expectations.state.ExecutingTest;
import mockit.internal.faking.FakeClasses;
import mockit.internal.faking.FakeStates;
import mockit.internal.injection.TestedClassInstantiations;
import mockit.internal.util.StackTrace;

/**
 * A singleton which stores several data structures which in turn hold global state for individual test methods, test
 * classes, and for the test run as a whole.
 */
public final class TestRun {
    /** The instance. */
    private static final TestRun INSTANCE = new TestRun();

    /**
     * Instantiates a new test run.
     */
    private TestRun() {
    }

    // Fields with global state
    // ////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /** The no mocking count. */
    private static final ThreadLocal<Integer> noMockingCount = new ThreadLocal<>() {
        @Override
        protected Integer initialValue() {
            return 0;
        }

        @Override
        public void set(Integer valueToAdd) {
            super.set(get() + valueToAdd);
        }
    };

    // Used only by the Coverage tool:
    /** The test id. */
    private int testId;

    /** The current test class. */
    @Nullable
    private Class<?> currentTestClass;
    /** The current test instance. */
    @Nullable
    private Object currentTestInstance;
    /** The field type redefinitions. */
    @Nullable
    private FieldTypeRedefinitions fieldTypeRedefinitions;
    /** The tested class instantiations. */
    @Nullable
    private TestedClassInstantiations testedClassInstantiations;

    /** The mock fixture. */
    @NonNull
    private final MockFixture mockFixture = new MockFixture();

    /** The executing test. */
    @NonNull
    private final ExecutingTest executingTest = new ExecutingTest();
    /** The fake classes. */
    @NonNull
    private final FakeClasses fakeClasses = new FakeClasses();

    // Static "getters" for global state
    // ///////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Checks if is inside no mocking zone.
     *
     * @return true, if successful
     */
    public static boolean isInsideNoMockingZone() {
        return noMockingCount.get() > 0;
    }

    /**
     * Gets the current test class.
     *
     * @return the current test class
     */
    @Nullable
    public static Class<?> getCurrentTestClass() {
        return INSTANCE.currentTestClass;
    }

    /**
     * Gets the current test instance.
     *
     * @return the current test instance
     */
    @Nullable
    public static Object getCurrentTestInstance() {
        return INSTANCE.currentTestInstance;
    }

    /**
     * Gets the test id.
     *
     * @return the test id
     */
    public static int getTestId() {
        return INSTANCE.testId;
    }

    /**
     * Gets the field type redefinitions.
     *
     * @return the field type redefinitions
     */
    @Nullable
    public static FieldTypeRedefinitions getFieldTypeRedefinitions() {
        return INSTANCE.fieldTypeRedefinitions;
    }

    /**
     * Gets the tested class instantiations.
     *
     * @return the tested class instantiations
     */
    @Nullable
    public static TestedClassInstantiations getTestedClassInstantiations() {
        return INSTANCE.testedClassInstantiations;
    }

    /**
     * Mock fixture.
     *
     * @return the mock fixture
     */
    @NonNull
    public static MockFixture mockFixture() {
        return INSTANCE.mockFixture;
    }

    /**
     * Gets the executing test.
     *
     * @return the executing test
     */
    @NonNull
    public static ExecutingTest getExecutingTest() {
        return INSTANCE.executingTest;
    }

    /**
     * Gets the record and replay for running test.
     *
     * @return the record and replay for running test
     */
    @Nullable
    public static RecordAndReplayExecution getRecordAndReplayForRunningTest() {
        return INSTANCE.executingTest.getCurrentRecordAndReplay();
    }

    /**
     * Gets the or create record and replay for running test.
     *
     * @return the or create record and replay for running test
     */
    @NonNull
    public static RecordAndReplayExecution getOrCreateRecordAndReplayForRunningTest() {
        return INSTANCE.executingTest.getOrCreateRecordAndReplay();
    }

    /**
     * Gets the record and replay for verifications.
     *
     * @return the record and replay for verifications
     */
    @NonNull
    public static RecordAndReplayExecution getRecordAndReplayForVerifications() {
        return INSTANCE.executingTest.getRecordAndReplayForVerifications();
    }

    /**
     * Gets the fake classes.
     *
     * @return the fake classes
     */
    @NonNull
    public static FakeClasses getFakeClasses() {
        return INSTANCE.fakeClasses;
    }

    /**
     * Gets the fake states.
     *
     * @return the fake states
     */
    @NonNull
    public static FakeStates getFakeStates() {
        return INSTANCE.fakeClasses.fakeStates;
    }

    // Static "mutators" for global state
    // //////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Sets the current test class.
     *
     * @param testClass
     *            the test class
     */
    public static void setCurrentTestClass(@Nullable Class<?> testClass) {
        INSTANCE.currentTestClass = testClass;
    }

    /**
     * Prepare for next test.
     */
    public static void prepareForNextTest() {
        INSTANCE.testId++;
        INSTANCE.executingTest.setRecordAndReplay(null);
    }

    /**
     * Enter no mocking zone.
     */
    public static void enterNoMockingZone() {
        noMockingCount.set(1);
    }

    /**
     * Exit no mocking zone.
     */
    public static void exitNoMockingZone() {
        noMockingCount.set(-1);
    }

    /**
     * Clear no mocking zone.
     */
    public static void clearNoMockingZone() {
        noMockingCount.remove();
    }

    /**
     * Clear current test instance.
     */
    public static void clearCurrentTestInstance() {
        INSTANCE.currentTestInstance = null;
    }

    /**
     * Sets the running individual test.
     *
     * @param testInstance
     *            the test instance
     */
    public static void setRunningIndividualTest(@NonNull Object testInstance) {
        INSTANCE.currentTestInstance = testInstance;
    }

    /**
     * Sets the field type redefinitions.
     *
     * @param redefinitions
     *            the redefinitions
     */
    public static void setFieldTypeRedefinitions(@Nullable FieldTypeRedefinitions redefinitions) {
        INSTANCE.fieldTypeRedefinitions = redefinitions;
    }

    /**
     * Sets the tested class instantiations.
     *
     * @param testedClassInstantiations
     *            the tested class instantiations
     */
    public static void setTestedClassInstantiations(@Nullable TestedClassInstantiations testedClassInstantiations) {
        INSTANCE.testedClassInstantiations = testedClassInstantiations;
    }

    /**
     * Finish current test execution.
     */
    public static void finishCurrentTestExecution() {
        INSTANCE.executingTest.finishExecution();
    }

    // Methods to be called only from generated bytecode or from the ClassLoadingBridge
    // ////////////////////////////////////////////////////

    /**
     * Update fake state.
     *
     * @param fakeClassDesc
     *            the fake class desc
     * @param mockedInstance
     *            the mocked instance
     * @param fakeStateIndex
     *            the fake state index
     *
     * @return true, if successful
     */
    @SuppressWarnings({ "StaticMethodOnlyUsedInOneClass", "SimplifiableIfStatement" })
    public static boolean updateFakeState(@NonNull String fakeClassDesc, @Nullable Object mockedInstance,
            int fakeStateIndex) {
        Object fake = getFake(fakeClassDesc, mockedInstance);

        if (fake == null) {
            return false;
        }

        if (fakeStateIndex < 0) {
            return true;
        }

        return getFakeStates().updateFakeState(fake, fakeStateIndex);
    }

    /**
     * Get fake.
     *
     * @param fakeClassDesc
     *            the fake class desc
     * @param mockedInstance
     *            the mocked instance
     *
     * @return the object
     */
    @Nullable
    public static Object getFake(@NonNull String fakeClassDesc, @Nullable Object mockedInstance) {
        return INSTANCE.fakeClasses.getFake(fakeClassDesc, mockedInstance);
    }

    // Other methods ///////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Ensure that class is initialized.
     *
     * @param aClass
     *            the a class
     */
    public static void ensureThatClassIsInitialized(@NonNull Class<?> aClass) {
        boolean previousFlag = INSTANCE.executingTest.setShouldIgnoreMockingCallbacks(true);

        try {
            Class.forName(aClass.getName(), true, aClass.getClassLoader());
        } catch (ClassNotFoundException ignore) {
        } catch (LinkageError e) {
            StackTrace.filterStackTrace(e);
            e.printStackTrace();
        } finally {
            INSTANCE.executingTest.setShouldIgnoreMockingCallbacks(previousFlag);
        }
    }

    /**
     * Determines whether the current thread is executing inside a test method or inside an assertThrows() call.
     *
     * @return {@code true} if so; {@code false} otherwise
     */
    public static boolean isInsideTestMethodOrAssertThrows() {
        // 1. No options passed to getInstance() (Fastest)
        // 2. Uses stream().anyMatch() to stop searching as soon as the frame is found (Short-circuiting)
        return StackWalker.getInstance()
                .walk(stream -> stream.anyMatch(frame -> "org.junit.jupiter.api.Assertions".equals(frame.getClassName())
                        && "assertThrows".equals(frame.getMethodName())));
    }

}
