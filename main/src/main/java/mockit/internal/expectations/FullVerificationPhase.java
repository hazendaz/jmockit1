/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mockit.internal.expectations.invocation.ExpectedInvocation;
import mockit.internal.expectations.invocation.InvocationArguments;
import mockit.internal.util.ClassLoad;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class FullVerificationPhase.
 */
final class FullVerificationPhase extends UnorderedVerificationPhase {
    /** The mocked types and instances to verify. */
    @NonNull
    private final Object[] mockedTypesAndInstancesToVerify;

    /**
     * Instantiates a new full verification phase.
     *
     * @param replayPhase
     *            the replay phase
     * @param mockedTypesAndInstancesToVerify
     *            the mocked types and instances to verify
     */
    FullVerificationPhase(@NonNull ReplayPhase replayPhase, @NonNull Object[] mockedTypesAndInstancesToVerify) {
        super(replayPhase);
        this.mockedTypesAndInstancesToVerify = mockedTypesAndInstancesToVerify;
    }

    @Nullable
    @Override
    Error endVerification() {
        if (pendingError != null) {
            return pendingError;
        }

        List<Expectation> expectationsInReplayOrder = replayPhase.invocations;
        List<Expectation> notVerified = new ArrayList<>();

        for (int i = 0, n = expectationsInReplayOrder.size(); i < n; i++) {
            Expectation replayExpectation = expectationsInReplayOrder.get(i);

            if (replayExpectation != null && isEligibleForFullVerification(replayExpectation)) {
                Object[] replayArgs = replayPhase.invocationArguments.get(i);

                if (!wasVerified(replayExpectation, replayArgs, i)) {
                    notVerified.add(replayExpectation);
                }
            }
        }

        if (!notVerified.isEmpty()) {
            if (mockedTypesAndInstancesToVerify.length == 0) {
                Expectation firstUnexpected = notVerified.get(0);
                return firstUnexpected.invocation.errorForUnexpectedInvocation();
            }

            return validateThatUnverifiedInvocationsAreAllowed(notVerified);
        }

        return null;
    }

    /**
     * Is eligible for full verification.
     *
     * @param replayExpectation
     *            the replay expectation
     *
     * @return true, if successful
     */
    private static boolean isEligibleForFullVerification(@NonNull Expectation replayExpectation) {
        return !replayExpectation.executedRealImplementation && replayExpectation.constraints.minInvocations <= 0;
    }

    /**
     * Was verified.
     *
     * @param replayExpectation
     *            the replay expectation
     * @param replayArgs
     *            the replay args
     * @param expectationIndex
     *            the expectation index
     *
     * @return true, if successful
     */
    private boolean wasVerified(@NonNull Expectation replayExpectation, @NonNull Object[] replayArgs,
            @NonNegative int expectationIndex) {
        InvocationArguments invokedArgs = replayExpectation.invocation.arguments;
        List<VerifiedExpectation> verifiedExpectations = executionState.verifiedExpectations;

        for (VerifiedExpectation verified : verifiedExpectations) {
            if (verified.expectation == replayExpectation) {
                Object[] storedArgs = invokedArgs.prepareForVerification(verified.arguments, verified.argMatchers);
                boolean argumentsMatch = invokedArgs.isMatch(replayArgs, getInstanceMap());
                invokedArgs.setValuesWithNoMatchers(storedArgs);

                if (argumentsMatch && verified.matchesReplayIndex(expectationIndex)) {
                    return true;
                }
            }
        }

        invokedArgs.setValuesWithNoMatchers(replayArgs);
        return false;
    }

    /**
     * Validate that unverified invocations are allowed.
     *
     * @param unverified
     *            the unverified
     *
     * @return the error
     */
    @Nullable
    private Error validateThatUnverifiedInvocationsAreAllowed(@NonNull List<Expectation> unverified) {
        for (Expectation expectation : unverified) {
            ExpectedInvocation invocation = expectation.invocation;

            if (isInvocationToBeVerified(invocation)) {
                return invocation.errorForUnexpectedInvocation();
            }
        }

        return null;
    }

    /**
     * Is invocation to be verified.
     *
     * @param unverifiedInvocation
     *            the unverified invocation
     *
     * @return true, if successful
     */
    private boolean isInvocationToBeVerified(@NonNull ExpectedInvocation unverifiedInvocation) {
        String invokedClassName = unverifiedInvocation.getClassName();
        Object invokedInstance = unverifiedInvocation.instance;

        for (Object mockedTypeOrInstance : mockedTypesAndInstancesToVerify) {
            if (mockedTypeOrInstance instanceof Class) {
                Class<?> mockedType = (Class<?>) mockedTypeOrInstance;

                if (invokedClassName.equals(mockedType.getName())) {
                    return true;
                }
            } else if (invokedInstance == null) {
                ClassLoader loader = mockedTypeOrInstance.getClass().getClassLoader();
                Class<?> invokedClass = ClassLoad.loadFromLoader(loader, invokedClassName);

                if (invokedClass.isInstance(mockedTypeOrInstance)) {
                    return true;
                }
            } else if (unverifiedInvocation.matchInstance) {
                if (sameInstance(mockedTypeOrInstance, invokedInstance)) {
                    return true;
                }
            } else if (invokedInstance.getClass().isInstance(mockedTypeOrInstance)) {
                return true;
            }
        }

        return false;
    }
}
