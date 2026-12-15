/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.Map;

import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.argumentMatching.EqualityMatcher;
import mockit.internal.expectations.argumentMatching.LenientEqualityMatcher;

/**
 * The Class ArgumentValuesAndMatchersWithoutVarargs.
 */
final class ArgumentValuesAndMatchersWithoutVarargs extends ArgumentValuesAndMatchers {
    /**
     * Instantiates a new argument values and matchers without varargs.
     *
     * @param signature
     *            the signature
     * @param values
     *            the values
     */
    ArgumentValuesAndMatchersWithoutVarargs(@NonNull InvocationArguments signature, @NonNull Object[] values) {
        super(signature, values);
    }

    @Override
    boolean isMatch(@NonNull Object[] replayArgs, @NonNull Map<Object, Object> instanceMap) {
        if (matchers == null) {
            return areEqual(values, replayArgs, replayArgs.length, instanceMap);
        }

        for (int i = 0; i < replayArgs.length; i++) {
            Object actual = replayArgs[i];
            ArgumentMatcher<?> expected = getArgumentMatcher(i);

            if (expected == null) {
                Object arg = values[i];
                if (arg == null) {
                    continue;
                }
                expected = new LenientEqualityMatcher(arg, instanceMap);
            }

            if (!expected.matches(actual)) {
                return false;
            }
        }

        return true;
    }

    @Override
    boolean hasEquivalentMatchers(@NonNull ArgumentValuesAndMatchers other) {
        @SuppressWarnings("unchecked")
        int i = indexOfFirstValueAfterEquivalentMatchers(other);

        if (i < 0) {
            return false;
        }

        while (i < values.length) {
            if (!EqualityMatcher.areEqual(values[i], other.values[i])) {
                return false;
            }

            i++;
        }

        return true;
    }
}
