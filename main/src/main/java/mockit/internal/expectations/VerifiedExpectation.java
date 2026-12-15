/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;

import mockit.internal.expectations.argumentMatching.ArgumentMatcher;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class VerifiedExpectation.
 */
final class VerifiedExpectation {
    /** The expectation. */
    @NonNull
    final Expectation expectation;
    /** The arguments. */
    @NonNull
    final Object[] arguments;
    /** The arg matchers. */
    @Nullable
    final List<ArgumentMatcher<?>> argMatchers;
    /** The replay index. */
    private final int replayIndex;

    /**
     * Instantiates a new verified expectation.
     *
     * @param expectation
     *            the expectation
     * @param arguments
     *            the arguments
     * @param argMatchers
     *            the arg matchers
     * @param replayIndex
     *            the replay index
     */
    VerifiedExpectation(@NonNull Expectation expectation, @NonNull Object[] arguments,
            @Nullable List<ArgumentMatcher<?>> argMatchers, int replayIndex) {
        this.expectation = expectation;
        this.arguments = arguments;
        this.argMatchers = argMatchers;
        this.replayIndex = replayIndex;
    }

    /**
     * Matches replay index.
     *
     * @param expectationIndex
     *            the expectation index
     *
     * @return true, if successful
     */
    boolean matchesReplayIndex(@NonNegative int expectationIndex) {
        return replayIndex < 0 || replayIndex == expectationIndex;
    }

    /**
     * Capture new instance.
     *
     * @return the object
     */
    @Nullable
    Object captureNewInstance() {
        return expectation.invocation.instance;
    }
}
