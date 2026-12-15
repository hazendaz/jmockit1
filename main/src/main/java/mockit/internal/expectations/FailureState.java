/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class FailureState.
 */
final class FailureState {
    /** The test thread. */
    @NonNull
    private final Thread testThread;
    /** The error thrown in another thread. */
    @Nullable
    private Error errorThrownInAnotherThread;

    /**
     * Holds an error associated to an ExpectedInvocation that is to be reported to the user.
     * <p>
     * This field is also set if and when an unexpected invocation is detected, so that any future invocations in this
     * same phase execution can rethrow the original error instead of throwing a new one, which would hide the original.
     * Such a situation can happen when test code or the code under test contains a "catch" or "finally" block where a
     * mock invocation is made after a previous such invocation in the "try" block already failed.
     */
    @Nullable
    private Error errorThrown;

    /**
     * Instantiates a new failure state.
     */
    FailureState() {
        testThread = Thread.currentThread();
    }

    /**
     * Gets the error thrown in another thread if any.
     *
     * @return the error thrown in another thread if any
     */
    @Nullable
    Error getErrorThrownInAnotherThreadIfAny() {
        return errorThrownInAnotherThread;
    }

    /**
     * Gets the error thrown.
     *
     * @return the error thrown
     */
    @Nullable
    Error getErrorThrown() {
        return errorThrown;
    }

    /**
     * Sets the error thrown.
     *
     * @param error
     *            the error
     */
    void setErrorThrown(@Nullable Error error) {
        errorThrown = error;
    }

    /**
     * Clear error thrown.
     */
    void clearErrorThrown() {
        errorThrown = null;
    }

    /**
     * Report error thrown if any.
     */
    void reportErrorThrownIfAny() {
        if (errorThrown != null) {
            if (testThread == Thread.currentThread()) {
                throw errorThrown;
            }

            errorThrownInAnotherThread = errorThrown;
        }
    }
}
