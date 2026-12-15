/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class ReentrantDelegateTest.
 */
@ExtendWith(JMockitExtension.class)
class ReentrantDelegateTest {

    /**
     * The Class RealClass.
     */
    public static class RealClass {

        /**
         * Instantiates a new real class.
         */
        public RealClass() {
        }

        /**
         * Non recursive static method.
         *
         * @param i
         *            the i
         *
         * @return the int
         */
        protected static int nonRecursiveStaticMethod(int i) {
            return -i;
        }

        /**
         * Non recursive method.
         *
         * @param i
         *            the i
         *
         * @return the int
         */
        public int nonRecursiveMethod(int i) {
            return -i;
        }
    }

    /**
     * Instantiates a new reentrant delegate test.
     */
    ReentrantDelegateTest() {
    }

    /**
     * Recursive delegate method without invocation parameter.
     *
     * @param mock
     *            the mock
     */
    @Test
    void recursiveDelegateMethodWithoutInvocationParameter(@Mocked RealClass mock) {
        new Expectations() {
            {
                RealClass.nonRecursiveStaticMethod(anyInt);
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @param i
                     *            the i
                     *
                     * @return the int
                     */
                    @Mock
                    int delegate(int i) {
                        if (i > 1) {
                            return i;
                        }
                        return RealClass.nonRecursiveStaticMethod(i + 1);
                    }
                };
            }
        };

        int result = RealClass.nonRecursiveStaticMethod(1);
        assertEquals(2, result);
    }

    /**
     * Recursive delegate method with invocation parameter not used for proceeding.
     *
     * @param rc
     *            the rc
     */
    @Test
    void recursiveDelegateMethodWithInvocationParameterNotUsedForProceeding(@Injectable final RealClass rc) {
        new Expectations() {
            {
                rc.nonRecursiveMethod(anyInt);
                result = new Delegate<Object>() {
                    /**
                     * Delegate.
                     *
                     * @param inv
                     *            the inv
                     * @param i
                     *            the i
                     *
                     * @return the int
                     */
                    @Mock
                    int delegate(Invocation inv, int i) {
                        if (i > 1) {
                            return i;
                        }
                        RealClass it = inv.getInvokedInstance();
                        return it.nonRecursiveMethod(i + 1);
                    }
                };
            }
        };

        int result = rc.nonRecursiveMethod(1);
        assertEquals(2, result);
    }

    /**
     * Non recursive delegate method with invocation parameter used for proceeding.
     *
     * @param rc
     *            the rc
     */
    @Test
    void nonRecursiveDelegateMethodWithInvocationParameterUsedForProceeding(@Injectable final RealClass rc) {
        new Expectations() {
            {
                rc.nonRecursiveMethod(anyInt);
                result = new Delegate<Object>() {
                    /**
                     * Non recursive method.
                     *
                     * @param inv
                     *            the inv
                     * @param i
                     *            the i
                     *
                     * @return the int
                     */
                    @Mock
                    int nonRecursiveMethod(Invocation inv, int i) {
                        if (i > 1) {
                            return i;
                        }
                        return inv.proceed(i + 1);
                    }
                };
            }
        };

        int result = rc.nonRecursiveMethod(1);
        assertEquals(-2, result);
    }
}
