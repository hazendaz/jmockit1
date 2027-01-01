/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.Objects;
import java.util.function.Predicate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Retains the original condition for identity comparisons and diagnostics when adapting a method reference.
 *
 * @param <T>
 *            the t
 */
public final class PredicateMatcher<T> implements ArgumentMatcher<PredicateMatcher<T>> {
    /** The predicate. */
    private final Predicate<? super T> predicate;
    /** The source. */
    private final Object source;

    /**
     * Instantiates a new predicate matcher.
     *
     * @param predicate
     *            the predicate
     * @param source
     *            the source
     */
    public PredicateMatcher(@NonNull Predicate<? super T> predicate, @NonNull Object source) {
        this.predicate = Objects.requireNonNull(predicate);
        this.source = source;
    }

    @Override
    public boolean same(@NonNull PredicateMatcher<T> other) {
        return sameInstance(source, other.source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean matches(@Nullable Object argValue) {
        return predicate.test((T) argValue);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch
                .append(sameInstance(source, predicate) ? "a value satisfying the predicate" : source.toString());
    }
}
