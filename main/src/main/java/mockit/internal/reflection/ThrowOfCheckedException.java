/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.InvocationTargetException;

/**
 * The Class ThrowOfCheckedException.
 */
@SuppressWarnings("UtilityClassWithoutPrivateConstructor")
final class ThrowOfCheckedException {
    /** The exception to throw. */
    private static Exception exceptionToThrow;

    /**
     * Instantiates a new throw of checked exception.
     *
     * @throws Exception
     *             the exception
     */
    ThrowOfCheckedException() throws Exception {
        throw exceptionToThrow;
    }

    /**
     * Do throw.
     *
     * @param checkedException
     *            the checked exception
     */
    static synchronized void doThrow(@NonNull Exception checkedException) {
        exceptionToThrow = checkedException;
        try {
            ThrowOfCheckedException.class.getDeclaredConstructor().newInstance();
        } catch (InvocationTargetException e) {
            rethrow(e.getCause());
        } catch (ReflectiveOperationException ignore) {
        }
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
