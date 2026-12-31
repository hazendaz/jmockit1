/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Array;

/**
 * The Class EqualityMatcher.
 */
public class EqualityMatcher implements ArgumentMatcher<EqualityMatcher> {
    /** The object. */
    @Nullable
    final Object object;

    /**
     * Instantiates a new equality matcher.
     *
     * @param equalArg
     *            the equal arg
     */
    EqualityMatcher(@Nullable Object equalArg) {
        object = equalArg;
    }

    @Override
    public final boolean same(@NonNull EqualityMatcher other) {
        return sameInstance(object, other.object);
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return areEqual(argValue, object);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.appendFormatted(object);
    }

    /**
     * Are equal.
     *
     * @param o1
     *            the o1
     * @param o2
     *            the o2
     *
     * @return true, if successful
     */
    public static boolean areEqual(@Nullable Object o1, @Nullable Object o2) {
        if (o1 == null) {
            return o2 == null;
        }

        return o2 != null && (sameInstance(o1, o2) || areEqualWhenNonNull(o1, o2));
    }

    /**
     * Are equal when non null.
     *
     * @param o1
     *            the o1
     * @param o2
     *            the o2
     *
     * @return true, if successful
     */
    public static boolean areEqualWhenNonNull(@NonNull Object o1, @NonNull Object o2) {
        if (isArray(o1)) {
            return isArray(o2) && areArraysEqual(o1, o2);
        }

        return o1.equals(o2);
    }

    /**
     * Is array.
     *
     * @param o
     *            the o
     *
     * @return true, if successful
     */
    private static boolean isArray(@NonNull Object o) {
        return o.getClass().isArray();
    }

    /**
     * Are arrays equal.
     *
     * @param array1
     *            the array1
     * @param array2
     *            the array2
     *
     * @return true, if successful
     */
    private static boolean areArraysEqual(@NonNull Object array1, @NonNull Object array2) {
        int length1 = Array.getLength(array1);

        if (length1 != Array.getLength(array2)) {
            return false;
        }

        for (int i = 0; i < length1; i++) {
            Object value1 = Array.get(array1, i);
            Object value2 = Array.get(array2, i);

            if (!areEqual(value1, value2)) {
                return false;
            }
        }

        return true;
    }
}
