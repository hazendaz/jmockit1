/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertSame;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class BaseTestClass.
 */
class BaseTestClass {
    /**
     * The Class Dependency.
     */
    static final class Dependency {

        /**
         * Instantiates a new dependency.
         */
        Dependency() {
        }
    }

    /** The dependency. */
    @Tested
    final Dependency dependency = new Dependency();

    /**
     * Instantiates a new base test class.
     */
    BaseTestClass() {
    }
}

/**
 * The Class TestedClassInjectedFromBaseTest.
 */
@ExtendWith(JMockitExtension.class)
class TestedClassInjectedFromBaseTest extends BaseTestClass {

    /**
     * The Class TestedClass.
     */
    static final class TestedClass {
        /** The dependency. */
        Dependency dependency;

        /**
         * Instantiates a new tested class.
         */
        TestedClass() {
        }
    }

    /** The tested. */
    @Tested(fullyInitialized = true)
    TestedClass tested;

    /**
     * Instantiates a new tested class injected from base test.
     */
    TestedClassInjectedFromBaseTest() {
    }

    /**
     * Verify tested object injected with tested dependency provided by base test class.
     */
    @Test
    void verifyTestedObjectInjectedWithTestedDependencyProvidedByBaseTestClass() {
        assertSame(dependency, tested.dependency);
    }
}
