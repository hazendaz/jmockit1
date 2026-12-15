/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * The Class PatternMatcher.
 */
public final class PatternMatcher implements ArgumentMatcher<PatternMatcher> {
    /** The pattern. */
    @NonNull
    private final Pattern pattern;

    /**
     * Instantiates a new pattern matcher.
     *
     * @param regex
     *            the regex
     */
    public PatternMatcher(@NonNull String regex) {
        pattern = Pattern.compile(regex);
    }

    @Override
    public boolean same(@NonNull PatternMatcher other) {
        return pattern == other.pattern;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return argValue instanceof CharSequence && pattern.matcher((CharSequence) argValue).matches();
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("a string matching \"").append(pattern.toString()).append('"');
    }
}
