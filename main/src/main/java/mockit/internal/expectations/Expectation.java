/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.expectations.invocation.ExpectedInvocation;
import mockit.internal.expectations.invocation.InvocationConstraints;
import mockit.internal.expectations.invocation.InvocationResults;
import mockit.internal.expectations.invocation.ReturnTypeConversion;
import mockit.internal.util.TypeDescriptor;

/**
 * The Class Expectation.
 */
final class Expectation {
    /** The record phase. */
    @Nullable
    final RecordPhase recordPhase;
    /** The invocation. */
    @NonNull
    final ExpectedInvocation invocation;
    /** The constraints. */
    @NonNull
    final InvocationConstraints constraints;
    /** The results. */
    @Nullable
    private InvocationResults results;
    /** The executed real implementation. */
    boolean executedRealImplementation;

    /**
     * Instantiates a new expectation.
     *
     * @param invocation
     *            the invocation
     */
    Expectation(@NonNull ExpectedInvocation invocation) {
        recordPhase = null;
        this.invocation = invocation;
        constraints = new InvocationConstraints(true);
    }

    /**
     * Instantiates a new expectation.
     *
     * @param recordPhase
     *            the record phase
     * @param invocation
     *            the invocation
     * @param nonStrict
     *            the non strict
     */
    Expectation(@NonNull RecordPhase recordPhase, @NonNull ExpectedInvocation invocation, boolean nonStrict) {
        this.recordPhase = recordPhase;
        this.invocation = invocation;
        constraints = new InvocationConstraints(nonStrict);
    }

    /**
     * Gets the results.
     *
     * @return the results
     */
    @NonNull
    InvocationResults getResults() {
        if (results == null) {
            results = new InvocationResults(invocation, constraints);
        }

        return results;
    }

    /**
     * Produce result.
     *
     * @param invokedObject
     *            the invoked object
     * @param invocationArgs
     *            the invocation args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    Object produceResult(@Nullable Object invokedObject, @NonNull Object[] invocationArgs) throws Throwable {
        if (results == null) {
            return invocation.getDefaultValueForReturnType();
        }

        return results.produceResult(invokedObject, invocationArgs);
    }

    /**
     * Gets the return type.
     *
     * @return the return type
     */
    @NonNull
    Class<?> getReturnType() {
        String resolvedReturnType = invocation.getSignatureWithResolvedReturnType();
        return TypeDescriptor.getReturnType(resolvedReturnType);
    }

    /**
     * Add sequence of return values.
     *
     * @param values
     *            the values
     */
    void addSequenceOfReturnValues(@NonNull Object[] values) {
        int n = values.length - 1;
        Object firstValue = values[0];
        Object[] remainingValues = new Object[n];
        System.arraycopy(values, 1, remainingValues, 0, n);

        InvocationResults sequence = getResults();

        if (!new SequenceOfReturnValues(this, firstValue, remainingValues).addResultWithSequenceOfValues()) {
            sequence.addReturnValue(firstValue);
            sequence.addReturnValues(remainingValues);
        }
    }

    /**
     * Add result.
     *
     * @param value
     *            the value
     */
    @SuppressWarnings("UnnecessaryFullyQualifiedName")
    void addResult(@Nullable Object value) {
        InvocationResults invocationResults = getResults();

        if (value == null) {
            invocationResults.addReturnValueResult(null);
        } else if (value instanceof Throwable) {
            invocationResults.addThrowable((Throwable) value);
        } else if (value instanceof mockit.Delegate) {
            invocationResults.addDelegatedResult((mockit.Delegate<?>) value);
        } else if (invocation.isConstructor()) {
            throw new IllegalArgumentException("Invalid assignment to result field for constructor expectation");
        } else {
            Class<?> rt = getReturnType();

            if (rt.isInstance(value)) {
                invocationResults.addReturnValueResult(value);
            } else {
                new ReturnTypeConversion(invocation, invocationResults, rt, value).addConvertedValue();
            }
        }
    }

    /**
     * Verify constraints.
     *
     * @param replayInvocation
     *            the replay invocation
     * @param replayArgs
     *            the replay args
     * @param minInvocations
     *            the min invocations
     * @param maxInvocations
     *            the max invocations
     *
     * @return the error
     */
    @Nullable
    Error verifyConstraints(@NonNull ExpectedInvocation replayInvocation, @NonNull Object[] replayArgs,
            int minInvocations, int maxInvocations) {
        Error error = verifyConstraints(minInvocations);

        if (error != null) {
            return error;
        }

        return constraints.verifyUpperLimit(replayInvocation, replayArgs, maxInvocations);
    }

    /**
     * Verify constraints.
     *
     * @param minInvocations
     *            the min invocations
     *
     * @return the error
     */
    @Nullable
    Error verifyConstraints(int minInvocations) {
        return constraints.verifyLowerLimit(invocation, minInvocations);
    }
}
