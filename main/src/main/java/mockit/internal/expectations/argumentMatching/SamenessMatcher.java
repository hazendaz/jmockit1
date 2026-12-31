/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class SamenessMatcher.
 */
public final class SamenessMatcher implements ArgumentMatcher<SamenessMatcher> {
    /** The object. */
    @Nullable
    private final Object object;

    /**
     * Instantiates a new sameness matcher.
     *
     * @param object
     *            the object
     */
    public SamenessMatcher(@Nullable Object object) {
        this.object = object;
    }

    @Override
    public boolean same(@NonNull SamenessMatcher other) {
        return sameInstance(object, other.object);
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return sameInstance(argValue, object);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("same instance as ").appendFormatted(object);
    }
}
