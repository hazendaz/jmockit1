/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

/**
 * The Class VisitInterruptedException.
 */
final class VisitInterruptedException extends RuntimeException {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The instance. */
    @SuppressWarnings("StaticAssignmentOfThrowable")
    static final VisitInterruptedException INSTANCE = new VisitInterruptedException();

    /**
     * Instantiates a new visit interrupted exception.
     */
    public VisitInterruptedException() {
        super(null, null, false, false);
        // Do not allow 'public' instantiation.
    }
}
