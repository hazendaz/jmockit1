/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class NonNullityMatcher.
 */
public final class NonNullityMatcher implements ArgumentMatcher<NonNullityMatcher> {
    /** The instance. */
    public static final ArgumentMatcher<?> INSTANCE = new NonNullityMatcher();

    /**
     * Instantiates a new non nullity matcher.
     */
    private NonNullityMatcher() {
    }

    @Override
    public boolean same(@NonNull NonNullityMatcher other) {
        return true;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return argValue != null;
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("not null");
    }
}
