/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassWithAnnotationsTest.
 */
@SuppressWarnings("deprecation")
class ClassWithAnnotationsTest {
    /**
     * Instantiates a new class with annotations test.
     */
    ClassWithAnnotationsTest() {
    }

    /**
     * Instrumentation preserves annotation arrays and defaults.
     *
     * @throws ReflectiveOperationException
     *             the reflective operation exception
     */
    @Test
    void instrumentationPreservesAnnotationArraysAndDefaults() throws ReflectiveOperationException {
        ClassWithAnnotations instance = new ClassWithAnnotations();
        instance.aMethod();
        Class<?> type = instance.getClass();
        AnAnnotation values = type.getDeclaredField("values").getAnnotation(AnAnnotation.class);
        assertArrayEquals(new int[] { 1, 2, 3 }, values.integers());
        assertEquals("test", values.value());
        AnAnnotation method = type.getDeclaredMethod("aMethod").getAnnotation(AnAnnotation.class);
        assertEquals("some text", method.value());
        assertArrayEquals(new int[0], method.integers());
    }
}
