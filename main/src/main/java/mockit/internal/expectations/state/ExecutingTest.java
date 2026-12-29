/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.state;

import static mockit.internal.util.Utilities.containsReference;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import mockit.internal.BaseInvocation;
import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.expectations.mocking.MockedType;
import mockit.internal.expectations.mocking.ParameterTypeRedefinitions;

/**
 * The Class ExecutingTest.
 */
public final class ExecutingTest {
    /** The current record and replay. */
    @Nullable
    private RecordAndReplayExecution currentRecordAndReplay;
    /** The record and replay for last test method. */
    @Nullable
    private RecordAndReplayExecution recordAndReplayForLastTestMethod;

    /** The should ignore mocking callbacks. */
    @NonNull
    private final ThreadLocal<Boolean> shouldIgnoreMockingCallbacks;
    /** The proceeding invocation. */
    @NonNull
    private final ThreadLocal<BaseInvocation> proceedingInvocation;
    /** The proceeding. */
    private boolean proceeding;

    /** The parameter type redefinitions. */
    @NonNull
    private final List<ParameterTypeRedefinitions> parameterTypeRedefinitions = new ArrayList<>();

    /** The regular mocks. */
    @NonNull
    private final List<Object> regularMocks;
    /** The injectable mocks. */
    @NonNull
    private final List<Object> injectableMocks;
    /** The original to captured instance. */
    @NonNull
    private final Map<Object, Object> originalToCapturedInstance;
    /** The cascading types. */
    @NonNull
    private final CascadingTypes cascadingTypes;

    /**
     * Instantiates a new executing test.
     */
    public ExecutingTest() {
        shouldIgnoreMockingCallbacks = ThreadLocal.withInitial(() -> false);
        proceedingInvocation = new ThreadLocal<>();
        regularMocks = new ArrayList<>();
        injectableMocks = new ArrayList<>();
        originalToCapturedInstance = new IdentityHashMap<>(4);
        cascadingTypes = new CascadingTypes();
    }

    /**
     * Gets the or create record and replay.
     *
     * @return the or create record and replay
     */
    @NonNull
    public RecordAndReplayExecution getOrCreateRecordAndReplay() {
        if (currentRecordAndReplay == null) {
            setRecordAndReplay(new RecordAndReplayExecution());
        }

        return currentRecordAndReplay;
    }

    /**
     * Gets the previous record and replay.
     *
     * @return the previous record and replay
     */
    @Nullable
    public RecordAndReplayExecution getPreviousRecordAndReplay() {
        RecordAndReplayExecution previous = currentRecordAndReplay;
        currentRecordAndReplay = null;
        return previous;
    }

    /**
     * Sets the record and replay.
     *
     * @param newRecordAndReplay
     *            the new record and replay
     */
    public void setRecordAndReplay(@Nullable RecordAndReplayExecution newRecordAndReplay) {
        recordAndReplayForLastTestMethod = null;
        currentRecordAndReplay = newRecordAndReplay;
    }

    /**
     * Gets the current record and replay.
     *
     * @return the current record and replay
     */
    @Nullable
    public RecordAndReplayExecution getCurrentRecordAndReplay() {
        return currentRecordAndReplay;
    }

    /**
     * Checks if is should ignore mocking callbacks.
     *
     * @return true, if successful
     */
    public boolean isShouldIgnoreMockingCallbacks() {
        return shouldIgnoreMockingCallbacks.get();
    }

    /**
     * Sets the should ignore mocking callbacks.
     *
     * @param flag
     *            the flag
     *
     * @return true, if successful
     */
    public boolean setShouldIgnoreMockingCallbacks(boolean flag) {
        boolean previousFlag = shouldIgnoreMockingCallbacks.get();
        shouldIgnoreMockingCallbacks.set(flag);
        return previousFlag;
    }

    /**
     * Checks if is proceeding into real implementation.
     *
     * @return true, if successful
     */
    public boolean isProceedingIntoRealImplementation() {
        boolean result = proceeding;
        proceeding = false;
        return result;
    }

    /**
     * Mark as proceeding into real implementation.
     */
    public void markAsProceedingIntoRealImplementation() {
        proceeding = true;
    }

    /**
     * Mark as proceeding into real implementation.
     *
     * @param invocation
     *            the invocation
     */
    public void markAsProceedingIntoRealImplementation(@NonNull BaseInvocation invocation) {
        BaseInvocation previousInvocation = proceedingInvocation.get();

        if (previousInvocation != null) {
            invocation.setPrevious(previousInvocation);
        }

        proceedingInvocation.set(invocation);
        proceeding = true;
    }

    /**
     * Should proceed into real implementation.
     *
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    public boolean shouldProceedIntoRealImplementation(@Nullable Object mock, @NonNull String classDesc) {
        BaseInvocation pendingInvocation = proceedingInvocation.get();

        // noinspection SimplifiableIfStatement
        if (pendingInvocation != null && pendingInvocation.isMethodInSuperclass(mock, classDesc)) {
            return true;
        }

        return isProceedingIntoRealImplementation();
    }

    /**
     * Clear proceeding state.
     */
    public void clearProceedingState() {
        BaseInvocation pendingInvocation = proceedingInvocation.get();
        BaseInvocation previousInvocation = pendingInvocation.getPrevious();
        proceedingInvocation.set(previousInvocation);
    }

    /**
     * Gets the record and replay for verifications.
     *
     * @return the record and replay for verifications
     */
    @NonNull
    public RecordAndReplayExecution getRecordAndReplayForVerifications() {
        if (currentRecordAndReplay == null) {
            if (recordAndReplayForLastTestMethod != null) {
                currentRecordAndReplay = recordAndReplayForLastTestMethod;
            } else {
                // This should only happen if no expectations at all were created by the whole test, but there is one
                // (probably empty)
                // verification block.
                currentRecordAndReplay = new RecordAndReplayExecution();
            }
        }

        return currentRecordAndReplay;
    }

    /**
     * Gets the parameter redefinitions.
     *
     * @return the parameter redefinitions
     */
    @NonNull
    public List<ParameterTypeRedefinitions> getParameterRedefinitions() {
        return parameterTypeRedefinitions;
    }

    /**
     * Adds the parameters from one executable in this test.
     *
     * @param redefinitions
     *            the redefinitions
     */
    public void addParameterRedefinitions(@NonNull ParameterTypeRedefinitions redefinitions) {
        parameterTypeRedefinitions.add(redefinitions);
    }

    /**
     * Clear regular and injectable mocks.
     */
    public void clearRegularAndInjectableMocks() {
        regularMocks.clear();
        injectableMocks.clear();
    }

    /**
     * Add injectable mock.
     *
     * @param mock
     *            the mock
     */
    void addInjectableMock(@NonNull Object mock) {
        if (!isInjectableMock(mock)) {
            injectableMocks.add(mock);
        }
    }

    /**
     * Is injectable mock.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    public boolean isInjectableMock(@NonNull Object instance) {
        return containsReference(injectableMocks, instance);
    }

    /**
     * Is unmocked instance.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    public boolean isUnmockedInstance(@NonNull Object instance) {
        return !containsReference(regularMocks, instance) && !isInjectableMock(instance);
    }

    /**
     * Is instance method with standard behavior.
     *
     * @param mock
     *            the mock
     * @param nameAndDesc
     *            the name and desc
     *
     * @return true, if successful
     */
    public static boolean isInstanceMethodWithStandardBehavior(@Nullable Object mock, @NonNull String nameAndDesc) {
        return mock != null && nameAndDesc.charAt(0) != '<'
                && ("equals(Ljava/lang/Object;)Z hashCode()I toString()Ljava/lang/String;".contains(nameAndDesc)
                        || mock instanceof Comparable<?> && nameAndDesc.startsWith("compareTo(L")
                                && nameAndDesc.endsWith(";)I"));
    }

    /**
     * Register mock.
     *
     * @param mockedType
     *            the mocked type
     * @param mock
     *            the mock
     */
    public void registerMock(@NonNull MockedType mockedType, @NonNull Object mock) {
        if (mockedType.injectable) {
            addInjectableMock(mock);
        } else if (!containsReference(regularMocks, mock)) {
            regularMocks.add(mock);
        }

        Type declaredType = mockedType.getDeclaredType();
        cascadingTypes.addInstance(declaredType, mock);
    }

    /**
     * Gets the cascading types.
     *
     * @return the cascading types
     */
    @NonNull
    public CascadingTypes getCascadingTypes() {
        return cascadingTypes;
    }

    /**
     * Finish execution.
     */
    public void finishExecution() {
        recordAndReplayForLastTestMethod = currentRecordAndReplay;
        currentRecordAndReplay = null;

        try {
            for (ParameterTypeRedefinitions parameters : parameterTypeRedefinitions) {
                parameters.cleanUp();
            }
        } finally {
            parameterTypeRedefinitions.clear();
            cascadingTypes.clearNonSharedCascadingTypes();
        }
    }

    /**
     * Add captured instance for injectable mock.
     *
     * @param originalInstance
     *            the original instance
     * @param capturedInstance
     *            the captured instance
     */
    public void addCapturedInstanceForInjectableMock(@Nullable Object originalInstance,
            @NonNull Object capturedInstance) {
        injectableMocks.add(capturedInstance);
        addCapturedInstance(originalInstance, capturedInstance);
    }

    /**
     * Add captured instance.
     *
     * @param originalInstance
     *            the original instance
     * @param capturedInstance
     *            the captured instance
     */
    public void addCapturedInstance(@Nullable Object originalInstance, @NonNull Object capturedInstance) {
        originalToCapturedInstance.put(capturedInstance, originalInstance);
    }
}
