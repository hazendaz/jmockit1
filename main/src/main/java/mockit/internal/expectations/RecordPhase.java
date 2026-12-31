/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.expectations.state.ExecutingTest.isInstanceMethodWithStandardBehavior;
import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.Map;

import mockit.internal.expectations.invocation.ExpectedInvocation;

/**
 * The Class RecordPhase.
 */
public final class RecordPhase extends TestOnlyPhase {
    /**
     * Instantiates a new record phase.
     *
     * @param executionState
     *            the execution state
     */
    RecordPhase(@NonNull PhasedExecutionState executionState) {
        super(executionState);
    }

    /**
     * Add result.
     *
     * @param result
     *            the result
     */
    void addResult(@Nullable Object result) {
        if (currentExpectation != null) {
            currentExpectation.addResult(result);
        }
    }

    /**
     * Add sequence of return values.
     *
     * @param values
     *            the values
     */
    public void addSequenceOfReturnValues(@NonNull Object[] values) {
        if (currentExpectation != null) {
            currentExpectation.addSequenceOfReturnValues(values);
        }
    }

    @Nullable
    @Override
    Object handleInvocation(@Nullable Object mock, int mockAccess, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @Nullable String genericSignature, boolean withRealImpl,
            @NonNull Object[] args) {
        mock = configureMatchingOnMockInstanceIfSpecified(mock);

        ExpectedInvocation invocation = new ExpectedInvocation(mock, mockAccess, mockClassDesc, mockNameAndDesc,
                matchInstance, genericSignature, args);

        boolean nonStrictInvocation = false;

        if (!matchInstance && invocation.isConstructor()) {
            Map<Object, Object> replacementMap = getReplacementMap();
            replacementMap.put(mock, mock);
        } else {
            nonStrictInvocation = isInstanceMethodWithStandardBehavior(mock, mockNameAndDesc);
        }

        currentExpectation = new Expectation(this, invocation, nonStrictInvocation);

        if (argMatchers != null) {
            invocation.arguments.setMatchers(argMatchers);
            argMatchers = null;
        }

        executionState.addExpectation(currentExpectation);

        return invocation.getDefaultValueForReturnType();
    }

    /**
     * Configure matching on mock instance if specified.
     *
     * @param mock
     *            the mock
     *
     * @return the object
     */
    @Nullable
    private Object configureMatchingOnMockInstanceIfSpecified(@Nullable Object mock) {
        matchInstance = false;

        if (mock == null) {
            return null;
        }

        Map<Object, Object> replacementMap = getReplacementMap();
        Object replacementInstance = replacementMap.get(mock);
        matchInstance = sameInstance(mock, replacementInstance) || isEnumElement(mock);
        return mock;
    }

    @Override
    void handleInvocationCountConstraint(int minInvocations, int maxInvocations) {
        if (currentExpectation != null) {
            currentExpectation.constraints.setLimits(minInvocations, maxInvocations);
        }
    }
}
