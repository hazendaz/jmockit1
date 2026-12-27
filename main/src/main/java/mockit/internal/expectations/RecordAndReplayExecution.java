/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.util.Utilities.NO_ARGS;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import mockit.Expectations;
import mockit.internal.expectations.invocation.ExpectedInvocation;
import mockit.internal.expectations.mocking.CaptureOfNewInstances;
import mockit.internal.expectations.mocking.FieldTypeRedefinitions;
import mockit.internal.expectations.mocking.PartialMocking;
import mockit.internal.expectations.mocking.TypeRedefinitions;
import mockit.internal.expectations.state.ExecutingTest;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;
import mockit.internal.util.ClassNaming;
import mockit.internal.util.DefaultValues;
import mockit.internal.util.ObjectMethods;

/**
 * The Class RecordAndReplayExecution.
 */
public final class RecordAndReplayExecution {
    /** The record or replay lock. */
    public static final ReentrantLock RECORD_OR_REPLAY_LOCK = new ReentrantLock();
    /** The test only phase lock. */
    public static final ReentrantLock TEST_ONLY_PHASE_LOCK = new ReentrantLock();

    /** The partial mocking. */
    @Nullable
    private final PartialMocking partialMocking;
    /** The execution state. */
    @NonNull
    private final PhasedExecutionState executionState;
    /** The failure state. */
    @NonNull
    private final FailureState failureState;
    /** The record phase. */
    @Nullable
    private RecordPhase recordPhase;
    /** The replay phase. */
    @Nullable
    private ReplayPhase replayPhase;
    /** The verification phase. */
    @Nullable
    private BaseVerificationPhase verificationPhase;

    /**
     * Instantiates a new record and replay execution.
     */
    public RecordAndReplayExecution() {
        executionState = new PhasedExecutionState();
        partialMocking = null;
        discoverMockedTypesAndInstancesForMatchingOnInstance();
        failureState = new FailureState();
        replayPhase = new ReplayPhase(executionState, failureState);
    }

    /**
     * Instantiates a new record and replay execution.
     *
     * @param targetObject
     *            the target object
     * @param instancesToBePartiallyMocked
     *            the instances to be partially mocked
     */
    public RecordAndReplayExecution(@NonNull Expectations targetObject,
            @Nullable Object... instancesToBePartiallyMocked) {
        beginTestOnlyPhase();
        TestRun.enterNoMockingZone();
        ExecutingTest executingTest = TestRun.getExecutingTest();
        executingTest.setShouldIgnoreMockingCallbacks(true);

        try {
            RecordAndReplayExecution previous = executingTest.getPreviousRecordAndReplay();

            executionState = previous == null ? new PhasedExecutionState() : previous.executionState;
            failureState = new FailureState();
            recordPhase = new RecordPhase(executionState);

            partialMocking = applyPartialMocking(instancesToBePartiallyMocked);
            discoverMockedTypesAndInstancesForMatchingOnInstance();
            executingTest.setRecordAndReplay(this);
        } catch (RuntimeException | Error e) {
            executingTest.setRecordAndReplay(null);
            TEST_ONLY_PHASE_LOCK.unlock();
            throw e;
        } finally {
            executingTest.setShouldIgnoreMockingCallbacks(false);
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * Begin test only phase.
     */
    public static void beginTestOnlyPhase() {
        TestSession.checkAccess();
        if (!TEST_ONLY_PHASE_LOCK.tryLock()) {
            throw new IllegalStateException("Another thread is recording or verifying expectations");
        }
    }

    /**
     * Discover mocked types and instances for matching on instance.
     */
    private void discoverMockedTypesAndInstancesForMatchingOnInstance() {
        TypeRedefinitions fieldTypeRedefinitions = TestRun.getFieldTypeRedefinitions();

        if (fieldTypeRedefinitions != null) {
            List<Class<?>> fields = fieldTypeRedefinitions.getTargetClasses();
            List<Class<?>> targetClasses = new ArrayList<>(fields);

            TypeRedefinitions paramTypeRedefinitions = TestRun.getExecutingTest().getParameterRedefinitions();

            if (paramTypeRedefinitions != null) {
                targetClasses.addAll(paramTypeRedefinitions.getTargetClasses());
            }

            executionState.instanceBasedMatching.discoverMockedTypesToMatchOnInstances(targetClasses);

            if (partialMocking != null && !partialMocking.targetInstances.isEmpty()) {
                executionState.partiallyMockedInstances = new PartiallyMockedInstances(partialMocking.targetInstances);
            }
        }
    }

    /**
     * Apply partial mocking.
     *
     * @param instances
     *            the instances
     *
     * @return the partial mocking
     */
    @Nullable
    private static PartialMocking applyPartialMocking(@Nullable Object... instances) {
        if (instances == null || instances.length == 0) {
            return null;
        }

        PartialMocking mocking = new PartialMocking();
        mocking.redefineTypes(instances);
        return mocking;
    }

    /**
     * Gets the record phase.
     *
     * @return the record phase
     */
    @Nullable
    public RecordPhase getRecordPhase() {
        return recordPhase;
    }

    /**
     * Only to be called from generated bytecode or from the Mocking Bridge.
     *
     * @param mock
     *            the mock
     * @param mockAccess
     *            the mock access
     * @param classDesc
     *            the class desc
     * @param mockDesc
     *            the mock desc
     * @param genericSignature
     *            the generic signature
     * @param executionModeOrdinal
     *            the execution mode ordinal
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    public static Object recordOrReplay(@Nullable Object mock, int mockAccess, @NonNull String classDesc,
            @NonNull String mockDesc, @Nullable String genericSignature, int executionModeOrdinal,
            @Nullable Object[] args) throws Throwable {
        @NonNull
        Object[] mockArgs = args == null ? NO_ARGS : args;
        ExecutionMode executionMode = ExecutionMode.values()[executionModeOrdinal];

        if (notToBeMocked(mock, classDesc)) {
            // This occurs if called from a custom argument matching method, in a call to an overridden Object method
            // (equals, hashCode,
            // toString), from a different thread during recording/verification, or during replay but between tests.
            return defaultReturnValue(mock, classDesc, mockDesc, genericSignature, executionMode, mockArgs);
        }

        ExecutingTest executingTest = TestRun.getExecutingTest();

        if (executingTest.isShouldIgnoreMockingCallbacks()) {
            // This occurs when called from a reentrant delegate method, or during static initialization of a mocked
            // class.
            return defaultReturnValue(executingTest, mock, classDesc, mockDesc, genericSignature, executionMode,
                    mockArgs);
        }

        if (executingTest.shouldProceedIntoRealImplementation(mock, classDesc)
                || executionMode.isToExecuteRealImplementation(mock)) {
            return Void.class;
        }

        boolean isConstructor = mock != null && mockDesc.startsWith("<init>");
        RECORD_OR_REPLAY_LOCK.lock();

        try {
            RecordAndReplayExecution instance = executingTest.getOrCreateRecordAndReplay();

            if (isConstructor && instance.handleCallToConstructor(mock, classDesc)) {
                return instance.getResultForConstructor(mock, executionMode);
            }

            return instance.getResult(mock, mockAccess, classDesc, mockDesc, genericSignature, executionMode, mockArgs);
        } finally {
            RECORD_OR_REPLAY_LOCK.unlock();
        }
    }

    /**
     * Not to be mocked.
     *
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    private static boolean notToBeMocked(@Nullable Object mock, @NonNull String classDesc) {
        return RECORD_OR_REPLAY_LOCK.isHeldByCurrentThread()
                || TEST_ONLY_PHASE_LOCK.isLocked() && !TEST_ONLY_PHASE_LOCK.isHeldByCurrentThread()
                || !TestRun.mockFixture().isStillMocked(mock, classDesc);
    }

    /**
     * Default return value.
     *
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     * @param nameAndDesc
     *            the name and desc
     * @param genericSignature
     *            the generic signature
     * @param executionMode
     *            the execution mode
     * @param args
     *            the args
     *
     * @return the object
     */
    @NonNull
    private static Object defaultReturnValue(@Nullable Object mock, @NonNull String classDesc,
            @NonNull String nameAndDesc, @Nullable String genericSignature, @NonNull ExecutionMode executionMode,
            @NonNull Object[] args) {
        if (executionMode.isToExecuteRealImplementation(mock)) {
            return Void.class;
        }

        if (mock != null) {
            Object rv = ObjectMethods.evaluateOverride(mock, nameAndDesc, args);

            if (rv != null) {
                return executionMode.isToExecuteRealObjectOverride(mock) ? Void.class : rv;
            }
        }

        String returnTypeDesc = DefaultValues.getReturnTypeDesc(nameAndDesc);

        if (returnTypeDesc.charAt(0) == 'L') {
            ExpectedInvocation invocation = new ExpectedInvocation(mock, classDesc, nameAndDesc, genericSignature,
                    args);
            Object cascadedInstance = invocation.getDefaultValueForReturnType();

            if (cascadedInstance != null) {
                return cascadedInstance;
            }
        }

        return Void.class;
    }

    /**
     * Default return value.
     *
     * @param executingTest
     *            the executing test
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     * @param nameAndDesc
     *            the name and desc
     * @param genericSignature
     *            the generic signature
     * @param executionMode
     *            the execution mode
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    private static Object defaultReturnValue(@NonNull ExecutingTest executingTest, @Nullable Object mock,
            @NonNull String classDesc, @NonNull String nameAndDesc, @Nullable String genericSignature,
            @NonNull ExecutionMode executionMode, @NonNull Object[] args) throws Throwable {
        RecordAndReplayExecution execution = executingTest.getCurrentRecordAndReplay();

        if (execution != null) {
            Expectation recordedExpectation = execution.executionState.findExpectation(mock, classDesc, nameAndDesc,
                    args);

            if (recordedExpectation != null) {
                return recordedExpectation.produceResult(mock, args);
            }
        }

        return defaultReturnValue(mock, classDesc, nameAndDesc, genericSignature, executionMode, args);
    }

    /**
     * Handle call to constructor.
     *
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    private boolean handleCallToConstructor(@NonNull Object mock, @NonNull String classDesc) {
        if (replayPhase != null) {
            TypeRedefinitions paramTypeRedefinitions = TestRun.getExecutingTest().getParameterRedefinitions();

            if (paramTypeRedefinitions != null) {
                CaptureOfNewInstances paramTypeCaptures = paramTypeRedefinitions.getCaptureOfNewInstances();

                if (paramTypeCaptures != null && paramTypeCaptures.captureNewInstance(null, mock)) {
                    return true;
                }
            }

            FieldTypeRedefinitions fieldTypeRedefinitions = TestRun.getFieldTypeRedefinitions();

            if (fieldTypeRedefinitions != null
                    && fieldTypeRedefinitions.captureNewInstanceForApplicableMockField(mock)) {
                return true;
            }
        }

        return isCallToSuperClassConstructor(mock, classDesc);
    }

    /**
     * Is call to super class constructor.
     *
     * @param mock
     *            the mock
     * @param calledClassDesc
     *            the called class desc
     *
     * @return true, if successful
     */
    private static boolean isCallToSuperClassConstructor(@NonNull Object mock, @NonNull String calledClassDesc) {
        Class<?> mockedClass = mock.getClass();

        if (ClassNaming.isAnonymousClass(mockedClass)) {
            // An anonymous class instantiation always invokes the constructor on the super-class,
            // so that is the class we need to consider, not the anonymous one.
            mockedClass = mockedClass.getSuperclass();

            if (mockedClass == Object.class) {
                return false;
            }
        }

        String calledClassName = calledClassDesc.replace('/', '.');

        return !calledClassName.equals(mockedClass.getName());
    }

    /**
     * Get result for constructor.
     *
     * @param mock
     *            the mock
     * @param executionMode
     *            the execution mode
     *
     * @return the object
     */
    @Nullable
    private Object getResultForConstructor(@NonNull Object mock, @NonNull ExecutionMode executionMode) {
        return executionMode == ExecutionMode.Regular || executionMode == ExecutionMode.Partial && replayPhase == null
                || TestRun.getExecutingTest().isInjectableMock(mock) ? null : Void.class;
    }

    /**
     * Get result.
     *
     * @param mock
     *            the mock
     * @param mockAccess
     *            the mock access
     * @param classDesc
     *            the class desc
     * @param mockDesc
     *            the mock desc
     * @param genericSignature
     *            the generic signature
     * @param executionMode
     *            the execution mode
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    private Object getResult(@Nullable Object mock, int mockAccess, @NonNull String classDesc, @NonNull String mockDesc,
            @Nullable String genericSignature, @NonNull ExecutionMode executionMode, @NonNull Object[] args)
            throws Throwable {
        Phase currentPhase = getCurrentPhase();
        failureState.clearErrorThrown();

        boolean withRealImpl = executionMode.isWithRealImplementation(mock);
        Object result = currentPhase.handleInvocation(mock, mockAccess, classDesc, mockDesc, genericSignature,
                withRealImpl, args);

        failureState.reportErrorThrownIfAny();
        return result;
    }

    /**
     * Gets the current phase.
     *
     * @return the current phase
     */
    @NonNull
    private Phase getCurrentPhase() {
        ReplayPhase replay = replayPhase;

        if (replay == null) {
            RecordPhase recordPhaseLocal = recordPhase;
            assert recordPhaseLocal != null;
            return recordPhaseLocal;
        }

        BaseVerificationPhase verification = verificationPhase;

        if (verification != null) {
            return verification;
        }

        return replay;
    }

    /**
     * Start verifications.
     *
     * @param inOrder
     *            the in order
     * @param mockedTypesAndInstancesToVerify
     *            the mocked types and instances to verify
     *
     * @return the base verification phase
     */
    @NonNull
    public BaseVerificationPhase startVerifications(boolean inOrder,
            @Nullable Object[] mockedTypesAndInstancesToVerify) {
        assert replayPhase != null;

        if (inOrder) {
            verificationPhase = new OrderedVerificationPhase(replayPhase);
        } else if (mockedTypesAndInstancesToVerify == null) {
            verificationPhase = new UnorderedVerificationPhase(replayPhase);
        } else {
            verificationPhase = new FullVerificationPhase(replayPhase, mockedTypesAndInstancesToVerify);
        }

        return verificationPhase;
    }

    /**
     * End current replay if any.
     *
     * @return the error
     */
    @Nullable
    public static Error endCurrentReplayIfAny() {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();
        return instance == null ? null : instance.endExecution();
    }

    /**
     * End execution.
     *
     * @return the error
     */
    @Nullable
    private Error endExecution() {
        if (TEST_ONLY_PHASE_LOCK.isHeldByCurrentThread()) {
            TEST_ONLY_PHASE_LOCK.unlock();
        } else if (TEST_ONLY_PHASE_LOCK.isLocked()) {
            throw new IllegalStateException("Another thread is recording or verifying expectations");
        }

        ReplayPhase replay = switchFromRecordToReplayIfNotYet();
        Error error = replay.endExecution();

        if (error == null) {
            error = failureState.getErrorThrownInAnotherThreadIfAny();
        }

        if (error == null && verificationPhase != null) {
            error = verificationPhase.endVerification();
            verificationPhase = null;
        }

        return error;
    }

    /**
     * Switch from record to replay if not yet.
     *
     * @return the replay phase
     */
    @NonNull
    private ReplayPhase switchFromRecordToReplayIfNotYet() {
        if (replayPhase == null) {
            recordPhase = null;
            replayPhase = new ReplayPhase(executionState, failureState);
        }

        return replayPhase;
    }

    /**
     * Gets the current test only phase.
     *
     * @return the current test only phase
     */
    @Nullable
    TestOnlyPhase getCurrentTestOnlyPhase() {
        return recordPhase != null ? recordPhase : verificationPhase;
    }

    /**
     * End invocations.
     */
    void endInvocations() {
        if (!TEST_ONLY_PHASE_LOCK.isHeldByCurrentThread()) {
            throw new IllegalStateException("Invocation block ended outside its owning thread");
        }
        try {
            if (verificationPhase == null) {
                switchFromRecordToReplayIfNotYet();
            } else {
                Error error = verificationPhase.endVerification();
                verificationPhase = null;

                if (error != null) {
                    throw error;
                }
            }
        } finally {
            TEST_ONLY_PHASE_LOCK.unlock();
        }
    }
}
