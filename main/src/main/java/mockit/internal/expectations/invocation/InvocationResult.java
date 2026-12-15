/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.Iterator;

/**
 * The Class InvocationResult.
 */
class InvocationResult {
    /** The next. */
    InvocationResult next;

    /**
     * Instantiates a new invocation result.
     */
    InvocationResult() {
    }

    /**
     * Produce result.
     *
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    Object produceResult(@NonNull Object[] args) throws Throwable {
        return null;
    }

    /**
     * Produce result.
     *
     * @param invokedObject
     *            the invoked object
     * @param invocation
     *            the invocation
     * @param constraints
     *            the constraints
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    Object produceResult(@Nullable Object invokedObject, @NonNull ExpectedInvocation invocation,
            @NonNull InvocationConstraints constraints, @NonNull Object[] args) throws Throwable {
        return produceResult(args);
    }

    /**
     * The Class ReturnValueResult.
     */
    static final class ReturnValueResult extends InvocationResult {
        /** The return value. */
        @Nullable
        private final Object returnValue;

        /**
         * Instantiates a new return value result.
         *
         * @param returnValue
         *            the return value
         */
        ReturnValueResult(@Nullable Object returnValue) {
            this.returnValue = returnValue;
        }

        @Nullable
        @Override
        Object produceResult(@NonNull Object[] args) {
            return returnValue;
        }
    }

    /**
     * The Class ThrowableResult.
     */
    static final class ThrowableResult extends InvocationResult {
        /** The throwable. */
        @NonNull
        private final Throwable throwable;

        /**
         * Instantiates a new throwable result.
         *
         * @param throwable
         *            the throwable
         */
        ThrowableResult(@NonNull Throwable throwable) {
            this.throwable = throwable;
        }

        @NonNull
        @Override
        Object produceResult(@NonNull Object[] args) throws Throwable {
            throwable.fillInStackTrace();
            throw throwable;
        }
    }

    /**
     * The Class DeferredResults.
     */
    static final class DeferredResults extends InvocationResult {
        /** The values. */
        @NonNull
        private final Iterator<?> values;

        /**
         * Instantiates a new deferred results.
         *
         * @param values
         *            the values
         */
        DeferredResults(@NonNull Iterator<?> values) {
            this.values = values;
        }

        @Nullable
        @Override
        Object produceResult(@NonNull Object[] args) throws Throwable {
            Object nextValue = values.hasNext() ? values.next() : null;

            if (nextValue instanceof Throwable) {
                Throwable t = (Throwable) nextValue;
                t.fillInStackTrace();
                throw t;
            }

            return nextValue;
        }
    }
}
