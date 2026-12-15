/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * The Class SequenceOfReturnValues.
 */
final class SequenceOfReturnValues {
    /** The expectation. */
    @NonNull
    private final Expectation expectation;
    /** The return type. */
    @NonNull
    private final Class<?> returnType;
    /** The first value. */
    @Nullable
    private final Object firstValue;
    /** The remaining values. */
    @NonNull
    private final Object[] remainingValues;

    /**
     * Instantiates a new sequence of return values.
     *
     * @param expectation
     *            the expectation
     * @param firstValue
     *            the first value
     * @param remainingValues
     *            the remaining values
     */
    SequenceOfReturnValues(@NonNull Expectation expectation, @Nullable Object firstValue,
            @NonNull Object[] remainingValues) {
        this.expectation = expectation;
        returnType = expectation.getReturnType();
        this.firstValue = firstValue;
        this.remainingValues = remainingValues;
    }

    /**
     * Add result with sequence of values.
     *
     * @return true, if successful
     */
    boolean addResultWithSequenceOfValues() {
        boolean added = false;

        if (returnType != void.class) {
            if (returnType.isArray()) {
                added = addValuesInArrayIfApplicable();
            } else if (Iterator.class.isAssignableFrom(returnType)) {
                added = addValuesInIteratorIfApplicable();
            } else if (Iterable.class.isAssignableFrom(returnType)) {
                added = addValuesInIterableIfApplicable();
            }
        }

        return added;
    }

    /**
     * Add values in array if applicable.
     *
     * @return true, if successful
     */
    private boolean addValuesInArrayIfApplicable() {
        if (firstValue == null || !firstValue.getClass().isArray()) {
            addArrayAsReturnValue();
            return true;
        }

        return false;
    }

    /**
     * Add array as return value.
     */
    private void addArrayAsReturnValue() {
        Class<?> elementType = returnType.getComponentType();
        int n = 1 + remainingValues.length;
        Object values = Array.newInstance(elementType, n);
        setArrayElement(elementType, values, 0, firstValue);

        for (int i = 1; i < n; i++) {
            setArrayElement(elementType, values, i, remainingValues[i - 1]);
        }

        expectation.getResults().addReturnValue(values);
    }

    /**
     * Set array element.
     *
     * @param elementType
     *            the element type
     * @param array
     *            the array
     * @param index
     *            the index
     * @param value
     *            the value
     */
    private static void setArrayElement(Class<?> elementType, Object array, int index, @Nullable Object value) {
        Object arrayValue = value;

        if (value != null) {
            if (elementType == byte.class || elementType == Byte.class) {
                arrayValue = ((Number) value).byteValue();
            } else if (elementType == short.class || elementType == Short.class) {
                arrayValue = ((Number) value).shortValue();
            }
        }

        Array.set(array, index, arrayValue);
    }

    /**
     * Add values in iterator if applicable.
     *
     * @return true, if successful
     */
    private boolean addValuesInIteratorIfApplicable() {
        if (firstValue == null || !Iterator.class.isAssignableFrom(firstValue.getClass())) {
            List<Object> values = new ArrayList<>(1 + remainingValues.length);
            addAllValues(values);
            expectation.getResults().addReturnValue(values.iterator());
            return true;
        }

        return false;
    }

    /**
     * Add all values.
     *
     * @param values
     *            the values
     */
    private void addAllValues(@NonNull Collection<Object> values) {
        values.add(firstValue);
        Collections.addAll(values, remainingValues);
    }

    /**
     * Add values in iterable if applicable.
     *
     * @return true, if successful
     */
    private boolean addValuesInIterableIfApplicable() {
        if (firstValue == null || !Iterable.class.isAssignableFrom(firstValue.getClass())) {
            Collection<Object> values;

            if (returnType.isAssignableFrom(List.class)) {
                values = new ArrayList<>(1 + remainingValues.length);
            } else if (returnType.isAssignableFrom(Set.class)) {
                values = new LinkedHashSet<>(1 + remainingValues.length);
            } else if (returnType.isAssignableFrom(SortedSet.class)) {
                values = new TreeSet<>();
            } else {
                return false;
            }

            addReturnValues(values);
            return true;
        }

        return false;
    }

    /**
     * Add return values.
     *
     * @param values
     *            the values
     */
    private void addReturnValues(@NonNull Collection<Object> values) {
        addAllValues(values);
        expectation.getResults().addReturnValue(values);
    }
}
