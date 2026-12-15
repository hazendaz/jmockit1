/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;
import java.util.PrimitiveIterator;
import java.util.Spliterator;

import org.junit.jupiter.api.Test;

/**
 * The Class DefaultValuesTest.
 */
final class DefaultValuesTest {

    /**
     * Instantiates a new default values test.
     */
    DefaultValuesTest() {
    }

    /**
     * Gets the return type desc extracts.
     */
    @Test
    void getReturnTypeDescExtracts() {
        assertEquals("V", DefaultValues.getReturnTypeDesc("()V"));
        assertEquals("I", DefaultValues.getReturnTypeDesc("(I)I"));
        assertEquals("Ljava/lang/String;", DefaultValues.getReturnTypeDesc("()Ljava/lang/String;"));
    }

    /**
     * Compute for type void returns null.
     */
    @Test
    void computeForTypeVoidReturnsNull() {
        assertNull(DefaultValues.computeForType("V"));
    }

    /**
     * Compute for type primitive int.
     */
    @Test
    void computeForTypePrimitiveInt() {
        assertEquals(0, DefaultValues.computeForType("I"));
    }

    /**
     * Compute for type boolean.
     */
    @Test
    void computeForTypeBoolean() {
        assertEquals(Boolean.FALSE, DefaultValues.computeForType("Z"));
    }

    /**
     * Compute for type long.
     */
    @Test
    void computeForTypeLong() {
        assertEquals(0L, DefaultValues.computeForType("J"));
    }

    /**
     * Compute for type double.
     */
    @Test
    void computeForTypeDouble() {
        assertEquals(0.0, DefaultValues.computeForType("D"));
    }

    /**
     * Compute for type float.
     */
    @Test
    void computeForTypeFloat() {
        assertEquals(0.0f, DefaultValues.computeForType("F"));
    }

    /**
     * Compute for type object returns null.
     */
    @Test
    void computeForTypeObjectReturnsNull() {
        // 'L' prefix for non-mapped types -> null
        assertNull(DefaultValues.computeForType("Ljava/lang/Object;"));
    }

    /**
     * Compute for type int array.
     */
    @Test
    void computeForTypeIntArray() {
        Object result = DefaultValues.computeForType("[I");
        assertNotNull(result);
        assertTrue(result instanceof int[]);
        assertEquals(0, ((int[]) result).length);
    }

    /**
     * Compute for type string array.
     */
    @Test
    void computeForTypeStringArray() {
        Object result = DefaultValues.computeForType("[Ljava/lang/String;");
        assertNotNull(result);
        assertTrue(result instanceof String[]);
    }

    /**
     * Compute for type multi dim array.
     */
    @Test
    void computeForTypeMultiDimArray() {
        Object result = DefaultValues.computeForType("[[I");
        assertNotNull(result);
    }

    /**
     * Compute for class array.
     */
    @Test
    void computeForClassArray() {
        Object result = DefaultValues.computeForType(int[].class);
        assertNotNull(result);
        assertArrayEquals(new int[0], (int[]) result);
    }

    /**
     * Compute for class primitive.
     */
    @Test
    void computeForClassPrimitive() {
        assertEquals(0, DefaultValues.computeForType(int.class));
    }

    /**
     * Compute for class void.
     */
    @Test
    void computeForClassVoid() {
        assertNull(DefaultValues.computeForType(void.class));
    }

    /**
     * Compute for class wrapper.
     */
    @Test
    void computeForClassWrapper() {
        assertEquals(0, DefaultValues.computeForType(Integer.class));
    }

    /**
     * Default value for primitive boolean.
     */
    @Test
    void defaultValueForPrimitiveBoolean() {
        assertEquals(Boolean.FALSE, DefaultValues.defaultValueForPrimitiveType(boolean.class));
    }

    /**
     * Default value for primitive long.
     */
    @Test
    void defaultValueForPrimitiveLong() {
        assertEquals(0L, DefaultValues.defaultValueForPrimitiveType(long.class));
    }

    /**
     * Default value for primitive double.
     */
    @Test
    void defaultValueForPrimitiveDouble() {
        assertEquals(0.0, DefaultValues.defaultValueForPrimitiveType(double.class));
    }

    /**
     * Default value for primitive float.
     */
    @Test
    void defaultValueForPrimitiveFloat() {
        Object result = DefaultValues.defaultValueForPrimitiveType(float.class);
        assertEquals(0.0f, (Float) result, 0.0f);
    }

    /**
     * Default value for primitive char.
     */
    @Test
    void defaultValueForPrimitiveChar() {
        assertEquals('\0', DefaultValues.defaultValueForPrimitiveType(char.class));
    }

    /**
     * Default value for primitive byte.
     */
    @Test
    void defaultValueForPrimitiveByte() {
        Object result = DefaultValues.defaultValueForPrimitiveType(byte.class);
        assertEquals(0, ((Byte) result).intValue());
    }

    /**
     * Default value for primitive short.
     */
    @Test
    void defaultValueForPrimitiveShort() {
        Object result = DefaultValues.defaultValueForPrimitiveType(short.class);
        assertEquals(0, ((Short) result).intValue());
    }

    /**
     * Compute for wrapper boolean.
     */
    @Test
    void computeForWrapperBoolean() {
        assertEquals(Boolean.FALSE, DefaultValues.computeForWrapperType(Boolean.class));
    }

    /**
     * Compute for wrapper long.
     */
    @Test
    void computeForWrapperLong() {
        Object result = DefaultValues.computeForWrapperType(Long.class);
        assertEquals(0L, ((Long) result).longValue());
    }

    /**
     * Compute for wrapper double.
     */
    @Test
    void computeForWrapperDouble() {
        assertEquals(0.0, DefaultValues.computeForWrapperType(Double.class));
    }

    /**
     * Compute for wrapper float.
     */
    @Test
    void computeForWrapperFloat() {
        Object result = DefaultValues.computeForWrapperType(Float.class);
        assertEquals(0.0f, (Float) result, 0.0f);
    }

    /**
     * Compute for wrapper character.
     */
    @Test
    void computeForWrapperCharacter() {
        Object result = DefaultValues.computeForWrapperType(Character.class);
        assertEquals('\0', ((Character) result).charValue());
    }

    /**
     * Compute for wrapper byte.
     */
    @Test
    void computeForWrapperByte() {
        Object result = DefaultValues.computeForWrapperType(Byte.class);
        assertEquals(0, ((Byte) result).intValue());
    }

    /**
     * Compute for wrapper short.
     */
    @Test
    void computeForWrapperShort() {
        Object result = DefaultValues.computeForWrapperType(Short.class);
        assertEquals(0, ((Short) result).intValue());
    }

    /**
     * Compute for wrapper unknown returns null.
     */
    @Test
    void computeForWrapperUnknownReturnsNull() {
        assertNull(DefaultValues.computeForWrapperType(Object.class));
    }

    /**
     * Compute for return type.
     */
    @Test
    void computeForReturnType() {
        assertNull(DefaultValues.computeForReturnType("doSomething()V"));
        assertEquals(0, DefaultValues.computeForReturnType("getValue()I"));
    }

    /**
     * Primitive iterator of int behavior.
     */
    @Test
    void primitiveIteratorOfIntBehavior() {
        // Retrieve PrimitiveIterator.OfInt from the map
        Object result = DefaultValues.computeForType("Ljava/util/PrimitiveIterator$OfInt;");
        assertNotNull(result);
        assertTrue(result instanceof PrimitiveIterator.OfInt);
        PrimitiveIterator.OfInt iter = (PrimitiveIterator.OfInt) result;
        assertFalse(iter.hasNext());
        assertThrowsNoSuchElement(iter::nextInt);
        assertThrowsNoSuchElement(iter::next);
    }

    /**
     * Primitive iterator of long behavior.
     */
    @Test
    void primitiveIteratorOfLongBehavior() {
        Object result = DefaultValues.computeForType("Ljava/util/PrimitiveIterator$OfLong;");
        assertNotNull(result);
        assertTrue(result instanceof PrimitiveIterator.OfLong);
        PrimitiveIterator.OfLong iter = (PrimitiveIterator.OfLong) result;
        assertFalse(iter.hasNext());
        assertThrowsNoSuchElement(iter::nextLong);
    }

    /**
     * Primitive iterator of double behavior.
     */
    @Test
    void primitiveIteratorOfDoubleBehavior() {
        Object result = DefaultValues.computeForType("Ljava/util/PrimitiveIterator$OfDouble;");
        assertNotNull(result);
        assertTrue(result instanceof PrimitiveIterator.OfDouble);
        PrimitiveIterator.OfDouble iter = (PrimitiveIterator.OfDouble) result;
        assertFalse(iter.hasNext());
        assertThrowsNoSuchElement(iter::nextDouble);
    }

    /**
     * Compute for type optional.
     */
    @Test
    void computeForTypeOptional() {
        Object opt = DefaultValues.computeForType("Ljava/util/Optional;");
        assertNotNull(opt);
    }

    /**
     * Compute for type spliterator.
     */
    @Test
    void computeForTypeSpliterator() {
        Object spliterator = DefaultValues.computeForType("Ljava/util/Spliterator;");
        assertNotNull(spliterator);
        assertTrue(spliterator instanceof Spliterator);
    }

    /**
     * Compute for type stream.
     */
    @Test
    void computeForTypeStream() {
        Object stream = DefaultValues.computeForType("Ljava/util/stream/Stream;");
        assertNotNull(stream);
    }

    /**
     * Assert throws no such element.
     *
     * @param action
     *            the action
     */
    private static void assertThrowsNoSuchElement(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected NoSuchElementException");
        } catch (NoSuchElementException e) {
            // expected
        }
    }
}
