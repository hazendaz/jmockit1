/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

/**
 * The Class JupiterLifecycleTest.
 */
class JupiterLifecycleTest {
    /**
     * The Annotation Setup.
     */
    @BeforeEach
    @Retention(RetentionPolicy.RUNTIME)
    @interface Setup {
    }

    /**
     * The Class Parent.
     */
    static class Parent {
        /** The inherited. */
        Runnable inherited;

        /**
         * Instantiates a new parent.
         */
        Parent() {
        }

        /**
         * Inherited.
         *
         * @param action
         *            the action
         */
        @BeforeEach
        void inherited(@Injectable Runnable action) {
            inherited = action;
        }
    }

    /**
     * The Class Service.
     */
    static class Service {
        /** The action. */
        Runnable action;

        /**
         * Instantiates a new service.
         */
        Service() {
        }
    }

    /**
     * The Class State.
     */
    static class State {
        /** The value. */
        int value;

        /**
         * Instantiates a new state.
         */
        State() {
        }
    }

    /**
     * The Class Lifecycle.
     */
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class Lifecycle extends Parent {
        /** The early. */
        @Tested(availableDuringSetup = true)
        State early;
        /** The supplied. */
        @Tested(availableDuringSetup = true)
        State supplied = new State();
        /** The shared. */
        @Tested(availableDuringSetup = true, global = true)
        State shared;
        /** The service. */
        @Tested
        Service service;
        /** The original. */
        final State original = supplied;
        /** The replaceable. */
        @Tested(availableDuringSetup = true)
        State replaceable;
        /** The replacement. */
        final State replacement = new State();
        /** The previous. */
        State previous;
        /** The global. */
        State global;
        /** The calls. */
        int calls;

        /**
         * Instantiates a new lifecycle.
         */
        Lifecycle() {
        }

        /**
         * Start.
         *
         * @param phase
         *            the phase
         */
        @BeforeAll
        static void start(@Injectable("start") String phase) {
            assertEquals("start", phase);
        }

        /**
         * First.
         *
         * @param text
         *            the text
         * @param info
         *            the info
         */
        @BeforeEach
        void first(@Injectable("setup") String text, TestInfo info) {
            assertEquals("setup", text);
            assertNotNull(info);
            assertNotNull(inherited);
            assertNotSame(previous, early);
            assertEquals(0, early.value);
            early.value++;
            assertSame(original, supplied);
            if (global != null) {
                assertSame(global, shared);
            }
            global = shared;
        }

        /**
         * Second.
         *
         * @param number
         *            the number
         */
        @Setup
        void second(@Injectable("42") int number) {
            assertEquals(42, number);
        }

        /**
         * Body.
         *
         * @param info
         *            the info
         * @param phase
         *            the phase
         * @param parameter
         *            the parameter
         */
        @RepeatedTest(2)
        void body(TestInfo info, @Injectable("body") String phase, @Tested State parameter) {
            assertEquals("body", phase);
            assertNotNull(info);
            assertNotNull(parameter);
            assertSame(inherited, service.action);
            assertEquals(1, early.value);
        }

        /**
         * Tear down.
         *
         * @param phase
         *            the phase
         */
        @AfterEach
        void tearDown(@Injectable("end") String phase) {
            assertEquals("end", phase);
            assertEquals(1, early.value);
            previous = early;
            replaceable = replacement;
            calls++;
        }

        /**
         * Finish.
         *
         * @param phase
         *            the phase
         */
        @AfterAll
        void finish(@Injectable("done") String phase) {
            assertEquals("done", phase);
            assertEquals(2, calls);
            assertSame(replacement, replaceable);
            assertSame(original, supplied);
            assertSame(global, shared);
        }
    }

    /**
     * The Class PerMethod.
     */
    static class PerMethod {
        /** The service. */
        @Tested
        Service service;

        /**
         * Instantiates a new per method.
         */
        PerMethod() {
        }

        /**
         * Setup.
         *
         * @param text
         *            the text
         * @param state
         *            the state
         */
        @BeforeAll
        static void setup(@Injectable("start") String text, @Tested State state) {
            assertEquals("start", text);
            state.value++;
        }

        /**
         * Each.
         *
         * @param action
         *            the action
         */
        @BeforeEach
        void each(@Injectable Runnable action) {
            assertNotNull(action);
        }

        /**
         * Test.
         */
        @Test
        void test() {
            assertNotNull(service.action);
        }

        /**
         * Finish.
         *
         * @param text
         *            the text
         * @param state
         *            the state
         */
        @AfterAll
        static void finish(@Injectable("finish") String text, @Tested State state) {
            assertEquals("finish", text);
            assertEquals(0, state.value);
        }
    }

    /**
     * The Class Outer.
     */
    static class Outer extends Parent {
        /** The outer state. */
        @Tested(availableDuringSetup = true)
        State outerState;

        /**
         * Instantiates a new outer.
         */
        Outer() {
        }

        /**
         * The Class Inner.
         */
        @Nested
        class Inner {
            /**
             * Instantiates a new inner.
             */
            Inner() {
            }

            /**
             * Setup.
             *
             * @param label
             *            the label
             */
            @BeforeEach
            void setup(@Injectable("inner") String label) {
                assertEquals("inner", label);
            }

            /**
             * Tear down.
             *
             * @param action
             *            the action
             */
            @AfterEach
            void tearDown(@Injectable Runnable action) {
                assertNotNull(outerState);
                assertNotNull(action);
            }

            /**
             * Nested.
             *
             * @param value
             *            the value
             */
            @Test
            void nested(@Injectable("7") int value) {
                assertNotNull(inherited);
                assertEquals(7, value);
            }
        }
    }

    /**
     * The Class FailedSetup.
     */
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class FailedSetup {
        /** The early. */
        @Tested(availableDuringSetup = true)
        State early;

        /**
         * Instantiates a new failed setup.
         */
        FailedSetup() {
        }

        /**
         * Setup.
         *
         * @param info
         *            the info
         */
        @BeforeEach
        void setup(TestInfo info) {
            assertEquals(0, early.value);
            early.value++;
            if (info.getTestMethod().orElseThrow().getName().equals("fails")) {
                throw new IllegalStateException("failed setup");
            }
        }

        /**
         * Fails.
         */
        @Test
        @Order(1)
        void fails() {
            throw new AssertionError("body should not run");
        }

        /**
         * Recovers.
         */
        @Test
        @Order(2)
        void recovers() {
            assertEquals(1, early.value);
        }
    }

    /**
     * Instantiates a new jupiter lifecycle test.
     */
    JupiterLifecycleTest() {
    }

    /**
     * Execute.
     *
     * @param fixture
     *            the fixture
     *
     * @return the test execution summary
     */
    private static TestExecutionSummary execute(Class<?> fixture) {
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        LauncherFactory.create()
                .execute(LauncherDiscoveryRequestBuilder.request().selectors(selectClass(fixture)).build(), listener);
        return listener.getSummary();
    }

    /**
     * Scopes parameters and early fields to their invocations.
     */
    @Test
    void scopesParametersAndEarlyFieldsToTheirInvocations() {
        TestExecutionSummary result = execute(Lifecycle.class);
        assertTrue(result.getFailures().isEmpty(), () -> result.getFailures().get(0).getException().toString());
        assertEquals(2, result.getTestsSucceededCount());
    }

    /**
     * Resolves static lifecycle parameters without an instance.
     */
    @Test
    void resolvesStaticLifecycleParametersWithoutAnInstance() {
        TestExecutionSummary result = execute(PerMethod.class);
        assertTrue(result.getFailures().isEmpty(), () -> result.getFailures().get(0).getException().toString());
        assertEquals(1, result.getTestsSucceededCount());
    }

    /**
     * Resolves nested lifecycle parameters.
     */
    @Test
    void resolvesNestedLifecycleParameters() {
        TestExecutionSummary result = execute(Outer.class);
        assertTrue(result.getFailures().isEmpty(), () -> result.getFailures().get(0).getException().toString());
        assertEquals(1, result.getTestsSucceededCount());
    }

    /**
     * Cleans up when setup fails.
     */
    @Test
    void cleansUpWhenSetupFails() {
        TestExecutionSummary result = execute(FailedSetup.class);
        assertEquals(1, result.getTestsSucceededCount());
        assertEquals(1, result.getTotalFailureCount());
        assertEquals("failed setup", result.getFailures().get(0).getException().getMessage());
    }
}
