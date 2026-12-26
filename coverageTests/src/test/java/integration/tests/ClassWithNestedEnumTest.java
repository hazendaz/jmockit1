/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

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
    }
}
