/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;

/**
 * Thrown to indicate that one or more unexpected invocations occurred during the test.
 */
public final class UnexpectedInvocation extends Error {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /**
     * Instantiates a new unexpected invocation.
     *
     * @param detailMessage
     *            the detail message
     */
    public UnexpectedInvocation(@NonNull String detailMessage) {
        super(detailMessage);
    }

    @Override
    @SuppressWarnings("OverrideThrowableToString") // Keep the failure text free of internal exception class names.
    public String toString() {
        return getMessage();
    }
}
