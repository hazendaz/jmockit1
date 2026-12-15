/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import jakarta.inject.Inject;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class TestedClassWithFullMixedFieldDITest.
 */
@ExtendWith(JMockitExtension.class)
class TestedClassWithFullMixedFieldDITest {

    /**
     * The Class TestedClass.
     */
    static class TestedClass {

        /** The dependency. */
        @Inject
        Dependency dependency;

        /** The text. */
        StringBuilder text;

        /**
         * Instantiates a new tested class.
         */
        TestedClass() {
        }
    }

    /**
     * The Class Dependency.
     */
    static class Dependency {
        /** The value. */
        String value;

        /**
         * Instantiates a new dependency.
         */
        Dependency() {
        }
    }

    /**
     * The Class Dependency2.
     */
    static class Dependency2 {

        /**
         * Instantiates a new dependency2.
         */
        Dependency2() {
        }
    }

    /**
     * Instantiates a new tested class with full mixed field di test.
     */
    TestedClassWithFullMixedFieldDITest() {
    }

    /**
     * Verify that fields from JRE types are not initialized.
     *
     * @param tested
     *            the tested
     */
    @Test
    void verifyThatFieldsFromJRETypesAreNotInitialized(@Tested(fullyInitialized = true) TestedClass tested) {
        assertNull(tested.text);
        assertNull(tested.dependency.value);
    }

    /**
     * The Class TestedClass2.
     */
    static class TestedClass2 {

        /** The dependency 1. */
        @Inject
        Dependency dependency1;

        /** The dependency 2. */
        Dependency2 dependency2;

        /**
         * Instantiates a new tested class2.
         */
        TestedClass2() {
        }
    }

    /**
     * Verify that fields of user types are initialized even only some are annotated.
     *
     * @param tested
     *            the tested
     */
    @Test
    void verifyThatFieldsOfUserTypesAreInitializedEvenOnlySomeAreAnnotated(
            @Tested(fullyInitialized = true) TestedClass2 tested) {
        assertNotNull(tested.dependency1);
        assertNotNull(tested.dependency2);
    }
}
