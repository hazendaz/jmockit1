/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class TestedClassWithNoPublicConstructorTest.
 */
@ExtendWith(JMockitExtension.class)
class TestedClassWithNoPublicConstructorTest {

    /**
     * The Class TestedClassWithPackagePrivateConstructor.
     */
    @SuppressWarnings("unused")
    public static final class TestedClassWithPackagePrivateConstructor {

        /**
         * Instantiates a new tested class with package private constructor.
         *
         * @param values
         *            the values
         */
        private TestedClassWithPackagePrivateConstructor(int... values) {
            throw new RuntimeException("Must not occur");
        }

        /**
         * Instantiates a new tested class with package private constructor.
         *
         * @param i
         *            the i
         * @param collaborator
         *            the collaborator
         */
        TestedClassWithPackagePrivateConstructor(int i, Collaborator collaborator) {
            assertEquals(123, i);
            assertNotNull(collaborator);
        }

        /**
         * Instantiates a new tested class with package private constructor.
         *
         * @param i
         *            the i
         * @param collaborator
         *            the collaborator
         * @param s
         *            the s
         */
        private TestedClassWithPackagePrivateConstructor(int i, Collaborator collaborator, String s) {
            throw new RuntimeException("Must not occur");
        }
    }

    /**
     * The Class TestedClassWithPrivateConstructor.
     */
    @SuppressWarnings("UnusedDeclaration")
    static class TestedClassWithPrivateConstructor {

        /**
         * Instantiates a new tested class with private constructor.
         */
        private TestedClassWithPrivateConstructor() {
            throw new RuntimeException("Must not occur");
        }

        /**
         * Instantiates a new tested class with private constructor.
         *
         * @param collaborator
         *            the collaborator
         */
        @SuppressWarnings("UnusedMethod")
        private TestedClassWithPrivateConstructor(Collaborator collaborator) {
            assertNotNull(collaborator);
        }
    }

    /**
     * The Class Collaborator.
     */
    static class Collaborator {
        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }

        /**
         * Do something.
         */
        static void doSomething() {
        }
    }

    /** The tested 1. */
    @Tested
    TestedClassWithPackagePrivateConstructor tested1;

    /** The tested 2. */
    @Tested
    TestedClassWithPrivateConstructor tested2;

    /** The i. */
    @Injectable
    int i = 123;

    /** The collaborator. */
    @Injectable
    Collaborator collaborator;

    /**
     * Instantiates a new tested class with no public constructor test.
     */
    TestedClassWithNoPublicConstructorTest() {
    }

    /**
     * Verify instantiation of tested objects through injected constructors.
     */
    @Test
    void verifyInstantiationOfTestedObjectsThroughInjectedConstructors() {
        assertNotNull(tested1);
        assertNotNull(tested2);
    }
}
