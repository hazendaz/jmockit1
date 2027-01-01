/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BasicStroke;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;

/**
 * The Class MockUpForSingleClassInstanceTest.
 */
public final class MockUpForSingleClassInstanceTest {
    /**
     * The Class AClass.
     */
    public static class AClass {
        /** The numeric value. */
        final int numericValue;
        /** The text value. */
        final String textValue;

        /**
         * Instantiates a new a class.
         *
         * @param n
         *            the n
         */
        AClass(int n) {
            this(n, null);
        }

        /**
         * Instantiates a new a class.
         *
         * @param n
         *            the n
         * @param s
         *            the s
         */
        AClass(int n, String s) {
            numericValue = n;
            textValue = s;
        }

        /**
         * Gets the numeric value.
         *
         * @return the numeric value
         */
        public final int getNumericValue() {
            return numericValue;
        }

        /**
         * Gets the text value.
         *
         * @return the text value
         */
        public String getTextValue() {
            return textValue;
        }

        /**
         * Gets the some other value.
         *
         * @return the some other value
         */
        protected final int getSomeOtherValue() {
            return 0;
        }

        /**
         * Do something.
         *
         * @return true, if successful
         */
        public static boolean doSomething() {
            return false;
        }
    }

    /**
     * Instantiates a new mock up for single class instance test.
     */
    public MockUpForSingleClassInstanceTest() {
    }

    /**
     * Multiple mockups of same type with own mock instance each.
     */
    @Test
    public void multipleMockupsOfSameTypeWithOwnMockInstanceEach() {
        /**
         * The Class AClassMockUp.
         */
        final class AClassMockUp extends MockUp<AClass> {
            /** The number. */
            private final int number;
            /** The text. */
            private final String text;

            /**
             * Instantiates a new a class mock up.
             *
             * @param number
             *            the number
             * @param text
             *            the text
             */
            AClassMockUp(int number, String text) {
                this.number = number;
                this.text = text;
            }

            /**
             * Gets the numeric value.
             *
             * @return the numeric value
             */
            @Mock
            int getNumericValue() {
                return number;
            }

            /**
             * Gets the text value.
             *
             * @return the text value
             */
            @Mock
            String getTextValue() {
                return text;
            }
        }

        MockUp<AClass> mockUp1 = new AClassMockUp(1, "one");
        AClass mock1 = mockUp1.getMockInstance();

        AClassMockUp mockUp2 = new AClassMockUp(2, "two");
        AClass mock2 = mockUp2.getMockInstance();

        assertNotSame(mock1, mock2);
        assertEquals(1, mock1.getNumericValue());
        assertEquals("one", mock1.getTextValue());
        assertEquals(0, mock1.getSomeOtherValue());
        assertEquals(2, mock2.getNumericValue());
        assertEquals("two", mock2.getTextValue());
        assertEquals(0, mock2.getSomeOtherValue());
        assertEquals("two", mock2.getTextValue());
    }

    /**
     * The Class StrokeMockUp.
     */
    public static class StrokeMockUp extends MockUp<BasicStroke> {
        /** The value. */
        private final int value;

        /**
         * Instantiates a new a class mock up.
         *
         * @param value
         *            the value
         */
        StrokeMockUp(int value) {
            this.value = value;
        }

        /**
         * Gets the line width.
         *
         * @return the line width
         */
        @Mock
        public float getLineWidth() {
            return value;
        }
    }

    /**
     * Same public mockup applied multiple times.
     */
    @Test
    public void samePublicMockupAppliedMultipleTimes() {
        BasicStroke mock1 = new StrokeMockUp(1).getMockInstance();
        BasicStroke mock2 = new StrokeMockUp(2).getMockInstance();

        assertNotSame(mock1, mock2);
        assertEquals(1, mock1.getLineWidth(), 0);
        assertEquals(2, mock2.getLineWidth(), 0);
    }

    /**
     * Same anonymous mockup applied multiple times with different target instances.
     */
    @Test
    public void sameAnonymousMockupAppliedMultipleTimesWithDifferentTargetInstances() {
        List<BasicStroke> targetInstances = new ArrayList<>();

        for (int i = 1; i <= 2; i++) {
            final int width = 100 * i;
            BasicStroke targetInstance = new BasicStroke(i);
            new MockUp<BasicStroke>(targetInstance) {
                /**
                 * Gets the line width.
                 *
                 * @return the line width
                 */
                @Mock
                float getLineWidth() {
                    return width;
                }
            };
            targetInstances.add(targetInstance);
        }

        assertEquals(100, targetInstances.get(0).getLineWidth(), 0);
        assertEquals(200, targetInstances.get(1).getLineWidth(), 0);
    }

    /**
     * Same anonymous mockup applied multiple times without target instance but with mock instance created from mockup.
     */
    @Test
    public void sameAnonymousMockupAppliedMultipleTimesWithoutTargetInstanceButWithMockInstanceCreatedFromMockup() {
        List<BasicStroke> mockInstances = new ArrayList<>();

        for (int i = 1; i <= 2; i++) {
            final int width = 100 * i;
            BasicStroke mockInstance = new MockUp<BasicStroke>() {
                /**
                 * Gets the line width.
                 *
                 * @return the line width
                 */
                @Mock
                float getLineWidth() {
                    return width;
                }
            }.getMockInstance();
            mockInstances.add(mockInstance);
        }

        assertEquals(100, mockInstances.get(0).getLineWidth(), 0);
        assertEquals(200, mockInstances.get(1).getLineWidth(), 0);
    }

    /**
     * Gets the mock instance from inside mock method for non static mocked method.
     */
    @Test
    public void getMockInstanceFromInsideMockMethodForNonStaticMockedMethod() {
        new MockUp<AClass>() {
            /**
             * Gets the text value.
             *
             * @return the text value
             */
            @Mock
            String getTextValue() {
                assertNotNull(getMockInstance());
                return "mock";
            }
        };

        assertEquals("mock", new AClass(123).getTextValue());
    }

    /**
     * Mockup affecting one instance but not others of same class.
     */
    @Test
    public void mockupAffectingOneInstanceButNotOthersOfSameClass() {
        AClass instance1 = new AClass(1);
        AClass instance2 = new AClass(2);

        AClass mockInstance = new MockUp<AClass>(instance1) {
            /**
             * Gets the numeric value.
             *
             * @return the numeric value
             */
            @Mock
            int getNumericValue() {
                return 3;
            }
        }.getMockInstance();

        assertSame(instance1, mockInstance);
        assertEquals(3, instance1.getNumericValue());
        assertEquals(2, instance2.getNumericValue());
        assertEquals(1, new AClass(1).getNumericValue());
    }

    /**
     * Access current mocked instance from inside mock method for any instance of the mocked class.
     */
    @Test
    public void accessCurrentMockedInstanceFromInsideMockMethodForAnyInstanceOfTheMockedClass() {
        AClass instance1 = new AClass(1);
        AClass instance2 = new AClass(2, "test2");

        MockUp<AClass> mockUp = new MockUp<AClass>() {
            /**
             * Gets the text value.
             *
             * @return the text value
             */
            @Mock
            String getTextValue() {
                AClass mockedInstance = getMockInstance();
                return "mocked: " + mockedInstance.textValue;
            }
        };

        AClass instance3 = new AClass(3, "test3");
        assertEquals("mocked: null", instance1.getTextValue());
        assertEquals("mocked: test2", instance2.getTextValue());
        assertEquals("mocked: test3", instance3.getTextValue());
        assertSame(instance3, mockUp.getMockInstance());
    }

    /**
     * Access current mocked instance from inside mock method for single mocked instance.
     */
    @Test
    public void accessCurrentMockedInstanceFromInsideMockMethodForSingleMockedInstance() {
        AClass unmockedInstance1 = new AClass(1, "test1");
        final int i = 123;

        MockUp<AClass> mockUp = new MockUp<AClass>() {
            /** The numeric value. */
            final int numericValue = i;

            /**
             * Gets the text value.
             *
             * @return the text value
             */
            @Mock
            String getTextValue() {
                AClass mockedInstance = getMockInstance();
                return "mocked: " + mockedInstance.textValue;
            }

            /**
             * Gets the numeric value.
             *
             * @return the numeric value
             */
            @Mock
            int getNumericValue() {
                return numericValue;
            }
        };
        AClass onlyInstanceToBeMocked = mockUp.getMockInstance();

        assertEquals("test1", unmockedInstance1.getTextValue());
        AClass unmockedInstance2 = new AClass(2, "test2");
        assertEquals("mocked: null", onlyInstanceToBeMocked.getTextValue());
        assertEquals("test2", unmockedInstance2.getTextValue());
        assertSame(onlyInstanceToBeMocked, mockUp.getMockInstance());
    }

    /**
     * The Class ASubClass.
     */
    static final class ASubClass extends AClass {
        /**
         * Instantiates a new a sub class.
         *
         * @param n
         *            the n
         * @param s
         *            the s
         */
        ASubClass(int n, String s) {
            super(n, s);
        }

        @Override
        public String getTextValue() {
            return "subtext";
        }
    }

    /**
     * Apply mockup with given subclass instance.
     */
    @Test
    public void applyMockupWithGivenSubclassInstance() {
        AClass realInstance = new ASubClass(123, "test");

        MockUp<AClass> mockUp = new MockUp<AClass>(realInstance) {
            /**
             * Gets the text value.
             *
             * @return the text value
             */
            @Mock
            String getTextValue() {
                return "mock";
            }

            /**
             * Gets the some other value.
             *
             * @return the some other value
             */
            @Mock
            int getSomeOtherValue() {
                return 45;
            }
        };

        AClass mockInstance = mockUp.getMockInstance();
        assertSame(realInstance, mockInstance);

        assertEquals(123, realInstance.getNumericValue());
        assertEquals("mock", mockInstance.getTextValue());
        assertEquals(45, mockInstance.getSomeOtherValue());
    }

    /**
     * The Class AbstractBase.
     */
    public abstract static class AbstractBase implements Runnable {
        /**
         * Instantiates a new abstract base.
         */
        public AbstractBase() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        protected abstract String getValue();

        /**
         * Do something.
         *
         * @param i
         *            the i
         */
        public abstract void doSomething(int i);

        /**
         * Do something else.
         *
         * @return true, if successful
         */
        public boolean doSomethingElse() {
            return true;
        }
    }

    /**
     * Gets the mock instance from mockup for abstract class.
     */
    @Test
    public void getMockInstanceFromMockupForAbstractClass() {
        MockUp<AbstractBase> mockUp = new MockUp<AbstractBase>() {
            /**
             * Gets the value.
             *
             * @return the value
             */
            @Mock
            String getValue() {
                AbstractBase mockInstance = getMockInstance();
                assertNotNull(mockInstance);
                return "test";
            }

            /**
             * Do something else.
             *
             * @return true, if successful
             */
            @Mock
            boolean doSomethingElse() {
                return false;
            }
        };

        AbstractBase mock = mockUp.getMockInstance();

        assertEquals("test", mock.getValue());
        mock.doSomething(123);
        mock.run();
        assertFalse(mock.doSomethingElse());
        assertSame(mock, mockUp.getMockInstance());
    }

    /**
     * The Class GenericAbstractBase.
     *
     * @param <T>
     *            the t
     * @param <N>
     *            the n
     */
    public abstract static class GenericAbstractBase<T, N extends Number> implements Callable<N> {
        /**
         * Instantiates a new generic abstract base.
         */
        public GenericAbstractBase() {
        }

        /**
         * Do something.
         *
         * @param s
         *            the s
         * @param value
         *            the value
         *
         * @return the int
         */
        protected abstract int doSomething(String s, T value);
    }

    /**
     * Gets the mock instance from mockup for abstract jre class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void getMockInstanceFromMockupForAbstractJREClass() throws Exception {
        MockUp<Reader> mockUp = new MockUp<Reader>() {
            /**
             * Read.
             *
             * @param unusedCbuf
             *            the unused cbuf
             * @param unusedOff
             *            the unused off
             * @param unusedLen
             *            the unused len
             *
             * @return the int
             */
            @Mock
            int read(char[] unusedCbuf, int unusedOff, int unusedLen) {
                Reader mockInstance = getMockInstance();
                assertNotNull(mockInstance);
                return 123;
            }

            /**
             * Ready.
             *
             * @return true, if successful
             */
            @Mock
            boolean ready() {
                return true;
            }
        };

        Reader mock = mockUp.getMockInstance();

        assertEquals(123, mock.read(new char[0], 0, 0));
        mock.close();
        assertTrue(mock.ready());
        assertSame(mock, mockUp.getMockInstance());
    }
}
