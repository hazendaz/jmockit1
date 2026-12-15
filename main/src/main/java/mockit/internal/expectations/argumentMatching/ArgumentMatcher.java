/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * An argument matcher for the recording/verification of expectations.
 *
 * @param <M>
 *            the m
 */
public interface ArgumentMatcher<M extends ArgumentMatcher<M>> {
    /**
     * Indicates whether this matcher instance is functionally the same as another one of the same type.
     *
     * @param other
     *            the other
     *
     * @return true, if successful
     */
    boolean same(@NonNull M other);

    /**
     * Evaluates the matcher for the given argument.
     *
     * @param argValue
     *            the arg value
     *
     * @return true, if successful
     */
    boolean matches(@Nullable Object argValue);

    /**
     * Writes a phrase to be part of an error message describing an argument mismatch.
     *
     * @param argumentMismatch
     *            the argument mismatch
     */
    void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch);
}
