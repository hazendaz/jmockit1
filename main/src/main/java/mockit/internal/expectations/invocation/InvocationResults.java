/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.Iterator;

import mockit.Delegate;
import mockit.internal.expectations.invocation.InvocationResult.DeferredResults;
import mockit.internal.expectations.invocation.InvocationResult.ReturnValueResult;
import mockit.internal.expectations.invocation.InvocationResult.ThrowableResult;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class InvocationResults.
 */
public final class InvocationResults {
    /** The invocation. */
    @NonNull
    private final ExpectedInvocation invocation;
    /** The constraints. */
    @NonNull
    private final InvocationConstraints constraints;
    /** The current result. */
    @Nullable
    private InvocationResult currentResult;
    /** The last result. */
    @Nullable
    private InvocationResult lastResult;
    /** The result count. */
    @NonNegative
    private int resultCount;

    /**
     * Instantiates a new invocation results.
     *
     * @param invocation
     *            the invocation
     * @param constraints
     *            the constraints
     */
    public InvocationResults(@NonNull ExpectedInvocation invocation, @NonNull InvocationConstraints constraints) {
        this.invocation = invocation;
        this.constraints = constraints;
    }

    /**
     * Add return value.
     *
     * @param value
     *            the value
     */
    public void addReturnValue(@Nullable Object value) {
        if (value instanceof Delegate) {
            addDelegatedResult((Delegate<?>) value);
        } else {
            addNewReturnValueResult(value);
        }
    }

    /**
     * Add delegated result.
     *
     * @param delegate
     *            the delegate
     */
    public void addDelegatedResult(@NonNull Delegate<?> delegate) {
        InvocationResult result = new DelegatedResult(invocation, delegate);
        addResult(result);
    }

    /**
     * Add new return value result.
     *
     * @param value
     *            the value
     */
    private void addNewReturnValueResult(@Nullable Object value) {
        InvocationResult result = new ReturnValueResult(value);
        addResult(result);
    }

    /**
     * Add return value result.
     *
     * @param value
     *            the value
     */
    public void addReturnValueResult(@Nullable Object value) {
        addNewReturnValueResult(value);
    }

    /**
     * Add return values.
     *
     * @param values
     *            the values
     */
    public void addReturnValues(@NonNull Object... values) {
        for (Object value : values) {
            addReturnValue(value);
        }
    }

    /**
     * Add results.
     *
     * @param array
     *            the array
     */
    void addResults(@NonNull Object array) {
        int n = Array.getLength(array);

        for (int i = 0; i < n; i++) {
            Object value = Array.get(array, i);
            addConsecutiveResult(value);
        }
    }

    /**
     * Add consecutive result.
     *
     * @param result
     *            the result
     */
    private void addConsecutiveResult(@Nullable Object result) {
        if (result instanceof Throwable) {
            addThrowable((Throwable) result);
        } else {
            addReturnValue(result);
        }
    }

    /**
     * Add results.
     *
     * @param values
     *            the values
     */
    void addResults(@NonNull Iterable<?> values) {
        for (Object value : values) {
            addConsecutiveResult(value);
        }
    }

    /**
     * Add deferred results.
     *
     * @param values
     *            the values
     */
    void addDeferredResults(@NonNull Iterator<?> values) {
        InvocationResult result = new DeferredResults(values);
        addResult(result);
        constraints.setUnlimitedMaxInvocations();
    }

    /**
     * Add throwable.
     *
     * @param t
     *            the t
     */
    public void addThrowable(@NonNull Throwable t) {
        addResult(new ThrowableResult(t));
    }

    /**
     * Add result.
     *
     * @param result
     *            the result
     */
    private void addResult(@NonNull InvocationResult result) {
        resultCount++;
        constraints.adjustMaxInvocations(resultCount);

        if (currentResult == null) {
            currentResult = result;
        } else {
            assert lastResult != null;
            lastResult.next = result;
        }

        lastResult = result;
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
    public Object produceResult(@Nullable Object invokedObject, @NonNull Object[] invocationArgs) throws Throwable {
        InvocationResult resultToBeProduced = currentResult;

        if (resultToBeProduced == null) {
            return null;
        }

        InvocationResult nextResult = resultToBeProduced.next;

        if (nextResult != null) {
            currentResult = nextResult;
        }

        return resultToBeProduced.produceResult(invokedObject, invocation, constraints, invocationArgs);
    }
}
