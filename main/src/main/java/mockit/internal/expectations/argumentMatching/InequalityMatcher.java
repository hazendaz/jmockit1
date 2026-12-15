/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class InequalityMatcher.
 */
public final class InequalityMatcher extends EqualityMatcher {
    /**
     * Instantiates a new inequality matcher.
     *
     * @param notEqualArg
     *            the not equal arg
     */
    public InequalityMatcher(@Nullable Object notEqualArg) {
        super(notEqualArg);
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return !super.matches(argValue);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("not ").appendFormatted(object);
    }
}
