/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassInRegularPackageTest.
 */
class ClassInRegularPackageTest {
    /**
     * Instantiates a new class in regular package test.
     */
    ClassInRegularPackageTest() {
    }

    /**
     * First test.
     */
    @Test
    void firstTest() {
        ClassInRegularPackage.NestedEnum value = ClassInRegularPackage.NestedEnum.FIRST;
        ClassInRegularPackage obj = new ClassInRegularPackage();
        assertTrue(obj.doSomething(value));
    }

    /**
     * Second test.
     */
    @Test
    void secondTest() {
        assertFalse(new ClassInRegularPackage().doSomething(ClassInRegularPackage.NestedEnum.SECOND));
    }
}
