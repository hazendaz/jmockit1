/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class MockInvocationProceedTest.
 */
public final class MockInvocationProceedTest {

    /**
     * The Class BaseClassToBeMocked.
     */
    public static class BaseClassToBeMocked {
        /** The name. */
        protected String name;

        /**
         * Instantiates a new base class to be mocked.
         */
        public BaseClassToBeMocked() {
        }

        /**
         * Base method.
         *
         * @param i
         *            the i
         *
         * @return the int
         */
        public final int baseMethod(int i) {
            return i + 1;
        }

        /**
         * Method to be mocked.
         *
         * @param i
         *            the i
         *
         * @return the int
         *
         * @throws IOException
         *             the io exception
         */
        protected int methodToBeMocked(int i) throws IOException {
            return i;
        }
    }

    /**
     * The Class ClassToBeMocked.
     */
    public static class ClassToBeMocked extends BaseClassToBeMocked {
        /**
         * Instantiates a new class to be mocked.
         */
        public ClassToBeMocked() {
            name = "";
        }

        /**
         * Instantiates a new class to be mocked.
         *
         * @param name
         *            the name
         */
        public ClassToBeMocked(String name) {
            this.name = name;
        }

        /**
         * Method to be mocked.
         *
         * @return true, if successful
         */
        public boolean methodToBeMocked() {
            return true;
        }

        /**
         * Method to be mocked.
         *
         * @param i
         *            the i
         * @param args
         *            the args
         *
         * @return the int
         */
        protected int methodToBeMocked(int i, Object... args) {
            int result = i;

            for (Object arg : args) {
                if (arg != null)
                    result++;
            }

            return result;
        }

        /**
         * Another method to be mocked.
         *
         * @param s
         *            the s
         * @param b
         *            the b
         * @param ints
         *            the ints
         *
         * @return the string
         */
        public String anotherMethodToBeMocked(String s, boolean b, List<Integer> ints) {
            return (b ? s.toUpperCase(Locale.ROOT) : s.toLowerCase(Locale.ROOT)) + ints;
        }

        /**
         * Static method to be mocked.
         *
         * @return true, if successful
         *
         * @throws FileNotFoundException
         *             the file not found exception
         */
        @SuppressWarnings("DoNotCallSuggester")
        public static boolean staticMethodToBeMocked() throws FileNotFoundException {
            throw new FileNotFoundException();
        }

        /**
         * Native method.
         */
        protected static native void nativeMethod();
    }

    /**
     * Instantiates a new mock invocation proceed test.
     */
    public MockInvocationProceedTest() {
    }

    /**
     * Proceed from mock method without parameters.
     */
    @Test
    public void proceedFromMockMethodWithoutParameters() {
        new MockUp<ClassToBeMocked>() {
            /**
             * Method to be mocked.
             *
             * @param inv
             *            the inv
             *
             * @return true, if successful
             */
            @Mock
            boolean methodToBeMocked(Invocation inv) {
                return inv.proceed();
            }
        };

        assertTrue(new ClassToBeMocked().methodToBeMocked());
    }

    /**
     * Proceed from mock method with parameters.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void proceedFromMockMethodWithParameters() throws Exception {
        new MockUp<ClassToBeMocked>() {
            /**
             * Method to be mocked.
             *
             * @param inv
             *            the inv
             * @param i
             *            the i
             *
             * @return the int
             */
            @Mock
            int methodToBeMocked(Invocation inv, int i) {
                Integer j = inv.proceed();
                return j + 1;
            }

            /**
             * Method to be mocked.
             *
             * @param inv
             *            the inv
             * @param i
             *            the i
             * @param args
             *            the args
             *
             * @return the int
             */
            @Mock
            private int methodToBeMocked(Invocation inv, int i, Object... args) {
                args[2] = "mock";
                return inv.<Integer> proceed();
            }
        };

        ClassToBeMocked mocked = new ClassToBeMocked();

        assertEquals(124, mocked.methodToBeMocked(123));
        assertEquals(-8, mocked.methodToBeMocked(-9));
        assertEquals(7, mocked.methodToBeMocked(3, "Test", new Object(), null, 45));
    }

    /**
     * Proceed conditionally from mock method.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void proceedConditionallyFromMockMethod() throws Exception {
        new MockUp<ClassToBeMocked>() {
            /**
             * Another method to be mocked.
             *
             * @param inv
             *            the inv
             * @param s
             *            the s
             * @param b
             *            the b
             * @param ints
             *            the ints
             *
             * @return the string
             */
            @Mock
            String anotherMethodToBeMocked(Invocation inv, String s, boolean b, List<Number> ints) {
                if (!b) {
                    return s;
                }

                ints.add(45);
                return inv.proceed();
            }
        };

        ClassToBeMocked mocked = new ClassToBeMocked();

        // Do not proceed:
        assertNull(mocked.anotherMethodToBeMocked(null, false, null));

        // Do proceed:
        List<Integer> values = new ArrayList<>();
        assertEquals("TEST[45]", mocked.anotherMethodToBeMocked("test", true, values));

        // Do not proceed again:
        assertEquals("No proceed", mocked.anotherMethodToBeMocked("No proceed", false, null));
    }

    /**
     * Proceed from mock method which throws checked exception.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void proceedFromMockMethodWhichThrowsCheckedException() throws Exception {
        new MockUp<ClassToBeMocked>() {
            /**
             * Static method to be mocked.
             *
             * @param inv
             *            the inv
             *
             * @return true, if successful
             *
             * @throws Exception
             *             the exception
             */
            @Mock
            boolean staticMethodToBeMocked(Invocation inv) throws Exception {
                if (inv.getInvocationIndex() == 0) {
                    return inv.<Boolean> proceed();
                }

                throw new InterruptedException("fake");
            }
        };

        Assertions.assertThrows(FileNotFoundException.class, () -> ClassToBeMocked.staticMethodToBeMocked());

        assertThrows(InterruptedException.class, () -> {
            ClassToBeMocked.staticMethodToBeMocked();
        });
    }

    /**
     * Cannot proceed from mock method into native method.
     */
    @Test
    public void cannotProceedFromMockMethodIntoNativeMethod() {
        new MockUp<ClassToBeMocked>() {
            /**
             * Native method.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void nativeMethod(Invocation inv) {
                inv.proceed();
                fail("Should not get here");
            }
        };

        Throwable throwable = assertThrows(UnsupportedOperationException.class, () -> {
            ClassToBeMocked.nativeMethod();
        });
        assertEquals("Cannot proceed into real implementation of native method", throwable.getMessage());
    }

    /**
     * Proceed from mock method into constructor.
     */
    @Test
    public void proceedFromMockMethodIntoConstructor() {
        new MockUp<ClassToBeMocked>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void $init(Invocation inv) {
                assertNotNull(inv.<ClassToBeMocked> getInvokedInstance());
                inv.proceed();
            }
        };

        ClassToBeMocked obj = new ClassToBeMocked();
        assertEquals("", obj.name);
    }

    /**
     * Proceed conditionally from mock method into constructor.
     */
    @Test
    public void proceedConditionallyFromMockMethodIntoConstructor() {
        new MockUp<ClassToBeMocked>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             * @param name
             *            the name
             */
            @Mock
            void $init(Invocation inv, String name) {
                assertNotNull(inv.getInvokedInstance());

                if ("proceed".equals(name)) {
                    inv.proceed();
                }
            }
        };

        assertEquals("proceed", new ClassToBeMocked("proceed").name);
        assertNull(new ClassToBeMocked("do not proceed").name);
    }

    /**
     * Proceed conditionally from mock method into jre constructor.
     */
    @Test
    public void proceedConditionallyFromMockMethodIntoJREConstructor() {
        new MockUp<File>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             * @param name
             *            the name
             */
            @Mock
            void $init(Invocation inv, String name) {
                if ("proceed".equals(name)) {
                    inv.proceed();
                }
            }
        };

        assertEquals("proceed", Path.of("proceed").toFile().toString());
        assertNull(Path.of("do not proceed").toFile().toString());
    }

    /**
     * Proceed from mock method into method inherited from base class.
     */
    @Test
    public void proceedFromMockMethodIntoMethodInheritedFromBaseClass() {
        new MockUp<ClassToBeMocked>() {
            /**
             * Base method.
             *
             * @param inv
             *            the inv
             * @param i
             *            the i
             *
             * @return the int
             */
            @Mock
            int baseMethod(Invocation inv, int i) {
                return inv.proceed(i + 1);
            }
        };

        assertEquals(3, new ClassToBeMocked().baseMethod(1));
    }
}
