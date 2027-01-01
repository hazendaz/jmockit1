/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import static mockit.internal.reflection.ConstructorReflection.newInstanceUsingPublicConstructorIfAvailable;
import static mockit.internal.reflection.MethodReflection.JAVA_LANG;
import static mockit.internal.reflection.MethodReflection.invokePublicIfAvailable;
import static mockit.internal.util.Utilities.JAVA8;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.lang.reflect.Array;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Stream;

import mockit.internal.util.AutoBoxing;
import mockit.internal.util.MethodFormatter;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ReturnTypeConversion.
 */
public final class ReturnTypeConversion {
    /** The string. */
    private static final Class<?>[] STRING = { String.class };

    /** The invocation. */
    @NonNull
    private ExpectedInvocation invocation;
    /** The invocation results. */
    @Nullable
    private final InvocationResults invocationResults;
    /** The return type. */
    @NonNull
    private final Class<?> returnType;
    /** The value to return. */
    @NonNull
    private final Object valueToReturn;

    /**
     * Instantiates a new return type conversion.
     *
     * @param invocation
     *            the invocation
     * @param invocationResults
     *            the invocation results
     * @param returnType
     *            the return type
     * @param value
     *            the value
     */
    public ReturnTypeConversion(@NonNull ExpectedInvocation invocation, @NonNull InvocationResults invocationResults,
            @NonNull Class<?> returnType, @NonNull Object value) {
        this.invocation = invocation;
        this.invocationResults = invocationResults;
        this.returnType = returnType;
        valueToReturn = value;
    }

    /**
     * Instantiates a new return type conversion.
     *
     * @param invocation
     *            the invocation
     * @param returnType
     *            the return type
     * @param value
     *            the value
     */
    ReturnTypeConversion(@NonNull ExpectedInvocation invocation, @NonNull Class<?> returnType, @NonNull Object value) {
        this.invocation = invocation;
        invocationResults = null;
        this.returnType = returnType;
        valueToReturn = value;
    }

    /**
     * Gets the converted value.
     *
     * @return the converted value
     */
    @NonNull
    Object getConvertedValue() {
        Class<?> wrapperType = getWrapperType();
        Class<?> valueType = valueToReturn.getClass();

        if (valueType == wrapperType) {
            return valueToReturn;
        }

        if (wrapperType != null && AutoBoxing.isWrapperOfPrimitiveType(valueType)) {
            return getPrimitiveValueConvertingAsNeeded(wrapperType);
        }

        throw newIncompatibleTypesException();
    }

    /**
     * Gets the wrapper type.
     *
     * @return the wrapper type
     */
    @Nullable
    private Class<?> getWrapperType() {
        return AutoBoxing.isWrapperOfPrimitiveType(returnType) ? returnType : AutoBoxing.getWrapperType(returnType);
    }

    /**
     * Add converted value.
     */
    public void addConvertedValue() {
        Class<?> wrapperType = getWrapperType();
        Class<?> valueType = valueToReturn.getClass();

        if (valueType == wrapperType) {
            addReturnValue(valueToReturn);
        } else if (wrapperType != null && AutoBoxing.isWrapperOfPrimitiveType(valueType)) {
            addPrimitiveValueConvertingAsNeeded(wrapperType);
        } else {
            boolean valueIsArray = valueType.isArray();

            if (valueIsArray || valueToReturn instanceof Iterable<?> || valueToReturn instanceof Iterator<?>) {
                assert invocationResults != null;
                new MultiValuedConversion(invocationResults, returnType, valueToReturn)
                        .addMultiValuedResultBasedOnTheReturnType(valueIsArray);
            } else if (wrapperType != null) {
                throw newIncompatibleTypesException();
            } else {
                addResultFromSingleValue();
            }
        }
    }

    /**
     * Add return value.
     *
     * @param returnValue
     *            the return value
     */
    private void addReturnValue(@NonNull Object returnValue) {
        assert invocationResults != null;
        invocationResults.addReturnValueResult(returnValue);
    }

    /**
     * Add primitive value converting as needed.
     *
     * @param targetType
     *            the target type
     */
    private void addPrimitiveValueConvertingAsNeeded(@NonNull Class<?> targetType) {
        Object convertedValue = getPrimitiveValueConvertingAsNeeded(targetType);
        addReturnValue(convertedValue);
    }

    /**
     * Add result from single value.
     */
    private void addResultFromSingleValue() {
        if (returnType == Object.class) {
            addReturnValue(valueToReturn);
        } else if (returnType == void.class) {
            throw newIncompatibleTypesException();
        } else if (addByteArrayIfApplicable()) {
            // Do nothing
        } else if (returnType.isArray()) {
            addArray();
        } else if (returnType.isAssignableFrom(ListIterator.class)) {
            addListIterator();
        } else if (addCollectionWithSingleElement() || (JAVA8 && addJava8ObjectIfApplicable())) {
            // Do nothing
        } else if (valueToReturn instanceof CharSequence) {
            addCharSequence((CharSequence) valueToReturn);
        } else {
            addPrimitiveValue();
        }
    }

    /**
     * New incompatible types exception.
     *
     * @return the illegal argument exception
     */
    @NonNull
    private IllegalArgumentException newIncompatibleTypesException() {
        String valueTypeName = JAVA_LANG.matcher(valueToReturn.getClass().getName()).replaceAll("");
        String returnTypeName = JAVA_LANG.matcher(returnType.getName()).replaceAll("");

        MethodFormatter methodDesc = new MethodFormatter(invocation.getClassDesc(),
                invocation.getMethodNameAndDescription());
        String msg = "Value of type " + valueTypeName + " incompatible with return type " + returnTypeName + " of "
                + methodDesc;

        return new IllegalArgumentException(msg);
    }

    /**
     * Add array.
     */
    private void addArray() {
        Object array = Array.newInstance(returnType.getComponentType(), 1);
        Array.set(array, 0, valueToReturn);
        addReturnValue(array);
    }

    /**
     * Add list iterator.
     */
    private void addListIterator() {
        List<Object> l = new ArrayList<>(1);
        l.add(valueToReturn);
        ListIterator<Object> iterator = l.listIterator();
        addReturnValue(iterator);
    }

    /**
     * Add char sequence.
     *
     * @param textualValue
     *            the textual value
     */
    @SuppressWarnings("UnnecessaryStringBuilder")
    private void addCharSequence(@NonNull CharSequence textualValue) {
        @NonNull
        Object convertedValue = textualValue;

        if (returnType.isAssignableFrom(ByteArrayInputStream.class)) {
            // noinspection resource
            convertedValue = new ByteArrayInputStream(textualValue.toString().getBytes(StandardCharsets.UTF_8));
        } else if (returnType.isAssignableFrom(StringReader.class)) {
            // noinspection resource
            convertedValue = new StringReader(textualValue.toString());
        } else if (!(textualValue instanceof StringBuilder) && returnType.isAssignableFrom(StringBuilder.class)) {
            convertedValue = new StringBuilder(textualValue);
        } else if (!(textualValue instanceof CharBuffer) && returnType.isAssignableFrom(CharBuffer.class)) {
            convertedValue = CharBuffer.wrap(textualValue);
        } else {
            Object valueFromText = newInstanceUsingPublicConstructorIfAvailable(returnType, STRING, textualValue);

            if (valueFromText != null) {
                convertedValue = valueFromText;
            }
        }

        addReturnValue(convertedValue);
    }

    /**
     * Add byte array if applicable.
     *
     * @return true, if successful
     */
    private boolean addByteArrayIfApplicable() {
        if (returnType == byte[].class && valueToReturn instanceof CharSequence) {
            addReturnValue(valueToReturn.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        }

        return false;
    }

    /**
     * Add collection with single element.
     *
     * @return true, if successful
     */
    @SuppressWarnings("JdkObsolete")
    private boolean addCollectionWithSingleElement() {
        Collection<Object> container = null;

        if (returnType.isAssignableFrom(ArrayList.class)) {
            container = new ArrayList<>(1);
        } else if (returnType.isAssignableFrom(LinkedList.class)) {
            container = new LinkedList<>();
        } else if (returnType.isAssignableFrom(HashSet.class)) {
            container = new HashSet<>(1);
        } else if (returnType.isAssignableFrom(TreeSet.class)) {
            container = new TreeSet<>();
        }

        if (container != null) {
            container.add(valueToReturn);
            addReturnValue(container);
            return true;
        }

        return false;
    }

    /**
     * Add java8 object if applicable.
     *
     * @return true, if successful
     */
    private boolean addJava8ObjectIfApplicable() {
        if (returnType == Optional.class) {
            addReturnValue(Optional.of(valueToReturn));
            return true;
        }
        if (returnType.isAssignableFrom(Stream.class)) {
            addReturnValue(List.of(valueToReturn).stream());
            return true;
        }

        return false;
    }

    /**
     * Add primitive value.
     */
    private void addPrimitiveValue() {
        Class<?> primitiveType = AutoBoxing.getPrimitiveType(valueToReturn.getClass());

        if (primitiveType != null) {
            Class<?>[] parameterType = { primitiveType };
            Object convertedValue = newInstanceUsingPublicConstructorIfAvailable(returnType, parameterType,
                    valueToReturn);

            if (convertedValue == null) {
                convertedValue = invokePublicIfAvailable(returnType, null, "valueOf", parameterType, valueToReturn);
            }

            if (convertedValue != null) {
                addReturnValue(convertedValue);
                return;
            }
        }

        throw newIncompatibleTypesException();
    }

    /**
     * Get primitive value converting as needed.
     *
     * @param targetType
     *            the target type
     *
     * @return the object
     */
    @NonNull
    private Object getPrimitiveValueConvertingAsNeeded(@NonNull Class<?> targetType) {
        Object convertedValue = null;

        if (valueToReturn instanceof Number) {
            convertedValue = convertFromNumber(targetType, (Number) valueToReturn);
        } else if (valueToReturn instanceof Character) {
            convertedValue = convertFromChar(targetType, (Character) valueToReturn);
        }

        if (convertedValue == null) {
            throw newIncompatibleTypesException();
        }

        return convertedValue;
    }

    /**
     * Convert from number.
     *
     * @param targetType
     *            the target type
     * @param number
     *            the number
     *
     * @return the object
     */
    @Nullable
    private static Object convertFromNumber(@NonNull Class<?> targetType, @NonNull Number number) {
        if (targetType == Integer.class) {
            return number.intValue();
        }

        if (targetType == Short.class) {
            return number.shortValue();
        }

        if (targetType == Long.class) {
            return number.longValue();
        }

        if (targetType == Byte.class) {
            return number.byteValue();
        }

        if (targetType == Double.class) {
            return number.doubleValue();
        }

        if (targetType == Float.class) {
            return number.floatValue();
        }

        if (targetType == Character.class) {
            return (char) number.intValue();
        }

        return null;
    }

    /**
     * Convert from char.
     *
     * @param targetType
     *            the target type
     * @param c
     *            the c
     *
     * @return the object
     */
    @Nullable
    private static Object convertFromChar(@NonNull Class<?> targetType, char c) {
        if (targetType == Integer.class) {
            return (int) c;
        }

        if (targetType == Short.class) {
            return (short) c;
        }

        if (targetType == Long.class) {
            return (long) c;
        }

        if (targetType == Byte.class) {
            // noinspection NumericCastThatLosesPrecision
            return (byte) c;
        }

        if (targetType == Double.class) {
            return (double) c;
        }

        if (targetType == Float.class) {
            return (float) c;
        }

        return null;
    }
}
