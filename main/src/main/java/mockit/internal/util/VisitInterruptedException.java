/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

/**
 * The Class VisitInterruptedException.
 */
public final class VisitInterruptedException extends RuntimeException {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The instance. */
    @SuppressWarnings("StaticAssignmentOfThrowable")
    public static final VisitInterruptedException INSTANCE = new VisitInterruptedException();

    /**
     * Instantiates a new visit interrupted exception.
     */
    private VisitInterruptedException() {
        super(null, null, false, false);
    }
}
