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

import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.argumentMatching.CaptureMatcher;
import mockit.internal.expectations.argumentMatching.ClassMatcher;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TestOnlyPhase.
 */
public abstract class TestOnlyPhase extends Phase {
    /** The match instance. */
    boolean matchInstance;
    /** The arg matchers. */
    @Nullable
    List<ArgumentMatcher<?>> argMatchers;
    /** The current expectation. */
    @Nullable
    Expectation currentExpectation;

    /**
     * Instantiates a new test only phase.
     *
     * @param executionState
     *            the execution state
     */
    TestOnlyPhase(@NonNull PhasedExecutionState executionState) {
        super(executionState);
    }

    /**
     * Add arg matcher.
     *
     * @param matcher
     *            the matcher
     */
    public final void addArgMatcher(@NonNull ArgumentMatcher<?> matcher) {
        getArgumentMatchers().add(matcher);
    }

    /**
     * Gets the argument matchers.
     *
     * @return the argument matchers
     */
    @NonNull
    private List<ArgumentMatcher<?>> getArgumentMatchers() {
        if (argMatchers == null) {
            argMatchers = new ArrayList<>();
        }

        return argMatchers;
    }

    /**
     * Move arg matcher.
     *
     * @param originalMatcherIndex
     *            the original matcher index
     * @param toIndex
     *            the to index
     */
    final void moveArgMatcher(@NonNegative int originalMatcherIndex, @NonNegative int toIndex) {
        List<ArgumentMatcher<?>> matchers = getArgumentMatchers();
        int i = getMatcherPositionIgnoringNulls(originalMatcherIndex, matchers);

        for (i--; i < toIndex; i++) {
            matchers.add(i, null);
        }
    }

    /**
     * Get matcher position ignoring nulls.
     *
     * @param originalMatcherIndex
     *            the original matcher index
     * @param matchers
     *            the matchers
     *
     * @return the int
     */
    @NonNegative
    private static int getMatcherPositionIgnoringNulls(@NonNegative int originalMatcherIndex,
            @NonNull List<ArgumentMatcher<?>> matchers) {
        int i = 0;

        for (int matchersFound = 0; matchersFound <= originalMatcherIndex; i++) {
            if (matchers.get(i) != null) {
                matchersFound++;
            }
        }

        return i;
    }

    /**
     * Set expected single argument type.
     *
     * @param parameterIndex
     *            the parameter index
     * @param argumentType
     *            the argument type
     */
    final void setExpectedSingleArgumentType(@NonNegative int parameterIndex, @NonNull Class<?> argumentType) {
        ArgumentMatcher<?> newMatcher = ClassMatcher.create(argumentType);
        getArgumentMatchers().set(parameterIndex, newMatcher);
    }

    /**
     * Set expected multi argument type.
     *
     * @param parameterIndex
     *            the parameter index
     * @param argumentType
     *            the argument type
     */
    final void setExpectedMultiArgumentType(@NonNegative int parameterIndex, @NonNull Class<?> argumentType) {
        CaptureMatcher<?> matcher = (CaptureMatcher<?>) getArgumentMatchers().get(parameterIndex);
        matcher.setExpectedType(argumentType);
    }

    /**
     * Sets the max invocation count.
     *
     * @param maxInvocations
     *            the max invocations
     */
    void setMaxInvocationCount(int maxInvocations) {
        if (currentExpectation != null) {
            int currentMinimum = currentExpectation.constraints.minInvocations;
            int minInvocations = maxInvocations < 0 ? currentMinimum : Math.min(currentMinimum, maxInvocations);
            handleInvocationCountConstraint(minInvocations, maxInvocations);
        }
    }

    /**
     * Handle invocation count constraint.
     *
     * @param minInvocations
     *            the min invocations
     * @param maxInvocations
     *            the max invocations
     */
    abstract void handleInvocationCountConstraint(int minInvocations, int maxInvocations);

    /**
     * Is enum element.
     *
     * @param mock
     *            the mock
     *
     * @return true, if successful
     */
    static boolean isEnumElement(@NonNull Object mock) {
        Object[] enumElements = mock.getClass().getEnumConstants();

        if (enumElements != null) {
            for (Object enumElement : enumElements) {
                if (sameInstance(enumElement, mock)) {
                    return true;
                }
            }
        }

        return false;
    }
}
