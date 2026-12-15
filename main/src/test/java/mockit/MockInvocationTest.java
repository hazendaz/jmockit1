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
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class MockInvocationTest.
 */
@ExtendWith(JMockitExtension.class)
class MockInvocationTest {

    /**
     * The Class Collaborator.
     */
    public static class Collaborator {
        /** The value. */
        int value;

        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }

        /**
         * Instantiates a new collaborator.
         *
         * @param i
         *            the i
         */
        public Collaborator(int i) {
            value = i;
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public int getValue() {
            return -1;
        }

        /**
         * Sets the value.
         *
         * @param i
         *            the i
         */
        public void setValue(int i) {
            value = i;
        }

        /**
         * Do something.
         *
         * @param b
         *            the b
         * @param i
         *            the i
         * @param s
         *            the s
         *
         * @return the string
         */
        public String doSomething(boolean b, int[] i, String s) {
            return s + b + i[0];
        }

        /**
         * Static method.
         *
         * @return true, if successful
         */
        public static boolean staticMethod() {
            return true;
        }
    }

    /**
     * The Class MockMethods.
     */
    static final class MockMethods extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock methods.
         */
        MockMethods() {
        }

        /**
         * Static method.
         *
         * @param context
         *            the context
         *
         * @return true, if successful
         */
        @Mock
        static boolean staticMethod(Invocation context) {
            assertNotNull(context);
            assertNull(context.getInvokedInstance());
            assertEquals(1, context.getInvocationCount());
            return false;
        }

        /**
         * Get value.
         *
         * @param context
         *            the context
         *
         * @return the int
         */
        @Mock
        int getValue(Invocation context) {
            assertTrue(context.getInvokedInstance() instanceof Collaborator);
            assertEquals(0, context.getInvocationIndex());
            return 123;
        }
    }

    /**
     * Instantiates a new mock invocation test.
     */
    MockInvocationTest() {
    }

    /**
     * Mock methods for methods without parameters.
     */
    @Test
    void mockMethodsForMethodsWithoutParameters() {
        new MockMethods();
        assertFalse(Collaborator.staticMethod());
        assertEquals(123, new Collaborator().getValue());
    }

    /**
     * Instance mock method for static method.
     */
    @Test
    void instanceMockMethodForStaticMethod() {
        new MockUp<Collaborator>() {
            /**
             * Static method.
             *
             * @param context
             *            the context
             *
             * @return true, if successful
             */
            @Mock
            boolean staticMethod(Invocation context) {
                assertNull(context.getInvokedInstance());
                assertEquals(context.getInvocationCount() - 1, context.getInvocationIndex());
                return context.getInvocationCount() <= 0;
            }
        };

        assertFalse(Collaborator.staticMethod());
        assertFalse(Collaborator.staticMethod());
    }

    /**
     * Mock methods with invocation parameter.
     */
    @Test
    void mockMethodsWithInvocationParameter() {
        new MockUp<Collaborator>() {
            /** The instantiated. */
            Collaborator instantiated;

            /**
             * Init.
             *
             * @param inv
             *            the inv
             * @param i
             *            the i
             */
            @Mock
            void $init(Invocation inv, int i) {
                assertNotNull(inv.getInvokedInstance());
                assertTrue(i > 0);
                instantiated = inv.getInvokedInstance();
            }

            /**
             * Do something.
             *
             * @param inv
             *            the inv
             * @param b
             *            the b
             * @param array
             *            the array
             * @param s
             *            the s
             *
             * @return the string
             */
            @Mock
            String doSomething(Invocation inv, boolean b, int[] array, String s) {
                assertNotNull(inv);
                assertSame(instantiated, inv.getInvokedInstance());
                assertEquals(1, inv.getInvocationCount());
                assertTrue(b);
                assertNull(array);
                assertEquals("test", s);
                return "mock";
            }
        };

        String s = new Collaborator(123).doSomething(true, null, "test");
        assertEquals("mock", s);
    }

    /**
     * The Class MockMethodsWithParameters.
     */
    static class MockMethodsWithParameters extends MockUp<Collaborator> {
        /** The captured argument. */
        int capturedArgument;
        /** The mocked instance. */
        Collaborator mockedInstance;

        /**
         * Instantiates a new mock methods with parameters.
         */
        MockMethodsWithParameters() {
        }

        /**
         * Init.
         *
         * @param context
         *            the context
         * @param i
         *            the i
         */
        @Mock
        void $init(Invocation context, int i) {
            capturedArgument = i + context.getInvocationCount();
            assertNull(mockedInstance);
            assertTrue(context.getInvokedInstance() instanceof Collaborator);
            assertEquals(1, context.getInvokedArguments().length);
        }

        /**
         * Set value.
         *
         * @param context
         *            the context
         * @param i
         *            the i
         */
        @Mock
        void setValue(Invocation context, int i) {
            assertEquals(i, context.getInvocationIndex());
            assertSame(mockedInstance, context.getInvokedInstance());
            assertEquals(1, context.getInvokedArguments().length);
        }
    }

    /**
     * Mock methods with parameters.
     */
    @Test
    void mockMethodsWithParameters() {
        MockMethodsWithParameters mock = new MockMethodsWithParameters();

        Collaborator col = new Collaborator(4);
        mock.mockedInstance = col;

        assertEquals(5, mock.capturedArgument);
        col.setValue(0);
        col.setValue(1);
    }

    /**
     * Use of context parameters for jre methods.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void useOfContextParametersForJREMethods() throws Exception {
        new MockUp<Runtime>() {
            /**
             * Run finalizers on exit.
             *
             * @param inv
             *            the inv
             * @param b
             *            the b
             */
            @Mock
            void runFinalizersOnExit(Invocation inv, boolean b) {
                assertNull(inv.getInvokedInstance());
                assertEquals(1, inv.getInvocationCount());
                assertTrue(b);
            }

            /**
             * Exec.
             *
             * @param inv
             *            the inv
             * @param command
             *            the command
             * @param envp
             *            the envp
             *
             * @return the process
             */
            @Mock
            Process exec(Invocation inv, String command, String[] envp) {
                assertSame(Runtime.getRuntime(), inv.getInvokedInstance());
                assertEquals(0, inv.getInvocationIndex());
                assertNotNull(command);
                assertNull(envp);
                return null;
            }
        };

        // Runtime.runFinalizersOnExit(true);
        assertNull(Runtime.getRuntime().exec("test", null));
    }
}
