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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class FakeInvocationProceedTest.
 */
class FakeInvocationProceedTest {

    /**
     * The Class BaseClassToBeFaked.
     */
    public static class BaseClassToBeFaked {

        /** The name. */
        protected String name;

        /**
         * Instantiates a new base class to be faked.
         */
        public BaseClassToBeFaked() {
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
         * Method to be faked.
         *
         * @param i
         *            the i
         *
         * @return the int
         */
        protected int methodToBeFaked(int i) {
            return i;
        }
    }

    /**
     * The Class ClassToBeFaked.
     */
    public static class ClassToBeFaked extends BaseClassToBeFaked {

        /**
         * Instantiates a new class to be faked.
         */
        public ClassToBeFaked() {
            name = "";
        }

        /**
         * Instantiates a new class to be faked.
         *
         * @param name
         *            the name
         */
        public ClassToBeFaked(String name) {
            this.name = name;
        }

        /**
         * Method to be faked.
         *
         * @return true, if successful
         */
        public boolean methodToBeFaked() {
            return true;
        }

        /**
         * Method to be faked.
         *
         * @param i
         *            the i
         * @param args
         *            the args
         *
         * @return the int
         */
        protected int methodToBeFaked(int i, Object... args) {
            int result = i;

            for (Object arg : args) {
                if (arg != null) {
                    result++;
                }
            }

            return result;
        }

        /**
         * Another method to be faked.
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
        public String anotherMethodToBeFaked(String s, boolean b, List<Integer> ints) {
            return (b ? s.toUpperCase(Locale.ROOT) : s.toLowerCase(Locale.ROOT)) + ints;
        }

        /**
         * Static method to be faked.
         *
         * @return true, if successful
         *
         * @throws FileNotFoundException
         *             the file not found exception
         */
        @SuppressWarnings("DoNotCallSuggester")
        public static boolean staticMethodToBeFaked() throws FileNotFoundException {
            throw new FileNotFoundException();
        }

        /**
         * Native method.
         */
        protected static native void nativeMethod();
    }

    /**
     * Instantiates a new fake invocation proceed test.
     */
    FakeInvocationProceedTest() {
    }

    /**
     * Proceed from fake method without parameters.
     */
    @Test
    void proceedFromFakeMethodWithoutParameters() {
        new MockUp<ClassToBeFaked>() {
            /**
             * Method to be faked.
             *
             * @param inv
             *            the inv
             *
             * @return true, if successful
             */
            @Mock(invocations = 1)
            boolean methodToBeFaked(Invocation inv) {
                return inv.proceed();
            }
        };

        assertTrue(new ClassToBeFaked().methodToBeFaked());
    }

    /**
     * Proceed from fake method with parameters.
     */
    @Test
    void proceedFromFakeMethodWithParameters() {
        new MockUp<ClassToBeFaked>() {
            /**
             * Method to be faked.
             *
             * @param inv
             *            the inv
             * @param i
             *            the i
             *
             * @return the int
             */
            @Mock
            int methodToBeFaked(Invocation inv, int i) {
                Integer j = inv.proceed();
                return j + 1;
            }

            /**
             * Method to be faked.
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
            private int methodToBeFaked(Invocation inv, int i, Object... args) {
                args[2] = "mock";
                return inv.<Integer> proceed();
            }
        };

        ClassToBeFaked faked = new ClassToBeFaked();

        assertEquals(124, faked.methodToBeFaked(123));
        assertEquals(-8, faked.methodToBeFaked(-9));
        assertEquals(7, faked.methodToBeFaked(3, "Test", new Object(), null, 45));
    }

    /**
     * Proceed conditionally from fake method.
     */
    @Test
    void proceedConditionallyFromFakeMethod() {
        new MockUp<ClassToBeFaked>() {
            /**
             * Another method to be faked.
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
            String anotherMethodToBeFaked(Invocation inv, String s, boolean b, List<Number> ints) {
                if (!b) {
                    return s;
                }

                ints.add(45);
                return inv.proceed();
            }
        };

        ClassToBeFaked mocked = new ClassToBeFaked();

        // Do not proceed:
        assertNull(mocked.anotherMethodToBeFaked(null, false, null));

        // Do proceed:
        List<Integer> values = new ArrayList<>();
        assertEquals("TEST[45]", mocked.anotherMethodToBeFaked("test", true, values));

        // Do not proceed again:
        assertEquals("No proceed", mocked.anotherMethodToBeFaked("No proceed", false, null));
    }

    /**
     * Proceed from fake method which throws checked exception.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void proceedFromFakeMethodWhichThrowsCheckedException() throws Exception {
        new MockUp<ClassToBeFaked>() {
            /**
             * Static method to be faked.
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
            boolean staticMethodToBeFaked(Invocation inv) throws Exception {
                if (inv.getInvocationIndex() == 0) {
                    return inv.<Boolean> proceed();
                }

                throw new InterruptedException("fake");
            }
        };

        Assertions.assertThrows(FileNotFoundException.class, () -> ClassToBeFaked.staticMethodToBeFaked());

        assertThrows(InterruptedException.class, () -> {
            ClassToBeFaked.staticMethodToBeFaked();
        });
    }

    /**
     * Proceed from fake method into real method with modified arguments.
     */
    @Test
    void proceedFromFakeMethodIntoRealMethodWithModifiedArguments() {
        /**
         * The Class FakeWhichModifiesArguments.
         */
        class FakeWhichModifiesArguments extends MockUp<ClassToBeFaked> {
            /**
             * Instantiates a new fake which modifies arguments.
             */
            FakeWhichModifiesArguments() {
            }

            /**
             * Method to be faked.
             *
             * @param invocation
             *            the invocation
             * @param i
             *            the i
             *
             * @return the int
             */
            @Mock
            final int methodToBeFaked(Invocation invocation, int i) {
                return invocation.<Integer> proceed(i + 2);
            }
        }

        new FakeWhichModifiesArguments() {
            /**
             * Method to be faked.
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
            synchronized int methodToBeFaked(Invocation inv, int i, Object... args) {
                Object[] newArgs = { 2, "3" };
                return inv.<Integer> proceed(1, newArgs);
            }
        };

        ClassToBeFaked faked = new ClassToBeFaked();
        assertEquals(3, faked.methodToBeFaked(1));
        assertEquals(3, faked.methodToBeFaked(-2, null, "Abc", true, 'a'));
    }

    /**
     * Cannot proceed from fake method into native method.
     */
    @Test
    void cannotProceedFromFakeMethodIntoNativeMethod() {
        new MockUp<ClassToBeFaked>() {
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
            ClassToBeFaked.nativeMethod();
        });
        assertEquals("Cannot proceed into real implementation of native method", throwable.getMessage());
    }

    /**
     * Proceed from fake method into constructor.
     */
    @Test
    void proceedFromFakeMethodIntoConstructor() {
        new MockUp<ClassToBeFaked>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void $init(Invocation inv) {
                assertNotNull(inv.<ClassToBeFaked> getInvokedInstance());
                inv.proceed();
            }
        };

        ClassToBeFaked obj = new ClassToBeFaked();
        assertEquals("", obj.name);
    }

    /**
     * Proceed conditionally from fake method into constructor.
     */
    @Test
    void proceedConditionallyFromFakeMethodIntoConstructor() {
        new MockUp<ClassToBeFaked>() {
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

        assertEquals("proceed", new ClassToBeFaked("proceed").name);
        assertNull(new ClassToBeFaked("do not proceed").name);
    }

    /**
     * Proceed conditionally from fake method into JRE constructor.
     */
    @Test
    void proceedConditionallyFromFakeMethodIntoJREConstructor() {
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
     * Proceed from fake method into method inherited from base class.
     */
    @Test
    void proceedFromFakeMethodIntoMethodInheritedFromBaseClass() {
        new MockUp<ClassToBeFaked>() {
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

        assertEquals(3, new ClassToBeFaked().baseMethod(1));
    }
}
