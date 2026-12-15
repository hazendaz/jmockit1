/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class InvocationConstraints.
 */
public final class InvocationConstraints {
    /** The min invocations. */
    public int minInvocations;
    /** The max invocations. */
    private int maxInvocations;
    /** The invocation count. */
    @NonNegative
    public int invocationCount;

    /**
     * Instantiates a new invocation constraints.
     *
     * @param nonStrictInvocation
     *            the non strict invocation
     */
    public InvocationConstraints(boolean nonStrictInvocation) {
        setLimits(nonStrictInvocation ? 0 : 1, -1);
    }

    /**
     * Set limits.
     *
     * @param minInvocations
     *            the min invocations
     * @param maxInvocations
     *            the max invocations
     */
    public void setLimits(int minInvocations, int maxInvocations) {
        this.minInvocations = minInvocations;
        this.maxInvocations = maxInvocations;
    }

    /**
     * Adjust max invocations.
     *
     * @param expectedInvocationCount
     *            the expected invocation count
     */
    void adjustMaxInvocations(@NonNegative int expectedInvocationCount) {
        if (maxInvocations > 0 && maxInvocations < expectedInvocationCount) {
            maxInvocations = expectedInvocationCount;
        }
    }

    /**
     * Set unlimited max invocations.
     */
    void setUnlimitedMaxInvocations() {
        maxInvocations = -1;
    }

    /**
     * Increment invocation count.
     */
    public void incrementInvocationCount() {
        invocationCount++;
    }

    /**
     * Checks if is invocation count less than minimum expected.
     *
     * @return true, if successful
     */
    public boolean isInvocationCountLessThanMinimumExpected() {
        return invocationCount < minInvocations;
    }

    /**
     * Checks if is invocation count more than maximum expected.
     *
     * @return true, if successful
     */
    public boolean isInvocationCountMoreThanMaximumExpected() {
        return maxInvocations >= 0 && invocationCount > maxInvocations;
    }

    /**
     * Verify lower limit.
     *
     * @param invocation
     *            the invocation
     * @param lowerLimit
     *            the lower limit
     *
     * @return the error
     */
    @Nullable
    public Error verifyLowerLimit(@NonNull ExpectedInvocation invocation, int lowerLimit) {
        if (invocationCount < lowerLimit) {
            int missingInvocations = lowerLimit - invocationCount;
            return invocation.errorForMissingInvocations(missingInvocations, List.of());
        }

        return null;
    }

    /**
     * Verify upper limit.
     *
     * @param invocation
     *            the invocation
     * @param replayArgs
     *            the replay args
     * @param upperLimit
     *            the upper limit
     *
     * @return the error
     */
    @Nullable
    public Error verifyUpperLimit(@NonNull ExpectedInvocation invocation, @NonNull Object[] replayArgs,
            int upperLimit) {
        if (upperLimit >= 0) {
            int unexpectedInvocations = invocationCount - upperLimit;

            if (unexpectedInvocations > 0) {
                return invocation.errorForUnexpectedInvocations(replayArgs, unexpectedInvocations);
            }
        }

        return null;
    }

    /**
     * Error for missing expectations.
     *
     * @param invocation
     *            the invocation
     * @param nonMatchingInvocations
     *            the non matching invocations
     *
     * @return the error
     */
    @NonNull
    public Error errorForMissingExpectations(@NonNull ExpectedInvocation invocation,
            @NonNull List<ExpectedInvocation> nonMatchingInvocations) {
        return invocation.errorForMissingInvocations(minInvocations - invocationCount, nonMatchingInvocations);
    }
}
