/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassWithNestedClassesTest.
 */
class ClassWithNestedClassesTest extends CoverageTest {
    /** The tested. */
    final ClassWithNestedClasses tested = null;

    /**
     * Instantiates a new class with nested classes test.
     */
    ClassWithNestedClassesTest() {
    }

    /**
     * Exercise nested classes.
     */
    @Test
    void exerciseNestedClasses() {
        ClassWithNestedClasses.doSomething();
        ClassWithNestedClasses.methodContainingAnonymousClass(1);

        assertEquals(20, fileData.lineCoverageInfo.getExecutableLineCount());
        assertEquals(54, fileData.lineCoverageInfo.getCoveragePercentage());
        assertEquals(24, fileData.lineCoverageInfo.getTotalItems());
        assertEquals(13, fileData.lineCoverageInfo.getCoveredItems());
        assertFalse(ClassWithNestedClasses.methodContainingAnonymousClass(0));
        ClassWithNestedClasses.NestedClass nested = new ClassWithNestedClasses.NestedClass();
        assertEquals(new ClassWithNestedClasses().getClass(), nested.getClass().getEnclosingClass());
        assertEquals(1, fileData.lineCoverageInfo.getExecutionCount(37));
    }
}
