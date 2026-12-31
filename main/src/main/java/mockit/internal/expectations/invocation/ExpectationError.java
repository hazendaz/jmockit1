/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.internal.util.StackTrace;

/**
 * The Class ExpectationError.
 */
final class ExpectationError extends AssertionError {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The message. */
    private String message;

    /**
     * Instantiates a new expectation error.
     */
    ExpectationError() {
    }

    @NonNull
    @Override
    @SuppressWarnings("OverrideThrowableToString") // Keep the failure text free of internal exception class names.
    public String toString() {
        return message;
    }

    /**
     * Define cause.
     *
     * @param title
     *            the title
     * @param error
     *            the error
     */
    void defineCause(@NonNull String title, @NonNull Throwable error) {
        message = title;
        StackTrace.filterStackTrace(this);
        error.initCause(this);
    }
}
