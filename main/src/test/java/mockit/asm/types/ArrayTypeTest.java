/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/**
 * The Class ArrayTypeTest.
 */
final class ArrayTypeTest {

    /**
     * Instantiates a new array type test.
     */
    ArrayTypeTest() {
    }

    /**
     * Create from string descriptor.
     */
    @Test
    void createFromStringDescriptor() {
        ArrayType type = ArrayType.create("[Ljava/lang/String;");
        assertNotNull(type);
    }

    /**
     * Gets the dimensions for single dimension.
     */
    @Test
    void getDimensionsForSingleDimension() {
        ArrayType type = ArrayType.create("[Ljava/lang/String;");
        assertEquals(1, type.getDimensions());
    }

    /**
     * Gets the dimensions for multi dimension.
     */
    @Test
    void getDimensionsForMultiDimension() {
        ArrayType type = ArrayType.create("[[I");
        assertEquals(2, type.getDimensions());
    }

    /**
     * Gets the element type for object array.
     */
    @Test
    void getElementTypeForObjectArray() {
        ArrayType type = ArrayType.create("[Ljava/lang/String;");
        JavaType elementType = type.getElementType();
        assertNotNull(elementType);
    }

    /**
     * Gets the element type for primitive array.
     */
    @Test
    void getElementTypeForPrimitiveArray() {
        ArrayType type = ArrayType.create("[I");
        JavaType elementType = type.getElementType();
        assertNotNull(elementType);
    }

    /**
     * Gets the class name for object array.
     */
    @Test
    void getClassNameForObjectArray() {
        ArrayType type = ArrayType.create("[Ljava/lang/String;");
        String className = type.getClassName();
        assertEquals("java.lang.String[]", className);
    }

    /**
     * Gets the class name for multi dimensional primitive array.
     */
    @Test
    void getClassNameForMultiDimensionalPrimitiveArray() {
        ArrayType type = ArrayType.create("[[I");
        String className = type.getClassName();
        assertEquals("int[][]", className);
    }

    /**
     * Gets the class name for2 d object array.
     */
    @Test
    void getClassNameFor2DObjectArray() {
        ArrayType type = ArrayType.create("[[Ljava/lang/Integer;");
        String className = type.getClassName();
        assertEquals("java.lang.Integer[][]", className);
    }
}
