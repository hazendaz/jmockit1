/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.List;
import java.util.Map;

import mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher;
import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.argumentMatching.ArgumentMismatch;
import mockit.internal.expectations.argumentMatching.EqualityMatcher;
import mockit.internal.expectations.argumentMatching.HamcrestAdapter;
import mockit.internal.expectations.argumentMatching.PredicateMatcher;
import mockit.internal.expectations.argumentMatching.ReflectiveMatcher;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ArgumentValuesAndMatchers.
 */
abstract class ArgumentValuesAndMatchers {
    /** The signature. */
    @NonNull
    final InvocationArguments signature;
    /** The values. */
    Object @NonNull [] values;
    /** The matchers. */
    @Nullable
    List<ArgumentMatcher<?>> matchers;

    /**
     * Instantiates a new argument values and matchers.
     *
     * @param signature
     *            the signature
     * @param values
     *            the values
     */
    ArgumentValuesAndMatchers(@NonNull InvocationArguments signature, Object @NonNull [] values) {
        this.signature = signature;
        this.values = values;
    }

    /**
     * Sets the values with no matchers.
     *
     * @param argsToVerify
     *            the args to verify
     */
    final void setValuesWithNoMatchers(Object @NonNull [] argsToVerify) {
        setValuesAndMatchers(argsToVerify, null);
    }

    /**
     * Prepare for verification.
     *
     * @param argsToVerify
     *            the args to verify
     * @param matchersToUse
     *            the matchers to use
     *
     * @return the object[]
     */
    final Object @NonNull [] prepareForVerification(Object @NonNull [] argsToVerify,
            @Nullable List<ArgumentMatcher<?>> matchersToUse) {
        Object[] replayArgs = values;
        setValuesAndMatchers(argsToVerify, matchersToUse);
        return replayArgs;
    }

    /**
     * Set values and matchers.
     *
     * @param argsToVerify
     *            the args to verify
     * @param matchersToUse
     *            the matchers to use
     */
    final void setValuesAndMatchers(Object @NonNull [] argsToVerify, @Nullable List<ArgumentMatcher<?>> matchersToUse) {
        values = argsToVerify;
        matchers = matchersToUse;
    }

    /**
     * Get argument matcher.
     *
     * @param parameterIndex
     *            the parameter index
     *
     * @return the argument matcher
     */
    @Nullable
    final ArgumentMatcher<?> getArgumentMatcher(@NonNegative int parameterIndex) {
        if (matchers == null) {
            return null;
        }

        ArgumentMatcher<?> matcher = parameterIndex < matchers.size() ? matchers.get(parameterIndex) : null;

        if (matcher == null && parameterIndex < values.length && values[parameterIndex] == null) {
            matcher = AlwaysTrueMatcher.ANY_VALUE;
        }

        return matcher;
    }

    /**
     * Is match.
     *
     * @param replayArgs
     *            the replay args
     * @param instanceMap
     *            the instance map
     *
     * @return true, if successful
     */
    abstract boolean isMatch(Object @NonNull [] replayArgs, @NonNull Map<Object, Object> instanceMap);

    /**
     * Are equal.
     *
     * @param expectedValues
     *            the expected values
     * @param actualValues
     *            the actual values
     * @param count
     *            the count
     * @param instanceMap
     *            the instance map
     *
     * @return true, if successful
     */
    static boolean areEqual(Object @NonNull [] expectedValues, Object @NonNull [] actualValues, @NonNegative int count,
            @NonNull Map<Object, Object> instanceMap) {
        for (int i = 0; i < count; i++) {
            if (isNotEqual(expectedValues[i], actualValues[i], instanceMap)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Is not equal.
     *
     * @param expected
     *            the expected
     * @param actual
     *            the actual
     * @param instanceMap
     *            the instance map
     *
     * @return true, if successful
     */
    private static boolean isNotEqual(@Nullable Object expected, @Nullable Object actual,
            @NonNull Map<Object, Object> instanceMap) {
        if (sameInstance(actual, expected)) {
            return false;
        }
        if (actual == null || expected == null) {
            return true;
        }
        return !sameInstance(expected, instanceMap.get(actual))
                && !EqualityMatcher.areEqualWhenNonNull(actual, expected);
    }

    /**
     * Has equivalent matchers.
     *
     * @param other
     *            the other
     *
     * @return true, if successful
     */
    abstract boolean hasEquivalentMatchers(@NonNull ArgumentValuesAndMatchers other);

    /**
     * Equivalent matches.
     *
     * @param matcher1
     *            the matcher1
     * @param arg1
     *            the arg1
     * @param matcher2
     *            the matcher2
     * @param arg2
     *            the arg2
     *
     * @return true, if successful
     */
    private static boolean equivalentMatches(@NonNull ArgumentMatcher<?> matcher1, @Nullable Object arg1,
            @NonNull ArgumentMatcher<?> matcher2, @Nullable Object arg2) {
        boolean matcher1MatchesArg2 = matcher1.matches(arg2);
        boolean matcher2MatchesArg1 = matcher2.matches(arg1);

        if (arg1 != null && arg2 != null && matcher1MatchesArg2 && matcher2MatchesArg1) {
            return true;
        }

        if (sameInstance(arg1, arg2) && matcher1MatchesArg2 == matcher2MatchesArg1) { // both matchers fail
            ArgumentMismatch desc1 = new ArgumentMismatch();
            matcher1.writeMismatchPhrase(desc1);
            ArgumentMismatch desc2 = new ArgumentMismatch();
            matcher2.writeMismatchPhrase(desc2);
            return desc1.toString().equals(desc2.toString());
        }

        return false;
    }

    /**
     * Index of first value after equivalent matchers.
     *
     * @param <M1>
     *            the m1
     * @param <M2>
     *            the m2
     * @param other
     *            the other
     *
     * @return the int
     */
    @SuppressWarnings("unchecked")
    final <M1 extends ArgumentMatcher<M1>, M2 extends ArgumentMatcher<M2>> int indexOfFirstValueAfterEquivalentMatchers(
            @NonNull ArgumentValuesAndMatchers other) {
        List<ArgumentMatcher<?>> otherMatchers = other.matchers;

        if (hasDifferentAmountOfMatchers(otherMatchers)) {
            return -1;
        }

        // noinspection ConstantConditions
        int m = matchers.size();
        int i;

        for (i = 0; i < m; i++) {
            M1 matcher1 = (M1) matchers.get(i);
            M2 matcher2 = (M2) otherMatchers.get(i);

            if (matcher1 == null || matcher2 == null) {
                if (!EqualityMatcher.areEqual(values[i], other.values[i])) {
                    return -1;
                }
            } else if (!sameInstance(matcher1, matcher2) && (matcher1.getClass() != matcher2.getClass()
                    || (!matcher1.same((M1) matcher2) && areNonEquivalentMatches(other, matcher1, matcher2, i)))) {
                return -1;
            }
        }

        return i;
    }

    /**
     * Has different amount of matchers.
     *
     * @param otherMatchers
     *            the other matchers
     *
     * @return true, if successful
     */
    private boolean hasDifferentAmountOfMatchers(@Nullable List<ArgumentMatcher<?>> otherMatchers) {
        return otherMatchers == null || matchers == null || otherMatchers.size() != matchers.size();
    }

    /**
     * Are non equivalent matches.
     *
     * @param other
     *            the other
     * @param matcher1
     *            the matcher1
     * @param matcher2
     *            the matcher2
     * @param matcherIndex
     *            the matcher index
     *
     * @return true, if successful
     */
    private boolean areNonEquivalentMatches(@NonNull ArgumentValuesAndMatchers other,
            @NonNull ArgumentMatcher<?> matcher1, @NonNull ArgumentMatcher<?> matcher2, @NonNegative int matcherIndex) {
        Class<?> matcherClass = matcher1.getClass();
        return matcherClass == ReflectiveMatcher.class || matcherClass == HamcrestAdapter.class
                || matcherClass == PredicateMatcher.class
                || !equivalentMatches(matcher1, values[matcherIndex], matcher2, other.values[matcherIndex]);
    }

    /**
     * To string.
     *
     * @param parameterTypes
     *            the parameter types
     *
     * @return the string
     */
    @NonNull
    final String toString(@NonNull List<String> parameterTypes) {
        ArgumentMismatch desc = new ArgumentMismatch();
        int parameterCount = values.length;

        if (parameterCount > 0) {
            if (matchers == null) {
                desc.appendFormatted(values);
            } else {
                String sep = "";

                for (int i = 0; i < parameterCount; i++) {
                    ArgumentMatcher<?> matcher = getArgumentMatcher(i);
                    String parameterType = parameterTypes.get(i);
                    desc.append(sep).appendFormatted(parameterType, values[i], matcher);
                    sep = ", ";
                }
            }

            desc.append(')');
        }

        return desc.toString();
    }
}
