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

import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.invocation.ExpectedInvocation;
import mockit.internal.expectations.invocation.InvocationArguments;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class BaseVerificationPhase.
 */
public abstract class BaseVerificationPhase extends TestOnlyPhase {
    /** The replay phase. */
    @NonNull
    final ReplayPhase replayPhase;
    /** The current verified expectations. */
    @NonNull
    private final List<VerifiedExpectation> currentVerifiedExpectations;
    /** The current verification. */
    @Nullable
    Expectation currentVerification;
    /** The replay index. */
    int replayIndex;
    /** The pending error. */
    @Nullable
    Error pendingError;
    /** The matching invocation with different args. */
    @Nullable
    ExpectedInvocation matchingInvocationWithDifferentArgs;

    /**
     * Instantiates a new base verification phase.
     *
     * @param replayPhase
     *            the replay phase
     */
    BaseVerificationPhase(@NonNull ReplayPhase replayPhase) {
        super(replayPhase.executionState);
        this.replayPhase = replayPhase;
        currentVerifiedExpectations = new ArrayList<>();
    }

    @Nullable
    @Override
    final Object handleInvocation(@Nullable Object mock, int mockAccess, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @Nullable String genericSignature, boolean withRealImpl,
            @NonNull Object[] args) {
        if (pendingError != null) {
            replayPhase.failureState.setErrorThrown(pendingError);
            pendingError = null;
            return null;
        }

        matchInstance = mock != null && (executionState.equivalentInstances.isReplacementInstance(mock, mockNameAndDesc)
                || isEnumElement(mock));

        ExpectedInvocation currentInvocation = new ExpectedInvocation(mock, mockAccess, mockClassDesc, mockNameAndDesc,
                matchInstance, genericSignature, args);
        currentInvocation.arguments.setMatchers(argMatchers);
        currentVerification = new Expectation(currentInvocation);

        currentExpectation = null;
        currentVerifiedExpectations.clear();
        List<ExpectedInvocation> matchingInvocationsWithDifferentArgs = findExpectation(mock, mockClassDesc,
                mockNameAndDesc, args);
        argMatchers = null;

        if (replayPhase.failureState.getErrorThrown() != null) {
            return null;
        }

        if (currentExpectation == null) {
            pendingError = currentVerification.invocation
                    .errorForMissingInvocation(matchingInvocationsWithDifferentArgs);
            currentExpectation = currentVerification;
        }

        return currentExpectation.invocation.getDefaultValueForReturnType();
    }

    /**
     * Find expectation.
     *
     * @param mock
     *            the mock
     * @param mockClassDesc
     *            the mock class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param args
     *            the args
     *
     * @return the list
     */
    @NonNull
    abstract List<ExpectedInvocation> findExpectation(@Nullable Object mock, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @NonNull Object[] args);

    /**
     * Matches.
     *
     * @param mock
     *            the mock
     * @param mockClassDesc
     *            the mock class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param args
     *            the args
     * @param replayExpectation
     *            the replay expectation
     * @param replayInstance
     *            the replay instance
     * @param replayArgs
     *            the replay args
     *
     * @return true, if successful
     */
    final boolean matches(@Nullable Object mock, @NonNull String mockClassDesc, @NonNull String mockNameAndDesc,
            @NonNull Object[] args, @NonNull Expectation replayExpectation, @Nullable Object replayInstance,
            @NonNull Object[] replayArgs) {
        ExpectedInvocation invocation = replayExpectation.invocation;
        boolean constructor = invocation.isConstructor();
        Map<Object, Object> replacementMap = getReplacementMap();
        matchingInvocationWithDifferentArgs = null;

        if (invocation.isMatch(mock, mockClassDesc, mockNameAndDesc, replacementMap)) {
            boolean matching;

            if (mock == null || invocation.instance == null || (constructor && !matchInstance)) {
                matching = true;
            } else {
                matching = executionState.equivalentInstances.areMatchingInstances(matchInstance, invocation.instance,
                        mock);
            }

            if (matching) {
                matchingInvocationWithDifferentArgs = invocation;

                InvocationArguments invocationArguments = invocation.arguments;
                List<ArgumentMatcher<?>> originalMatchers = invocationArguments.getMatchers();
                Object[] originalArgs = invocationArguments.prepareForVerification(args, argMatchers);
                boolean argumentsMatch = invocationArguments.isMatch(replayArgs, getInstanceMap());
                invocationArguments.setValuesAndMatchers(originalArgs, originalMatchers);

                if (argumentsMatch) {
                    addVerifiedExpectation(replayExpectation, replayArgs);
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Add verified expectation.
     *
     * @param expectation
     *            the expectation
     * @param args
     *            the args
     */
    abstract void addVerifiedExpectation(@NonNull Expectation expectation, @NonNull Object[] args);

    /**
     * Add verified expectation.
     *
     * @param verifiedExpectation
     *            the verified expectation
     */
    final void addVerifiedExpectation(@NonNull VerifiedExpectation verifiedExpectation) {
        executionState.verifiedExpectations.add(verifiedExpectation);
        currentVerifiedExpectations.add(verifiedExpectation);
    }

    @Override
    final void setMaxInvocationCount(int maxInvocations) {
        if (maxInvocations == 0 || pendingError == null) {
            super.setMaxInvocationCount(maxInvocations);
        }
    }

    /**
     * End verification.
     *
     * @return the error
     */
    @Nullable
    Error endVerification() {
        return pendingError;
    }

    /**
     * Get argument value for current verification.
     *
     * @param parameterIndex
     *            the parameter index
     *
     * @return the object
     */
    @Nullable
    final Object getArgumentValueForCurrentVerification(@NonNegative int parameterIndex) {
        List<VerifiedExpectation> verifiedExpectations = executionState.verifiedExpectations;

        if (verifiedExpectations.isEmpty()) {
            return currentVerification == null ? null
                    : currentVerification.invocation.getArgumentValues()[parameterIndex];
        }

        VerifiedExpectation lastMatched = verifiedExpectations.get(verifiedExpectations.size() - 1);
        return lastMatched.arguments[parameterIndex];
    }

    /**
     * Gets the new instances matching verified constructor invocation.
     *
     * @param <T>
     *            the t
     *
     * @return the new instances matching verified constructor invocation
     */
    @NonNull
    public final <T> List<T> getNewInstancesMatchingVerifiedConstructorInvocation() {
        List<T> newInstances = new ArrayList<>();

        for (VerifiedExpectation verifiedExpectation : currentVerifiedExpectations) {
            // noinspection unchecked
            T newInstance = (T) verifiedExpectation.captureNewInstance();
            newInstances.add(newInstance);
        }

        return newInstances;
    }
}
