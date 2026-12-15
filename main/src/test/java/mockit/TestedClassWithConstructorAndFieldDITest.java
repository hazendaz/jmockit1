/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class BaseTest.
 */
class BaseTest {
    /**
     * The Class Dependency.
     */
    static class Dependency {
        /**
         * Instantiates a new dependency.
         */
        Dependency() {
        }

        /**
         * Do something.
         *
         * @return the int
         */
        int doSomething() {
            return -1;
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
    }

    /**
     * The Class TestedClass.
     */
    public static class TestedClass {
        /** The i. */
        protected final int i;
        /** The dependency. */
        protected Dependency dependency;
        /** The action. */
        Runnable action;

        /**
         * Instantiates a new tested class.
         */
        public TestedClass() {
            i = -1;
        }

        /**
         * Instantiates a new tested class.
         *
         * @param i
         *            the i
         */
        public TestedClass(int i) {
            this.i = i;
        }

        /**
         * Do some operation.
         *
         * @return true, if successful
         */
        public boolean doSomeOperation() {
            return dependency.doSomething() > 0;
        }
    }

    /** The tested1. */
    @Tested
    TestedClass tested1;
    /** The dependency. */
    @Injectable
    Dependency dependency;
    /** The collaborator. */
    @Tested
    Collaborator collaborator;

    /**
     * Instantiates a new base test.
     */
    BaseTest() {
    }

    /**
     * Verify tested object from base test class.
     *
     * @param expectedValueForIntField
     *            the expected value for int field
     */
    final void verifyTestedObjectFromBaseTestClass(int expectedValueForIntField) {
        assertEquals(expectedValueForIntField, tested1.i);
        assertSame(dependency, tested1.dependency);
        assertNotNull(tested1.action);
    }
}

/**
 * The Class TestedClassWithConstructorAndFieldDITest.
 */
@ExtendWith(JMockitExtension.class)
class TestedClassWithConstructorAndFieldDITest extends BaseTest {

    /**
     * The Class AnotherTestedClass.
     */
    @SuppressWarnings("unused")
    public static class AnotherTestedClass extends TestedClass {

        /** The another action. */
        Runnable anotherAction;

        /** The dependency 3. */
        Dependency dependency3;

        /** The dependency 2. */
        Dependency dependency2;

        /**
         * Instantiates a new another tested class.
         */
        public AnotherTestedClass() {
            super(-2);
        }

        /**
         * Instantiates a new another tested class.
         *
         * @param value
         *            the value
         * @param dependency1
         *            the dependency 1
         */
        public AnotherTestedClass(int value, Dependency dependency1) {
            super(value);
            // noinspection UnnecessarySuperQualifier
            super.dependency = dependency1;
        }

        @Override
        public boolean doSomeOperation() {
            boolean b = dependency2.doSomething() > 0;
            return super.doSomeOperation() && b;
        }
    }

    /** The tested 2. */
    @Tested
    AnotherTestedClass tested2;

    /** The another action. */
    @Injectable
    Runnable anotherAction;

    /** The dependency 2. */
    @Injectable
    Dependency dependency2;

    /**
     * Exercise tested subclass object with fields injected by type and name.
     */
    @Test
    void exerciseTestedSubclassObjectWithFieldsInjectedByTypeAndName() {
        verifyTestedObjectFromBaseTestClass(-1);

        assertEquals(-2, tested2.i);
        assertSame(anotherAction, tested2.anotherAction);
        assertSame(dependency, tested2.dependency);
        assertSame(dependency2, tested2.dependency2);
        assertNull(tested2.dependency3);
        assertFalse(tested2.doSomeOperation());

        new Verifications() {
            {
                anotherAction.run();
                times = 0;
                dependency.doSomething();
                times = 1;
                dependency2.doSomething();
            }
        };
    }

    /**
     * Exercise tested subclass object with fields injected from mock fields and mock parameter.
     *
     * @param dependency3
     *            the dependency 3
     */
    @Test
    void exerciseTestedSubclassObjectWithFieldsInjectedFromMockFieldsAndMockParameter(
            @Injectable Dependency dependency3) {
        verifyTestedObjectFromBaseTestClass(-1);

        assertEquals(-2, tested2.i);
        assertSame(dependency, tested2.dependency);
        assertSame(dependency2, tested2.dependency2);
        assertSame(dependency3, tested2.dependency3);
        assertSame(anotherAction, tested2.anotherAction);
        assertFalse(tested2.doSomeOperation());
    }

    /**
     * Exercise tested subclass object using constructor and field injection.
     *
     * @param value
     *            the value
     * @param dependency1
     *            the dependency 1
     */
    @Test
    void exerciseTestedSubclassObjectUsingConstructorAndFieldInjection(@Injectable("45") int value,
            @Injectable Dependency dependency1) {
        verifyTestedObjectFromBaseTestClass(45);

        assertEquals(45, tested2.i);
        assertSame(dependency1, tested2.dependency);
        assertSame(dependency2, tested2.dependency2);
        assertNull(tested2.dependency3);
        assertSame(anotherAction, tested2.anotherAction);
        assertFalse(tested2.doSomeOperation());
    }

    /**
     * The Class ClassWithFieldHavingTestedFieldInBaseTestClass.
     */
    static class ClassWithFieldHavingTestedFieldInBaseTestClass {
        /** The collaborator. */
        Collaborator collaborator;

        /**
         * Instantiates a new class with field having tested field in base test class.
         */
        ClassWithFieldHavingTestedFieldInBaseTestClass() {
        }
    }

    /** The tested 3. */
    @Tested
    ClassWithFieldHavingTestedFieldInBaseTestClass tested3;

    /**
     * Instantiates a new tested class with constructor and field di test.
     */
    TestedClassWithConstructorAndFieldDITest() {
    }

    /**
     * Creates the tested parameter injecting from tested field in base test class.
     *
     * @param tested4
     *            the tested 4
     */
    @Test
    void createTestedParameterInjectingFromTestedFieldInBaseTestClass(
            @Tested ClassWithFieldHavingTestedFieldInBaseTestClass tested4) {
        assertNotNull(collaborator);
        assertSame(collaborator, tested3.collaborator);
        assertSame(collaborator, tested4.collaborator);
    }
}
