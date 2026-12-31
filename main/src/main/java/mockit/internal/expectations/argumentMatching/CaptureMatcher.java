/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;

/**
 * The Class CaptureMatcher.
 *
 * @param <T>
 *            the t
 */
public final class CaptureMatcher<T> implements ArgumentMatcher<CaptureMatcher<T>> {
    /** The value holder. */
    @NonNull
    private final List<T> valueHolder;
    /** The expected type. */
    @Nullable
    private Class<?> expectedType;

    /**
     * Instantiates a new capture matcher.
     *
     * @param valueHolder
     *            the value holder
     */
    public CaptureMatcher(@NonNull List<T> valueHolder) {
        this.valueHolder = valueHolder;
    }

    /**
     * Sets the expected type.
     *
     * @param expectedType
     *            the expected type
     */
    public void setExpectedType(@NonNull Class<?> expectedType) {
        this.expectedType = expectedType;
    }

    @Override
    public boolean same(@NonNull CaptureMatcher<T> other) {
        return false;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        if (expectedType == null || expectedType.isInstance(argValue)
                || (argValue == null && !expectedType.isPrimitive())) {
            // noinspection unchecked
            valueHolder.add((T) argValue);
        }

        return true;
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
    }
}
