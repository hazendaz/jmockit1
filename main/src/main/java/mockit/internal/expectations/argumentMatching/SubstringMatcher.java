/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;

/**
 * The Class SubstringMatcher.
 */
abstract class SubstringMatcher implements ArgumentMatcher<SubstringMatcher> {
    /** The substring. */
    @NonNull
    final String substring;

    /**
     * Instantiates a new substring matcher.
     *
     * @param substring
     *            the substring
     */
    SubstringMatcher(@NonNull CharSequence substring) {
        this.substring = substring.toString();
    }

    @Override
    public final boolean same(@NonNull SubstringMatcher other) {
        return substring.equals(other.substring);
    }
}
