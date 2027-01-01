/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassWithNestedEnumTest.
 */
class ClassWithNestedEnumTest {
    /**
     * Instantiates a new class with nested enum test.
     */
    ClassWithNestedEnumTest() {
    }

    /**
     * Use nested enum from nested class.
     */
    @Test
    void useNestedEnumFromNestedClass() {
        ClassWithNestedEnum.NestedClass.useEnumFromOuterClass();
        ClassWithNestedEnum.NestedClass nested = new ClassWithNestedEnum.NestedClass();
        assertNull(nested.getOuter());
        assertEquals(new ClassWithNestedEnum().getClass(), nested.getClass().getEnclosingClass());
    }
}
