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
import mockit.internal.state.TestRun;
import mockit.internal.util.GeneratedClasses;

/**
 * The Class PhasedExecutionState.
 */
final class PhasedExecutionState {
    /** The expectations. */
    @NonNull
    final List<Expectation> expectations;
    /** The verified expectations. */
    @NonNull
    final List<VerifiedExpectation> verifiedExpectations;
    /** The equivalent instances. */
    @NonNull
    final EquivalentInstances equivalentInstances;
    /** The instance based matching. */
    @NonNull
    final InstanceBasedMatching instanceBasedMatching;
    /** The partially mocked instances. */
    @Nullable
    PartiallyMockedInstances partiallyMockedInstances;

    /**
     * Instantiates a new phased execution state.
     */
    PhasedExecutionState() {
        expectations = new ArrayList<>();
        verifiedExpectations = new ArrayList<>();
        equivalentInstances = new EquivalentInstances();
        instanceBasedMatching = new InstanceBasedMatching();
    }

    /**
     * Add expectation.
     *
     * @param expectation
     *            the expectation
     */
    void addExpectation(@NonNull Expectation expectation) {
        ExpectedInvocation invocation = expectation.invocation;
        forceMatchingOnMockInstanceIfRequired(invocation);
        removeMatchingExpectationsCreatedBefore(invocation);
        expectations.add(expectation);
    }

    /**
     * Force matching on mock instance if required.
     *
     * @param invocation
     *            the invocation
     */
    private void forceMatchingOnMockInstanceIfRequired(@NonNull ExpectedInvocation invocation) {
        if (!invocation.matchInstance
                && isToBeMatchedOnInstance(invocation.instance, invocation.getMethodNameAndDescription())) {
            invocation.matchInstance = true;
        }
    }

    /**
     * Is to be matched on instance.
     *
     * @param mock
     *            the mock
     * @param mockNameAndDesc
     *            the mock name and desc
     *
     * @return true, if successful
     */
    boolean isToBeMatchedOnInstance(@Nullable Object mock, @NonNull String mockNameAndDesc) {
        if (mock == null || mockNameAndDesc.charAt(0) == '<') {
            return false;
        }

        if (instanceBasedMatching.isToBeMatchedOnInstance(mock)
                || (partiallyMockedInstances != null && partiallyMockedInstances.isToBeMatchedOnInstance(mock))) {
            return true;
        }

        return TestRun.getExecutingTest().isInjectableMock(mock);
    }

    /**
     * Remove matching expectations created before.
     *
     * @param invocation
     *            the invocation
     */
    private void removeMatchingExpectationsCreatedBefore(@NonNull ExpectedInvocation invocation) {
        Expectation previousExpectation = findPreviousExpectation(invocation);

        if (previousExpectation != null) {
            expectations.remove(previousExpectation);
            invocation.copyDefaultReturnValue(previousExpectation.invocation);
        }
    }

    /**
     * Find previous expectation.
     *
     * @param newInvocation
     *            the new invocation
     *
     * @return the expectation
     */
    @Nullable
    private Expectation findPreviousExpectation(@NonNull ExpectedInvocation newInvocation) {
        int n = expectations.size();

        if (n == 0) {
            return null;
        }

        Object mock = newInvocation.instance;
        @NonNull
        Boolean matchInstance = newInvocation.matchInstance;
        String mockClassDesc = newInvocation.getClassDesc();
        String mockNameAndDesc = newInvocation.getMethodNameAndDescription();
        boolean isConstructor = newInvocation.isConstructor();

        for (Expectation previous : expectations) {
            if (isMatchingInvocation(mock, matchInstance, mockClassDesc, mockNameAndDesc, isConstructor, previous)
                    && isWithMatchingArguments(newInvocation, previous.invocation)) {
                return previous;
            }
        }

        return null;
    }

    /**
     * Is matching invocation.
     *
     * @param mock
     *            the mock
     * @param matchInstance
     *            the match instance
     * @param mockClassDesc
     *            the mock class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param constructorInvocation
     *            the constructor invocation
     * @param expectation
     *            the expectation
     *
     * @return true, if successful
     */
    private boolean isMatchingInvocation(@Nullable Object mock, @Nullable Boolean matchInstance,
            @NonNull String mockClassDesc, @NonNull String mockNameAndDesc, boolean constructorInvocation,
            @NonNull Expectation expectation) {
        ExpectedInvocation invocation = expectation.invocation;

        return invocation.isMatch(mock, mockClassDesc, mockNameAndDesc) && isSameMockedClass(mock, invocation.instance)
                && (constructorInvocation || mock == null || isMatchingInstance(mock, matchInstance, expectation));
    }

    /**
     * Is same mocked class.
     *
     * @param mock1
     *            the mock1
     * @param mock2
     *            the mock2
     *
     * @return true, if successful
     */
    private static boolean isSameMockedClass(@Nullable Object mock1, @Nullable Object mock2) {
        if (sameInstance(mock1, mock2)) {
            return true;
        }

        if (mock1 != null && mock2 != null) {
            Class<?> mockedClass1 = mock1.getClass();
            Class<?> mockedClass2 = GeneratedClasses.getMockedClass(mock2);
            return mockedClass2.isAssignableFrom(mockedClass1)
                    || TestRun.mockFixture().areCapturedClasses(mockedClass1, mockedClass2);
        }

        return false;
    }

    /**
     * Is with matching arguments.
     *
     * @param newInvocation
     *            the new invocation
     * @param previousInvocation
     *            the previous invocation
     *
     * @return true, if successful
     */
    private boolean isWithMatchingArguments(@NonNull ExpectedInvocation newInvocation,
            @NonNull ExpectedInvocation previousInvocation) {
        InvocationArguments newArguments = newInvocation.arguments;
        InvocationArguments previousArguments = previousInvocation.arguments;

        if (newArguments.getMatchers() == null) {
            return previousArguments.isMatch(newArguments.getValues(), equivalentInstances.instanceMap);
        }

        return newArguments.hasEquivalentMatchers(previousArguments);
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
     * @return the expectation
     */
    @Nullable
    Expectation findExpectation(@Nullable Object mock, @NonNull String mockClassDesc, @NonNull String mockNameAndDesc,
            @NonNull Object[] args) {
        boolean isConstructor = mockNameAndDesc.charAt(0) == '<';
        Expectation replayExpectationFound = null;

        // Note: new expectations might get added to the list, so a regular loop would cause a CME:
        // noinspection ForLoopReplaceableByForEach
        for (Expectation expectation : expectations) {
            if (replayExpectationFound != null && expectation.recordPhase == null) {
                continue;
            }

            if (isMatchingInvocation(mock, null, mockClassDesc, mockNameAndDesc, isConstructor, expectation)
                    && expectation.invocation.arguments.isMatch(args, equivalentInstances.instanceMap)) {
                if (expectation.recordPhase == null) {
                    replayExpectationFound = expectation;
                    continue;
                }

                if (isConstructor) {
                    equivalentInstances.registerReplacementInstanceIfApplicable(mock, expectation.invocation);
                }

                return expectation;
            }
        }

        return replayExpectationFound;
    }

    /**
     * Is matching instance.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param matchInstance
     *            the match instance
     * @param expectation
     *            the expectation
     *
     * @return true, if successful
     */
    private boolean isMatchingInstance(@NonNull Object invokedInstance, @Nullable Boolean matchInstance,
            @NonNull Expectation expectation) {
        ExpectedInvocation invocation = expectation.invocation;
        Object invocationInstance = invocation.instance;
        assert invocationInstance != null;

        if (equivalentInstances.isEquivalentInstance(invocationInstance, invokedInstance)) {
            return true;
        }

        if (TestRun.getExecutingTest().isInjectableMock(invokedInstance)
                || (partiallyMockedInstances != null
                        && partiallyMockedInstances.isDynamicMockInstanceOrClass(invokedInstance, invocationInstance))
                || equivalentInstances.areNonEquivalentInstances(invocationInstance, invokedInstance)) {
            return false;
        }

        return (matchInstance == null || !matchInstance) && !invocation.matchInstance && expectation.recordPhase != null
                && !equivalentInstances.replacementMap.containsValue(invocationInstance);
    }
}
