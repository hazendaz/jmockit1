/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassWithReferenceToNestedClassTest.
 */
class ClassWithReferenceToNestedClassTest extends CoverageTest {
    /** The tested. */
    final ClassWithReferenceToNestedClass tested = null;

    /**
     * Instantiates a new class with reference to nested class test.
     */
    ClassWithReferenceToNestedClassTest() {
    }

    /**
     * Exercise one path of two.
     */
    @Test
    void exerciseOnePathOfTwo() {
        ClassWithReferenceToNestedClass.doSomething();

        assertEquals(4, fileData.lineCoverageInfo.getExecutableLineCount());
        assertEquals(25, fileData.lineCoverageInfo.getCoveragePercentage());
        assertEquals(4, fileData.lineCoverageInfo.getTotalItems());
        assertEquals(1, fileData.lineCoverageInfo.getCoveredItems());
        new ClassWithReferenceToNestedClass();
        assertEquals(1, fileData.lineCoverageInfo.getExecutionCount(19));
    }
}
