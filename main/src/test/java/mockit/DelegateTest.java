/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import mockit.integration.junit5.ExpectedException;
import mockit.integration.junit5.JMockitExtension;
import mockit.internal.expectations.invocation.MissingInvocation;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class DelegateTest.
 */
@ExtendWith(JMockitExtension.class)
@SuppressWarnings("unused")
class DelegateTest {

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
         * Instantiates a new collaborator.
         *
         * @param i
         *            the i
         */
        Collaborator(int i) {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        int getValue() {
            return -1;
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
        String doSomething(boolean b, int[] i, String s) {
            return s + b + i[0];
        }

        /**
         * Static method.
         *
         * @return true, if successful
         */
        static boolean staticMethod() {
            return true;
        }

        /**
         * Static method.
         *
         * @param i
         *            the i
         *
         * @return true, if successful
         */
        static boolean staticMethod(int i) {
            return i > 0;
        }

        /**
         * Native method.
         *
         * @param b
         *            the b
         *
         * @return the long
         */
        protected native long nativeMethod(boolean b);

        /**
         * Native method returning an array of A primitive type.
         *
         * @return the int[]
         */
        public native int[] nativeMethodReturningAnArrayOfAPrimitiveType();

        /**
         * Native method returning an array of A reference type.
         *
         * @return the foo[]
         */
        public native Foo[] nativeMethodReturningAnArrayOfAReferenceType();

        /**
         * Native method returning A two dimensional array.
         *
         * @return the string[][]
         */
        public native String[][] nativeMethodReturningATwoDimensionalArray();

        /**
         * Final method.
         *
         * @return the char
         */
        final char finalMethod() {
            return 's';
        }

        /**
         * Adds the elements.
         *
         * @param elements
         *            the elements
         */
        void addElements(List<String> elements) {
            elements.add("one element");
        }

        /**
         * Gets the foo.
         *
         * @return the foo
         */
        Foo getFoo() {
            return null;
        }

        /**
         * Gets the array.
         *
         * @return the array
         */
        byte[] getArray() {
            return null;
        }
    }

    /**
     * The Class Foo.
     */
    static final class Foo {
        /**
         * Instantiates a new foo.
         */
        Foo() {
        }

        /**
         * Do something.
         *
         * @return the int
         */
        int doSomething() {
            return 1;
        }
    }

    /**
     * Instantiates a new delegate test.
     */
    DelegateTest() {
    }

    /**
     * Result from delegate.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void resultFromDelegate(@Mocked final Collaborator collaborator) {
        final boolean bExpected = true;
        final int[] iExpected = {};
        final String sExpected = "test";

        new Expectations() {
            {
                collaborator.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Gets the value.
                     *
                     * @return the value
                     */
                    int getValue() {
                        return 2;
                    }
                };

                collaborator.doSomething(bExpected, iExpected, sExpected);
                result = new Delegate<Object>() {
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
                    String doSomething(boolean b, int[] i, String s) {
                        assertEquals(bExpected, b);
                        assertArrayEquals(iExpected, i);
                        assertEquals(sExpected, s);
                        return "";
                    }
                };
            }
        };

        assertEquals(2, collaborator.getValue());
        assertEquals("", collaborator.doSomething(bExpected, iExpected, sExpected));
    }

    /**
     * Consecutive results through delegates having different values.
     *
     * @param mock
     *            the mock
     */
    @Test
    void consecutiveResultsThroughDelegatesHavingDifferentValues(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Gets the value.
                     *
                     * @return the value
                     */
                    int getValue() {
                        return 1;
                    }
                };
                result = new Delegate<Object>() {
                    /**
                     * Gets the value.
                     *
                     * @return the value
                     */
                    int getValue() {
                        return 2;
                    }
                };
            }
        };

        Collaborator collaborator = new Collaborator();
        assertEquals(1, collaborator.getValue());
        assertEquals(2, collaborator.getValue());
    }

    /**
     * Consecutive return values through delegates using single returns with varargs.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void consecutiveReturnValuesThroughDelegatesUsingSingleReturnsWithVarargs(@Mocked final Collaborator collaborator) {
        final int[] array = { 1, 2 };

        new Expectations() {
            {
                collaborator.doSomething(true, array, "");
                returns(new Delegate<Object>() {
                    /**
                     * Execute.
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
                    String execute(boolean b, int[] i, String s) {
                        assertEquals(1, i[0]);
                        return "a";
                    }
                }, new Delegate<Object>() {
                    /**
                     * Execute.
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
                    String execute(boolean b, int[] i, String s) {
                        assertEquals(2, i[0]);
                        return "b";
                    }
                });
            }
        };

        assertEquals("a", collaborator.doSomething(true, array, ""));

        array[0] = 2;
        assertEquals("b", collaborator.doSomething(true, array, ""));
    }

    /**
     * Result with multiple return values through single delegate.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void resultWithMultipleReturnValuesThroughSingleDelegate(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.getValue();
                result = new Delegate<Object>() {
                    /** The i. */
                    int i = 1;

                    /**
                     * Gets the value.
                     *
                     * @return the value
                     */
                    int getValue() {
                        return i++;
                    }
                };
            }
        };

        assertEquals(1, collaborator.getValue());
        assertEquals(2, collaborator.getValue());
        assertEquals(3, collaborator.getValue());
    }

    /**
     * Constructor delegate with single method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void constructorDelegateWithSingleMethod(@Mocked Collaborator mock) {
        final ConstructorDelegate delegate = new ConstructorDelegate();

        new Expectations() {
            {
                new Collaborator(anyInt);
                result = delegate;
            }
        };

        new Collaborator(4);

        assertTrue(delegate.capturedArgument > 0);
    }

    /**
     * The Class ConstructorDelegate.
     */
    static class ConstructorDelegate implements Delegate<Void> {

        /** The captured argument. */
        int capturedArgument;

        /**
         * Instantiates a new constructor delegate.
         */
        ConstructorDelegate() {
        }

        /**
         * Delegate.
         *
         * @param i
         *            the i
         */
        void delegate(int i) {
            capturedArgument = i;
        }
    }

    /**
     * Constructor delegate with multiple methods.
     *
     * @param mock
     *            the mock
     */
    @Test
    void constructorDelegateWithMultipleMethods(@Mocked Collaborator mock) {
        new Expectations() {
            {
                new Collaborator(anyInt);
                result = new Delegate<Object>() {
                    /**
                     * Init.
                     *
                     * @param i
                     *            the i
                     */
                    void init(int i) {
                        if (i < 0)
                            throw new IllegalArgumentException();
                    }

                    /**
                     * Another method.
                     */
                    private void anotherMethod() {
                    }
                };
            }
        };

        new Collaborator(123);

        try {
            new Collaborator(-123);
            fail();
        } catch (IllegalArgumentException ignore) {
        }
    }

    /**
     * Attempt to use constructor delegate with private methods only.
     *
     * @param mock
     *            the mock
     */
    @Test
    @ExpectedException(value = MissingInvocation.class)
    void attemptToUseConstructorDelegateWithPrivateMethodsOnly(@Mocked Collaborator mock) {
        Throwable exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Expectations() {
                {
                    new Collaborator();
                    result = new Delegate<Object>() {
                        /**
                         * Delegate.
                         */
                        private void delegate() {
                        }

                        /**
                         * Another method.
                         */
                        private void anotherMethod() {
                        }
                    };
                }
            };
        });
        Assertions.assertEquals("No non-private instance method found", exception.getMessage());
    }

    /**
     * Delegate for static method.
     *
     * @param unused
     *            the unused
     */
    @Test
    void delegateForStaticMethod(@Mocked Collaborator unused) {
        new Expectations() {
            {
                Collaborator.staticMethod();
                result = new Delegate<Object>() {
                    /**
                     * Static method.
                     *
                     * @return true, if successful
                     */
                    boolean staticMethod() {
                        return false;
                    }
                };
            }
        };

        assertFalse(Collaborator.staticMethod());
    }

    /**
     * Delegate with static method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateWithStaticMethod(@Mocked Collaborator mock) {
        new Expectations() {
            {
                Collaborator.staticMethod(anyInt);
                result = StaticDelegate.create();
            }
        };

        assertTrue(Collaborator.staticMethod(34));
    }

    /**
     * The Class StaticDelegate.
     */
    static final class StaticDelegate implements Delegate<Object> {

        /**
         * Instantiates a new static delegate.
         */
        StaticDelegate() {
        }

        /**
         * Creates the.
         *
         * @return the static delegate
         */
        static StaticDelegate create() {
            return new StaticDelegate();
        }

        /**
         * Delegate method.
         *
         * @param i
         *            the i
         *
         * @return true, if successful
         */
        boolean delegateMethod(int i) {
            assertEquals(34, i);
            return true;
        }
    }

    /**
     * Delegate for native method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateForNativeMethod(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.nativeMethod(anyBoolean);
                result = new Delegate<Object>() {
                    /**
                     * Native method.
                     *
                     * @param b
                     *            the b
                     *
                     * @return the long
                     */
                    Long nativeMethod(boolean b) {
                        assertTrue(b);
                        return 0L;
                    }
                };
            }
        };

        assertEquals(0L, new Collaborator().nativeMethod(true));
    }

    /**
     * Delegate for final method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateForFinalMethod(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.finalMethod();
                result = new Delegate<Object>() {
                    /**
                     * Final method.
                     *
                     * @return the char
                     */
                    char finalMethod() {
                        return 'M';
                    }
                };
            }
        };

        assertEquals('M', new Collaborator().finalMethod());
    }

    /**
     * Delegate for method with compatible but distinct parameter type.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateForMethodWithCompatibleButDistinctParameterType(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.addElements(this.<List<String>> withNotNull());
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @param elements
                     *            the elements
                     */
                    void delegate(Collection<String> elements) {
                        elements.add("test");
                    }
                };
            }
        };

        List<String> elements = new ArrayList<>();
        new Collaborator().addElements(elements);

        assertTrue(elements.contains("test"));
    }

    /**
     * Delegate receiving null arguments.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateReceivingNullArguments(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(true, null, null);
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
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
                    String delegate(boolean b, int[] i, String s) {
                        // noinspection ImplicitArrayToString
                        return b + " " + i + " " + s;
                    }
                };
            }
        };

        String s = new Collaborator().doSomething(true, null, null);
        assertEquals("true null null", s);
    }

    /**
     * Delegate with two methods.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateWithTwoMethods(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(true, null, "str");
                result = new Delegate<Object>() {
                    /**
                     * Some other.
                     *
                     * @return the string
                     */
                    private String someOther() {
                        return "";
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
                     */
                    void doSomething(boolean b, int[] i, String s) {
                    }
                };
            }
        };

        assertNull(collaborator.doSomething(true, null, "str"));
    }

    /**
     * Delegate with single method having A different name.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateWithSingleMethodHavingADifferentName(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(true, null, "str");
                result = new Delegate<Object>() {
                    /**
                     * On replay.
                     *
                     * @param b
                     *            the b
                     * @param i
                     *            the i
                     * @param s
                     *            the s
                     */
                    void onReplay(boolean b, int[] i, String s) {
                        assertTrue(b);
                        assertNull(i);
                        assertEquals("str", s);
                    }
                };
            }
        };

        assertNull(new Collaborator().doSomething(true, null, "str"));
    }

    /**
     * Delegate with single method having no parameters.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateWithSingleMethodHavingNoParameters(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(anyBoolean, null, null);
                result = new Delegate<Object>() {
                    /**
                     * On replay.
                     *
                     * @return the string
                     */
                    String onReplay() {
                        return "action";
                    }
                };
            }
        };

        String result = new Collaborator().doSomething(true, null, null);

        assertEquals("action", result);
    }

    /**
     * Delegate with single method having no parameters except for invocation context.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateWithSingleMethodHavingNoParametersExceptForInvocationContext(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(anyBoolean, null, null);
                result = new Delegate<Object>() {
                    /**
                     * Do something.
                     *
                     * @param inv
                     *            the inv
                     */
                    void doSomething(Invocation inv) {
                        assertEquals(1, inv.getInvocationCount());
                    }
                };
            }
        };

        assertNull(new Collaborator().doSomething(false, new int[] { 1, 2 }, "test"));
    }

    /**
     * Delegate with one method having different parameters.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void delegateWithOneMethodHavingDifferentParameters(@Mocked final Collaborator collaborator) {
        new Expectations() {
            {
                collaborator.doSomething(true, null, "str");
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @param b
                     *            the b
                     * @param s
                     *            the s
                     */
                    void delegate(boolean b, String s) {
                    }
                };
            }
        };

        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            collaborator.doSomething(true, null, "str");
        });
        assertEquals("Failure to invoke method: void mockit.DelegateTest$18$1.delegate(boolean,java.lang.String)",
                throwable.getMessage());
    }

    /**
     * Delegate with two non private methods.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    @ExpectedException(value = MissingInvocation.class)
    void delegateWithTwoNonPrivateMethods(@Mocked final Collaborator collaborator) {
        Throwable exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Expectations() {
                {
                    collaborator.doSomething(true, null, "str");
                    result = new Delegate<Object>() {
                        /**
                         * Some other.
                         *
                         * @return the string
                         */
                        String someOther() {
                            return "";
                        }

                        /**
                         * Do something else.
                         *
                         * @param b
                         *            the b
                         * @param i
                         *            the i
                         * @param s
                         *            the s
                         */
                        void doSomethingElse(boolean b, int[] i, String s) {
                        }
                    };
                }
            };
        });

        Assertions.assertTrue(exception.getMessage().contains("More than one candidate delegate method found: "));
        Assertions.assertTrue(exception.getMessage().contains("someOther()"));
        Assertions.assertTrue(exception.getMessage().contains("doSomethingElse(boolean,int[],String)"));
    }

    /**
     * Delegate causing concurrent mock invocation.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateCausingConcurrentMockInvocation(@Mocked final Collaborator mock) {
        final Collaborator collaborator = new Collaborator();
        final Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                collaborator.doSomething(false, null, "");
            }
        });

        new Expectations() {
            {
                mock.getValue();
                times = 1;
                result = new Delegate<Object>() {
                    /**
                     * Execute in another thread.
                     *
                     * @return the int
                     *
                     * @throws Exception
                     *             the exception
                     */
                    int executeInAnotherThread() throws Exception {
                        t.start();
                        t.join(5000);
                        assertFalse(t.isAlive(), "Worker replay blocked inside the delegate");
                        return 1;
                    }
                };
            }
        };

        assertEquals(1, collaborator.getValue());
    }

    /**
     * Delegate which calls the same mocked method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateWhichCallsTheSameMockedMethod(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /** The count. */
                    int count;

                    // Would result in a StackOverflowError without a termination condition.
                    /**
                     * Delegate.
                     *
                     * @return the int
                     */
                    int delegate() {
                        return count++ > 1 ? 123 : 1 + mock.getValue();
                    }
                };
            }
        };

        assertEquals(125, mock.getValue());
    }

    /**
     * Delegate which calls another mocked method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateWhichCallsAnotherMockedMethod(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the int
                     */
                    int delegate() {
                        return mock.finalMethod();
                    }
                };

                mock.finalMethod();
                result = 'A';
            }
        };

        assertEquals('A', mock.getValue());
    }

    /**
     * Delegate which calls another mocked method partial mocking of instance.
     */
    @Test
    void delegateWhichCallsAnotherMockedMethod_partialMockingOfInstance() {
        final Collaborator collaborator = new Collaborator();

        new Expectations(collaborator) {
            {
                collaborator.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the int
                     */
                    int delegate() {
                        return collaborator.finalMethod();
                    }
                };

                collaborator.finalMethod();
                result = 'A';
            }
        };

        assertEquals('A', collaborator.getValue());
    }

    /**
     * Delegate which calls another mocked method injectable mocking.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateWhichCallsAnotherMockedMethod_injectableMocking(@Injectable final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the int
                     */
                    int delegate() {
                        return mock.finalMethod();
                    }
                };

                mock.finalMethod();
                result = 'A';
            }
        };

        assertEquals('A', mock.getValue());
    }

    /**
     * Delegate which calls another mocked method producing A cascaded instance.
     *
     * @param mock
     *            the mock
     */
    @Test
    void delegateWhichCallsAnotherMockedMethodProducingACascadedInstance(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getFoo().doSomething();
                result = 123;

                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the int
                     */
                    int delegate() {
                        return mock.getFoo().doSomething();
                    }
                };
            }
        };

        assertEquals(123, mock.getFoo().doSomething());
        assertEquals(123, mock.getValue());
    }

    /**
     * Delegate calling mocked method later verified.
     *
     * @param collaborator
     *            the collaborator
     * @param action
     *            the action
     */
    @Test
    void delegateCallingMockedMethodLaterVerified(@Mocked final Collaborator collaborator,
            @Mocked final Runnable action) {
        new Expectations() {
            {
                collaborator.getFoo();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     */
                    void delegate() {
                        action.run();
                    }
                };
            }
        };

        collaborator.getFoo();

        new Verifications() {
            {
                action.run();
            }
        };
    }

    /**
     * Convert value returned from delegate when returns types differ.
     *
     * @param mock
     *            the mock
     */
    @Test
    void convertValueReturnedFromDelegateWhenReturnsTypesDiffer(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the byte
                     */
                    byte delegate() {
                        return (byte) 123;
                    }
                };
            }
        };

        int value = mock.getValue();

        assertEquals(123, value);
    }

    /**
     * Return inconvertible value from delegate when returns types differ.
     *
     * @param mock
     *            the mock
     */
    @Test
    void returnInconvertibleValueFromDelegateWhenReturnsTypesDiffer(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the string
                     */
                    String delegate() {
                        return "abc";
                    }
                };
            }
        };

        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            mock.getValue();
        });
        assertEquals(
                "Value of type String incompatible with return type int of mockit.DelegateTest$Collaborator#getValue()",
                throwable.getMessage());
    }

    /**
     * Return void from delegate method for recorded method having primitive return type.
     *
     * @param mock
     *            the mock
     */
    @Test
    void returnVoidFromDelegateMethodForRecordedMethodHavingPrimitiveReturnType(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.getValue();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     */
                    void delegate() {
                    }
                };
            }
        };

        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            mock.getValue();
        });
        assertEquals(
                "void return type incompatible with return type int of mockit.DelegateTest$Collaborator#getValue()",
                throwable.getMessage());
    }

    /**
     * Return byte array from delegate method.
     *
     * @param mock
     *            the mock
     */
    @Test
    void returnByteArrayFromDelegateMethod(@Mocked final Collaborator mock) {
        final byte[] bytes = "test".getBytes();
        new Expectations() {
            {
                mock.getArray();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the byte[]
                     */
                    byte[] delegate() {
                        return bytes;
                    }
                };
            }
        };

        assertSame(bytes, mock.getArray());
    }

    /**
     * Return value of correct type from delegate method returning A supertype.
     *
     * @param mock
     *            the mock
     */
    @Test
    void returnValueOfCorrectTypeFromDelegateMethodReturningASupertype(@Mocked final Collaborator mock) {
        final Foo expected = new Foo();

        new Expectations() {
            {
                mock.getFoo();
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @return the object
                     */
                    Object delegate() {
                        return expected;
                    }
                };
            }
        };

        Foo actual = mock.getFoo();

        assertSame(expected, actual);
    }
}
