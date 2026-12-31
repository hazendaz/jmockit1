/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import edu.umd.cs.findbugs.annotations.NonNull;

/** Rethrows the original checked exception from a reflective invocation without wrapping it. */
final class ThrowOfCheckedException {
    /**
     * Instantiates a new throw of checked exception.
     */
    private ThrowOfCheckedException() {
    }

    /**
     * Do throw.
     *
     * @param checkedException
     *            the checked exception
     */
    static void doThrow(@NonNull Exception checkedException) {
        ThrowOfCheckedException.<RuntimeException> rethrow(checkedException);
    }

    /**
     * Rethrow.
     *
     * @param <T>
     *            the t
     * @param cause
     *            the cause
     *
     * @throws T
     *             the t
     */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void rethrow(Throwable cause) throws T {
        throw (T) cause;
    }
}
