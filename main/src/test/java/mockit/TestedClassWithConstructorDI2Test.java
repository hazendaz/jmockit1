/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class TestedClassWithConstructorDI2Test.
 */
@ExtendWith(JMockitExtension.class)
final class TestedClassWithConstructorDI2Test {

    /**
     * The Class TestedClass.
     */
    public static final class TestedClass implements Servlet {

        /** The counter. */
        static int counter;

        /** The config. */
        private ServletConfig config;

        /** The dependency 1. */
        private final Dependency dependency1;

        /** The dependency 2. */
        private final Dependency dependency2;

        /** The dependency 3. */
        private final Dependency dependency3;

        /**
         * Instantiates a new tested class.
         *
         * @param dependency1
         *            the dependency 1
         * @param r
         *            the r
         * @param dependency2
         *            the dependency 2
         * @param dependency3
         *            the dependency 3
         */
        public TestedClass(Dependency dependency1, Runnable r, Dependency dependency2, Dependency dependency3) {
            this.dependency1 = dependency1;
            this.dependency2 = dependency2;
            this.dependency3 = dependency3;
            r.run();

            int i = dependency1.doSomething();
            assert i == 123;
        }

        /**
         * Do some operation.
         *
         * @return the int
         */
        public int doSomeOperation() {
            return dependency1.doSomething() + dependency2.doSomething();
        }

        @Override
        public ServletConfig getServletConfig() {
            return config;
        }

        @Override
        public void service(ServletRequest req, ServletResponse res) {
        }

        @Override
        public String getServletInfo() {
            return null;
        }

        @Override
        public void init(ServletConfig cfg) {
            config = cfg;
            counter++;

            int i = dependency1.doSomething();
            assert i == 123;
        }

        @Override
        public void destroy() {
            counter++;
        }
    }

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

    /** The tested. */
    @Tested
    TestedClass tested;

    /** The task. */
    @Injectable
    Runnable task;

    /** The dependency 1. */
    @Injectable
    Dependency dependency1;

    /** The dependency 2. */
    @Injectable
    Dependency dependency2;

    /** The config. */
    @Injectable
    ServletConfig config;

    /**
     * Instantiates a new tested class with constructor di2 test.
     */
    TestedClassWithConstructorDI2Test() {
    }

    /**
     * Reset counter.
     */
    @BeforeEach
    void resetCounter() {
        TestedClass.counter = 0;
        new Expectations() {
            {
                dependency1.doSomething();
                result = 123;
            }
        };
    }

    /**
     * Exercise tested object with dependencies of same type injected through constructor.
     *
     * @param dependency3
     *            the dependency 3
     */
    @Test
    void exerciseTestedObjectWithDependenciesOfSameTypeInjectedThroughConstructor(@Injectable Dependency dependency3) {
        assertTestedObjectWasInitialized();
        assertSame(dependency3, tested.dependency3);

        new Expectations() {
            {
                dependency1.doSomething();
                result = 23;
                dependency2.doSomething();
                result = 5;
            }
        };

        assertEquals(28, tested.doSomeOperation());
    }

    /**
     * Exercise tested object with extra injectable parameter.
     *
     * @param dependency3
     *            the dependency 3
     * @param mock4
     *            the mock 4
     */
    @Test
    void exerciseTestedObjectWithExtraInjectableParameter(@Injectable Dependency dependency3,
            @Injectable Dependency mock4) {
        assertTestedObjectWasInitialized();
        assertSame(dependency1, tested.dependency1);
        assertSame(dependency2, tested.dependency2);
        assertSame(dependency3, tested.dependency3);
    }

    /**
     * Assert tested object was initialized.
     */
    void assertTestedObjectWasInitialized() {
        assertSame(config, tested.getServletConfig());
        assertEquals(1, TestedClass.counter);
    }

    /**
     * Verify tested object after every test.
     */
    @AfterEach
    void verifyTestedObjectAfterEveryTest() {
        assertEquals(2, TestedClass.counter);
    }
}
