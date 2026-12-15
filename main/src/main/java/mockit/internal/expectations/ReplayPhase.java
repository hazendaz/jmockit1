/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import mockit.internal.expectations.invocation.ExpectedInvocation;
import mockit.internal.expectations.invocation.InvocationConstraints;
import mockit.internal.expectations.invocation.UnexpectedInvocation;

/**
 * The Class ReplayPhase.
 */
final class ReplayPhase extends Phase {
    /** The failure state. */
    @NonNull
    final FailureState failureState;
    /** The invocations. */
    @NonNull
    final List<Expectation> invocations;
    /** The invocation instances. */
    @NonNull
    final List<Object> invocationInstances;
    /** The invocation arguments. */
    @NonNull
    final List<Object[]> invocationArguments;

    /**
     * Instantiates a new replay phase.
     *
     * @param executionState
     *            the execution state
     * @param failureState
     *            the failure state
     */
    ReplayPhase(@NonNull PhasedExecutionState executionState, @NonNull FailureState failureState) {
        super(executionState);
        this.failureState = failureState;
        invocations = new ArrayList<>();
        invocationInstances = new ArrayList<>();
        invocationArguments = new ArrayList<>();
    }

    @Override
    @Nullable
    Object handleInvocation(@Nullable Object mock, int mockAccess, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @Nullable String genericSignature, boolean withRealImpl,
            @NonNull Object[] args) throws Throwable {
        Expectation expectation = executionState.findExpectation(mock, mockClassDesc, mockNameAndDesc, args);
        Object replacementInstance = mock == null ? null
                : executionState.equivalentInstances.getReplacementInstanceForMethodInvocation(mock, mockNameAndDesc);

        if (expectation == null) {
            expectation = createExpectation(replacementInstance == null ? mock : replacementInstance, mockAccess,
                    mockClassDesc, mockNameAndDesc, genericSignature, args);
        } else if (expectation.recordPhase != null) {
            registerNewInstanceAsEquivalentToOneFromRecordedConstructorInvocation(mock, expectation.invocation);
        }

        invocations.add(expectation);
        invocationInstances.add(mock);
        invocationArguments.add(args);
        expectation.constraints.incrementInvocationCount();

        return produceResult(expectation, mock, withRealImpl, args);
    }

    /**
     * Create expectation.
     *
     * @param mock
     *            the mock
     * @param mockAccess
     *            the mock access
     * @param mockClassDesc
     *            the mock class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param genericSignature
     *            the generic signature
     * @param args
     *            the args
     *
     * @return the expectation
     */
    @NonNull
    private Expectation createExpectation(@Nullable Object mock, int mockAccess, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @Nullable String genericSignature, @NonNull Object[] args) {
        ExpectedInvocation invocation = new ExpectedInvocation(mock, mockAccess, mockClassDesc, mockNameAndDesc, false,
                genericSignature, args);
        Expectation expectation = new Expectation(invocation);
        executionState.addExpectation(expectation);
        return expectation;
    }

    /**
     * Register new instance as equivalent to one from recorded constructor invocation.
     *
     * @param mock
     *            the mock
     * @param invocation
     *            the invocation
     */
    private void registerNewInstanceAsEquivalentToOneFromRecordedConstructorInvocation(@Nullable Object mock,
            @NonNull ExpectedInvocation invocation) {
        if (mock != null && invocation.isConstructor()) {
            Map<Object, Object> instanceMap = getInstanceMap();
            instanceMap.put(mock, invocation.instance);
        }
    }

    /**
     * Produce result.
     *
     * @param expectation
     *            the expectation
     * @param mock
     *            the mock
     * @param withRealImpl
     *            the with real impl
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    private Object produceResult(@NonNull Expectation expectation, @Nullable Object mock, boolean withRealImpl,
            @NonNull Object[] args) throws Throwable {
        boolean executeRealImpl = withRealImpl && expectation.recordPhase == null;

        if (executeRealImpl) {
            expectation.executedRealImplementation = true;
            return Void.class;
        }

        if (expectation.constraints.isInvocationCountMoreThanMaximumExpected()) {
            UnexpectedInvocation unexpectedInvocation = expectation.invocation.errorForUnexpectedInvocation(args);
            failureState.setErrorThrown(unexpectedInvocation);
            return null;
        }

        return expectation.produceResult(mock, args);
    }

    /**
     * End execution.
     *
     * @return the error
     */
    @Nullable
    Error endExecution() {
        return getErrorForFirstExpectationThatIsMissing();
    }

    /**
     * Gets the error for first expectation that is missing.
     *
     * @return the error for first expectation that is missing
     */
    @Nullable
    private Error getErrorForFirstExpectationThatIsMissing() {
        List<Expectation> notStrictExpectations = executionState.expectations;

        // New expectations might get added to the list, so a regular loop would cause a CME.
        for (Expectation notStrict : notStrictExpectations) {
            InvocationConstraints constraints = notStrict.constraints;

            if (constraints.isInvocationCountLessThanMinimumExpected()) {
                List<ExpectedInvocation> nonMatchingInvocations = getNonMatchingInvocations(notStrict);
                return constraints.errorForMissingExpectations(notStrict.invocation, nonMatchingInvocations);
            }
        }

        return null;
    }

    /**
     * Get non matching invocations.
     *
     * @param unsatisfiedExpectation
     *            the unsatisfied expectation
     *
     * @return the list
     */
    @NonNull
    private List<ExpectedInvocation> getNonMatchingInvocations(@NonNull Expectation unsatisfiedExpectation) {
        ExpectedInvocation unsatisfiedInvocation = unsatisfiedExpectation.invocation;
        List<ExpectedInvocation> nonMatchingInvocations = new ArrayList<>();

        for (Expectation replayedExpectation : invocations) {
            ExpectedInvocation replayedInvocation = replayedExpectation.invocation;

            if (replayedExpectation != unsatisfiedExpectation && replayedInvocation.isMatch(unsatisfiedInvocation)) {
                nonMatchingInvocations.add(replayedInvocation);
            }
        }

        return nonMatchingInvocations;
    }
}
