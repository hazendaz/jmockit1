/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Collection;
import java.util.List;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class MockUpForGenericsTest.
 */
@ExtendWith(JMockitExtension.class)
class MockUpForGenericsTest {
    // Mock-ups for generic classes/methods ////////////////////////////////////////////////////////////////////////////

    /**
     * The Class Collaborator.
     */
    public static final class Collaborator {
        /**
         * Instantiates a new collaborator.
         */
        public Collaborator() {
        }

        /**
         * Generic method.
         *
         * @param <N>
         *            the n
         * @param n
         *            the n
         *
         * @return the n
         */
        public <N extends Number> N genericMethod(@SuppressWarnings("UnusedParameters") N n) {
            return null;
        }
    }

    /**
     * Instantiates a new mock up for generics test.
     */
    MockUpForGenericsTest() {
    }

    /**
     * Mock generic method.
     */
    @Test
    void mockGenericMethod() {
        new MockUp<Collaborator>() {
            /**
             * Generic method.
             *
             * @param <T>
             *            the t
             * @param t
             *            the t
             *
             * @return the t
             */
            @Mock
            <T extends Number> T genericMethod(T t) {
                return t;
            }

            // This also works (same erasure):
            // @Mock Number genericMethod(Number t) { return t; }
        };

        Integer n = new Collaborator().genericMethod(123);
        assertEquals(123, n.intValue());

        Long l = new Collaborator().genericMethod(45L);
        assertEquals(45L, l.longValue());

        Short s = new Collaborator().genericMethod((short) 6);
        assertEquals(6, s.shortValue());

        Double d = new Collaborator().genericMethod(0.5);
        assertEquals(0.5, d, 0);
    }

    /**
     * The Class GenericClass.
     *
     * @param <T1>
     *            the t1
     * @param <T2>
     *            the t2
     */
    @SuppressWarnings("UnusedParameters")
    public static final class GenericClass<T1, T2> {
        /**
         * Instantiates a new generic class.
         */
        public GenericClass() {
        }

        /**
         * A method.
         *
         * @param t
         *            the t
         */
        @SuppressWarnings("DoNotCallSuggester")
        public void aMethod(T1 t) {
            throw new RuntimeException("t=" + t);
        }

        /**
         * Another method.
         *
         * @param t
         *            the t
         * @param i
         *            the i
         * @param p
         *            the p
         *
         * @return the int
         */
        public int anotherMethod(T1 t, int i, T2 p) {
            return 2 * i;
        }

        /**
         * Another method.
         *
         * @param t
         *            the t
         * @param i
         *            the i
         * @param p
         *            the p
         *
         * @return the int
         */
        public int anotherMethod(Integer t, int i, String p) {
            return -2 * i;
        }
    }

    /**
     * Mock generic class with unspecified type arguments.
     */
    @Test
    void mockGenericClassWithUnspecifiedTypeArguments() {
        new MockUp<GenericClass<?, ?>>() {
            /**
             * A method.
             *
             * @param o
             *            the o
             */
            @SuppressWarnings("ReturnValueIgnored")
            @Mock
            void aMethod(Object o) {
                StringBuilder s = (StringBuilder) o;
                s.setLength(0);
                s.append("mock");
                s.toString();
            }

            /**
             * Another method.
             *
             * @param o
             *            the o
             * @param i
             *            the i
             * @param list
             *            the list
             *
             * @return the int
             */
            @Mock
            int anotherMethod(Object o, int i, Object list) {
                assertTrue(o instanceof StringBuilder);
                // noinspection unchecked
                assertEquals(0, ((Collection<String>) list).size());
                return -i;
            }
        };

        StringBuilder s = new StringBuilder("test");
        GenericClass<StringBuilder, List<String>> g = new GenericClass<>();

        g.aMethod(s);
        int r1 = g.anotherMethod(new StringBuilder("test"), 58, List.of());
        int r2 = g.anotherMethod(123, 65, "abc");

        assertEquals("mock", s.toString());
        assertEquals(-58, r1);
        assertEquals(-130, r2);
    }

    /**
     * Mock both generic and non generic methods in generic class.
     */
    @Test
    void mockBothGenericAndNonGenericMethodsInGenericClass() {
        new MockUp<GenericClass<String, Boolean>>() {
            /**
             * Another method.
             *
             * @param unusedT
             *            the unused t
             * @param unusedI
             *            the unused i
             * @param unusedP
             *            the unused p
             *
             * @return the int
             */
            @Mock
            int anotherMethod(Integer unusedT, int unusedI, String unusedP) {
                return 2;
            }

            /**
             * Another method.
             *
             * @param unusedT
             *            the unused t
             * @param unusedI
             *            the unused i
             * @param unusedP
             *            the unused p
             *
             * @return the int
             */
            @Mock
            int anotherMethod(String unusedT, int unusedI, Boolean unusedP) {
                return 1;
            }
        };

        GenericClass<String, Boolean> o = new GenericClass<>();
        assertEquals(1, o.anotherMethod("generic", 1, true));
        assertEquals(2, o.anotherMethod(123, 2, "non generic"));
    }

    /**
     * The Class GenericBaseClass.
     *
     * @param <T>
     *            the t
     * @param <U>
     *            the u
     */
    static class GenericBaseClass<T, U> {
        /**
         * Instantiates a new generic base class.
         */
        GenericBaseClass() {
        }

        /**
         * Find.
         *
         * @param id
         *            the id
         *
         * @return the u
         */
        public U find(@SuppressWarnings("UnusedParameters") T id) {
            return null;
        }
    }

    /**
     * Mock generic method with mock method having parameter types matching type arguments.
     */
    @Test
    void mockGenericMethodWithMockMethodHavingParameterTypesMatchingTypeArguments() {
        new MockUp<GenericBaseClass<String, Integer>>() {
            /**
             * Find.
             *
             * @param id
             *            the id
             *
             * @return the integer
             */
            @Mock
            Integer find(String id) {
                return id.hashCode();
            }
        };

        int i = new GenericBaseClass<String, Integer>().find("test");
        assertEquals("test".hashCode(), i);
    }

    /**
     * Cannot call generic method when some mock method expects different types.
     */
    @Test
    void cannotCallGenericMethodWhenSomeMockMethodExpectsDifferentTypes() {
        new MockUp<GenericBaseClass<String, Integer>>() {
            /**
             * Find.
             *
             * @param unusedId
             *            the unused id
             *
             * @return the integer
             */
            @Mock
            Integer find(String unusedId) {
                return 1;
            }
        };

        try {
            new GenericBaseClass<Integer, String>().find(1);
            fail();
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().startsWith("Failure to invoke method: "));
        }
    }

    /**
     * The Class NonGenericSuperclass.
     */
    static class NonGenericSuperclass extends GenericBaseClass<Integer, String> {

        /**
         * Instantiates a new non generic superclass.
         */
        NonGenericSuperclass() {
        }
    }

    /**
     * The Class NonGenericSubclass.
     */
    static final class NonGenericSubclass extends NonGenericSuperclass {

        /**
         * Instantiates a new non generic subclass.
         */
        NonGenericSubclass() {
        }
    }

    /**
     * Mock generic method from instantiation of non generic subclass.
     */
    @Test
    void mockGenericMethodFromInstantiationOfNonGenericSubclass() {
        new MockUp<NonGenericSubclass>() {
            /**
             * Find.
             *
             * @param id
             *            the id
             *
             * @return the string
             */
            @Mock
            String find(Integer id) {
                return "mocked" + id;
            }
        };

        String s = new NonGenericSubclass().find(1);
        assertEquals("mocked1", s);
    }

    /**
     * The Class GenericSuperclass.
     *
     * @param <I>
     *            the i
     */
    static class GenericSuperclass<I> extends GenericBaseClass<I, String> {

        /**
         * Instantiates a new generic superclass.
         */
        GenericSuperclass() {
        }
    }

    /**
     * The Class AnotherNonGenericSubclass.
     */
    static final class AnotherNonGenericSubclass extends GenericSuperclass<Integer> {

        /**
         * Instantiates a new another non generic subclass.
         */
        AnotherNonGenericSubclass() {
        }
    }

    /**
     * Mock generic method from instantiation of non generic subclass which extends a generic intermediate superclass.
     */
    @Test
    void mockGenericMethodFromInstantiationOfNonGenericSubclassWhichExtendsAGenericIntermediateSuperclass() {
        new MockUp<AnotherNonGenericSubclass>() {
            /**
             * Find.
             *
             * @param id
             *            the id
             *
             * @return the string
             */
            @Mock
            String find(Integer id) {
                return "mocked" + id;
            }
        };

        String s = new AnotherNonGenericSubclass().find(1);
        assertEquals("mocked1", s);
    }

    /**
     * The Class NonGenericClassWithGenericMethods.
     */
    @SuppressWarnings("UnusedParameters")
    public static class NonGenericClassWithGenericMethods {
        /**
         * Instantiates a new non generic class with generic methods.
         */
        public NonGenericClassWithGenericMethods() {
        }

        /**
         * Static method.
         *
         * @param <T>
         *            the t
         * @param cls
         *            the cls
         * @param s
         *            the s
         *
         * @return the t
         */
        @SuppressWarnings("DoNotCallSuggester")
        public static <T> T staticMethod(Class<T> cls, String s) {
            throw new RuntimeException();
        }

        /**
         * Instance method.
         *
         * @param <C>
         *            the c
         * @param cls
         *            the cls
         * @param s
         *            the s
         */
        public <C> void instanceMethod(Class<C> cls, String s) {
            throw new RuntimeException();
        }

        /**
         * Instance method.
         *
         * @param <N>
         *            the n
         * @param cls
         *            the cls
         */
        @SuppressWarnings("DoNotCallSuggester")
        public final <N extends Number> void instanceMethod(Class<N> cls) {
            throw new RuntimeException();
        }
    }

    /**
     * Mock generic methods of non generic class.
     */
    @Test
    void mockGenericMethodsOfNonGenericClass() {
        new MockUp<NonGenericClassWithGenericMethods>() {
            /**
             * Static method.
             *
             * @param <T>
             *            the t
             * @param unusedCls
             *            the unused cls
             * @param unusedS
             *            the unused s
             *
             * @return the t
             */
            @Mock
            <T> T staticMethod(Class<T> unusedCls, String unusedS) {
                return null;
            }

            /**
             * Instance method.
             *
             * @param <C>
             *            the c
             * @param unusedCls
             *            the unused cls
             * @param unusedS
             *            the unused s
             */
            @Mock
            <C> void instanceMethod(Class<C> unusedCls, String unusedS) {
            }

            /**
             * Instance method.
             *
             * @param unusedCls
             *            the unused cls
             */
            @Mock
            void instanceMethod(Class<?> unusedCls) {
            }
        };

        new NonGenericClassWithGenericMethods().instanceMethod(Integer.class);
        NonGenericClassWithGenericMethods.staticMethod(Collaborator.class, "test1");
        new NonGenericClassWithGenericMethods().instanceMethod(Byte.class, "test2");
    }

    // Mock-ups for generic interfaces /////////////////////////////////////////////////////////////////////////////////

    /**
     * The Interface GenericInterface.
     *
     * @param <T>
     *            the t
     */
    public interface GenericInterface<T> {
        /**
         * Method.
         *
         * @param t
         *            the t
         */
        void method(T t);
    }

    /**
     * Mock generic interface method with mock method having parameter of type object.
     */
    @Test
    void mockGenericInterfaceMethodWithMockMethodHavingParameterOfTypeObject() {
        GenericInterface<Boolean> mock = new MockUp<GenericInterface<Boolean>>() {
            /**
             * Method.
             *
             * @param b
             *            the b
             */
            @Mock
            void method(Object b) {
                assertTrue((Boolean) b);
            }
        }.getMockInstance();

        mock.method(true);
    }

    /**
     * The Interface NonGenericSubInterface.
     */
    public interface NonGenericSubInterface extends GenericInterface<Long> {
    }

    /**
     * Mock method of sub interface with generic type argument.
     */
    @Test
    void mockMethodOfSubInterfaceWithGenericTypeArgument() {
        NonGenericSubInterface mock = new MockUp<NonGenericSubInterface>() {
            /**
             * Method.
             *
             * @param l
             *            the l
             */
            @Mock
            void method(Long l) {
                assertTrue(l > 0);
            }
        }.getMockInstance();

        mock.method(123L);
    }

    /**
     * Mock generic interface method.
     */
    @Test
    void mockGenericInterfaceMethod() {
        Comparable<Integer> cmp = new MockUp<Comparable<Integer>>() {
            /**
             * Compare to.
             *
             * @param i
             *            the i
             *
             * @return the int
             */
            @Mock
            int compareTo(Integer i) {
                assertEquals(123, i.intValue());
                return 2;
            }
        }.getMockInstance();

        assertEquals(2, cmp.compareTo(123));
    }
}
