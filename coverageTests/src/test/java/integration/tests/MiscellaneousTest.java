/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static java.lang.annotation.RetentionPolicy.RUNTIME;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.ConstructorProperties;
import java.lang.annotation.Retention;
import java.lang.reflect.Constructor;

import mockit.Injectable;
import mockit.Mocked;
import mockit.Tested;

import org.junit.jupiter.api.Test;

/**
 * The Class MiscellaneousTest.
 */
class MiscellaneousTest {
    /**
     * Instantiates a new miscellaneous test.
     */
    MiscellaneousTest() {
    }

    /**
     * Method with iinc wide instruction.
     */
    @Test
    void methodWithIINCWideInstruction() {
        int i = 0;
        i += 1000; // compiled to opcode iinc_w
        assert i == 1000;
    }

    /**
     * The Annotation Dummy.
     */
    @Retention(RUNTIME)
    public @interface Dummy {
        /**
         * Value.
         *
         * @return the class
         */
        Class<?> value();
    }

    /**
     * The Class AnnotatedClass.
     */
    @Dummy(String.class)
    static class AnnotatedClass {

        /**
         * Instantiates a new annotated class.
         */
        AnnotatedClass() {
        }
    }

    /**
     * Having annotation with class value.
     *
     * @param dummy
     *            the dummy
     */
    @Test
    void havingAnnotationWithClassValue(@Injectable AnnotatedClass dummy) {
        assertNotNull(dummy);
    }

    /**
     * Verify annotations are preserved.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @SuppressWarnings("deprecation")
    void verifyAnnotationsArePreserved() throws Exception {
        Constructor<ClassWithAnnotations> constructor = ClassWithAnnotations.class.getDeclaredConstructor();

        assertTrue(constructor.getDeclaringClass().isAnnotationPresent(Deprecated.class));
        assertTrue(constructor.isAnnotationPresent(ConstructorProperties.class));
    }

    /**
     * Mocking an annotation.
     *
     * @param mockedAnnotation
     *            the mocked annotation
     */
    @Test
    void mockingAnAnnotation(@Tested @Mocked AnAnnotation mockedAnnotation) {
        assertNull(mockedAnnotation.value());
    }
}
