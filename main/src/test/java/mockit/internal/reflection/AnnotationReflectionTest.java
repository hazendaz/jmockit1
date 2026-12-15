/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import org.junit.jupiter.api.Test;

/**
 * The Class AnnotationReflectionTest.
 */
final class AnnotationReflectionTest {

    /**
     * The Annotation SampleAnnotation.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @interface SampleAnnotation {
        /**
         * Value.
         *
         * @return the string
         */
        String value() default "test";

        /**
         * Name.
         *
         * @return the string
         */
        String name() default "sample";
    }

    /**
     * Instantiates a new annotation reflection test.
     */
    AnnotationReflectionTest() {
    }

    /**
     * Annotated method.
     */
    @SampleAnnotation("hello")
    static void annotatedMethod() {
    }

    /**
     * Read annotation attribute returns value.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void readAnnotationAttributeReturnsValue() throws NoSuchMethodException {
        SampleAnnotation annotation = AnnotationReflectionTest.class.getDeclaredMethod("annotatedMethod")
                .getAnnotation(SampleAnnotation.class);
        String value = AnnotationReflection.readAnnotationAttribute(annotation, "value");
        assertEquals("hello", value);
    }

    /**
     * Read annotation attribute throws for missing attribute.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void readAnnotationAttributeThrowsForMissingAttribute() throws NoSuchMethodException {
        SampleAnnotation annotation = AnnotationReflectionTest.class.getDeclaredMethod("annotatedMethod")
                .getAnnotation(SampleAnnotation.class);
        assertThrows(RuntimeException.class,
                () -> AnnotationReflection.readAnnotationAttribute(annotation, "nonExistent"));
    }

    /**
     * Read annotation attribute if available returns value.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void readAnnotationAttributeIfAvailableReturnsValue() throws NoSuchMethodException {
        SampleAnnotation annotation = AnnotationReflectionTest.class.getDeclaredMethod("annotatedMethod")
                .getAnnotation(SampleAnnotation.class);
        String value = AnnotationReflection.readAnnotationAttributeIfAvailable(annotation, "value");
        assertEquals("hello", value);
    }

    /**
     * Read annotation attribute if available returns null for missing attribute.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void readAnnotationAttributeIfAvailableReturnsNullForMissingAttribute() throws NoSuchMethodException {
        SampleAnnotation annotation = AnnotationReflectionTest.class.getDeclaredMethod("annotatedMethod")
                .getAnnotation(SampleAnnotation.class);
        String value = AnnotationReflection.readAnnotationAttributeIfAvailable(annotation, "nonExistent");
        assertNull(value);
    }

    /**
     * Read annotation attribute default value.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void readAnnotationAttributeDefaultValue() throws NoSuchMethodException {
        SampleAnnotation annotation = AnnotationReflectionTest.class.getDeclaredMethod("annotatedMethod")
                .getAnnotation(SampleAnnotation.class);
        String name = AnnotationReflection.readAnnotationAttribute(annotation, "name");
        assertEquals("sample", name);
    }
}
