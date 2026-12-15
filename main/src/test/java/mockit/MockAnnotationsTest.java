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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;

import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.NameCallback;

import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.invocation.UnexpectedInvocation;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * The Class MockAnnotationsTest.
 */
@SuppressWarnings("JUnitTestMethodWithNoAssertions")
public final class MockAnnotationsTest {

    /** The code under test. */
    final CodeUnderTest codeUnderTest = new CodeUnderTest();
    /** The mock executed. */
    boolean mockExecuted;

    /**
     * The Class CodeUnderTest.
     */
    static class CodeUnderTest {
        /** The dependency. */
        private final Collaborator dependency = new Collaborator();

        /**
         * Instantiates a new code under test.
         */
        CodeUnderTest() {
        }

        /**
         * Do something.
         */
        void doSomething() {
            dependency.provideSomeService();
        }

        /**
         * Do something else.
         *
         * @param i
         *            the i
         *
         * @return the long
         */
        long doSomethingElse(int i) {
            return dependency.getThreadSpecificValue(i);
        }

        /**
         * Perform computation.
         *
         * @param a
         *            the a
         * @param b
         *            the b
         *
         * @return the int
         */
        int performComputation(int a, boolean b) {
            int i = dependency.getValue();
            List<?> results = dependency.complexOperation(a, i);

            if (b) {
                dependency.setValue(i + results.size());
            }

            return i;
        }
    }

    /**
     * The Class Collaborator.
     */
    @SuppressWarnings("UnusedDeclaration")
    static class Collaborator {
        /** The xyz. */
        static Object xyz;
        /** The value. */
        protected int value;

        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }

        /**
         * Instantiates a new collaborator.
         *
         * @param value
         *            the value
         */
        Collaborator(int value) {
            this.value = value;
        }

        /**
         * Do internal.
         *
         * @return the string
         */
        @Deprecated
        private static String doInternal() {
            return "123";
        }

        /**
         * Provide some service.
         */
        void provideSomeService() {
            throw new RuntimeException("Real provideSomeService() called");
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        int getValue() {
            return value;
        }

        /**
         * Sets the value.
         *
         * @param value
         *            the value
         */
        void setValue(int value) {
            this.value = value;
        }

        /**
         * Complex operation.
         *
         * @param input1
         *            the input1
         * @param otherInputs
         *            the other inputs
         *
         * @return the list
         */
        List<?> complexOperation(Object input1, Object... otherInputs) {
            return input1 == null ? List.of() : Arrays.asList(otherInputs);
        }

        /**
         * Simple operation.
         *
         * @param a
         *            the a
         * @param b
         *            the b
         * @param c
         *            the c
         */
        final void simpleOperation(int a, String b, Date c) {
        }

        /**
         * Get thread specific value.
         *
         * @param i
         *            the i
         *
         * @return the long
         */
        long getThreadSpecificValue(int i) {
            return Thread.currentThread().getId() + i;
        }
    }

    // Mocks without expectations //////////////////////////////////////////////////////////////////////////////////////

    /**
     * The Class MockCollaborator1.
     */
    static class MockCollaborator1 extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator1.
         */
        MockCollaborator1() {
        }

        /**
         * Provide some service.
         */
        @Mock
        void provideSomeService() {
        }
    }

    /**
     * Mock with no expectations passing mock instance.
     */
    @Test
    public void mockWithNoExpectationsPassingMockInstance() {
        new MockCollaborator1();

        codeUnderTest.doSomething();
    }

    // TODO 12/2/2023 yukkes Mocked method must be checked if it exists in the calling class.
    /**
     * Attempt to set up mock for class lacking a matching real method.
     */
    @Disabled("Mocked method must be checked if it exists in the calling class.")
    @Test
    public void attemptToSetUpMockForClassLackingAMatchingRealMethod() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new MockForClassWithoutRealMethod());
    }

    /**
     * The Class MockForClassWithoutRealMethod.
     */
    static final class MockForClassWithoutRealMethod extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock for class without real method.
         */
        MockForClassWithoutRealMethod() {
        }

        /**
         * No matching real method.
         */
        @Mock
        void noMatchingRealMethod() {
        }
    }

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

        /**
         * Method.
         *
         * @param ii
         *            the ii
         * @param l
         *            the l
         * @param ss
         *            the ss
         * @param ll
         *            the ll
         *
         * @return the string
         */
        String method(int[] ii, T l, String[][] ss, T[] ll);
    }

    /**
     * The Interface NonGenericSubInterface.
     */
    public interface NonGenericSubInterface extends GenericInterface<Long> {
    }

    /**
     * The Class MockForNonGenericSubInterface.
     */
    public static final class MockForNonGenericSubInterface extends MockUp<NonGenericSubInterface> {
        /**
         * Instantiates a new mock for non generic sub interface.
         */
        public MockForNonGenericSubInterface() {
        }

        /**
         * Method.
         *
         * @param l
         *            the l
         */
        @Mock(invocations = 1)
        public void method(Long l) {
            assertTrue(l > 0);
        }

        /**
         * Method.
         *
         * @param ii
         *            the ii
         * @param l
         *            the l
         * @param ss
         *            the ss
         * @param ll
         *            the ll
         *
         * @return the string
         */
        @Mock
        public String method(int[] ii, Long l, String[][] ss, Long[] ll) {
            assertTrue(ii.length > 0 && l > 0);
            return "mocked";
        }
    }

    /**
     * Mock method of sub interface with generic type argument.
     */
    @Test
    public void mockMethodOfSubInterfaceWithGenericTypeArgument() {
        NonGenericSubInterface mock = new MockForNonGenericSubInterface().getMockInstance();

        mock.method(123L);
        assertEquals("mocked", mock.method(new int[] { 1 }, 45L, null, null));
    }

    /**
     * Mock method of generic interface with array and generic type argument.
     */
    @Test
    public void mockMethodOfGenericInterfaceWithArrayAndGenericTypeArgument() {
        GenericInterface<Long> mock = new MockUp<GenericInterface<Long>>() {
            /**
             * Method.
             *
             * @param ii
             *            the ii
             * @param l
             *            the l
             * @param ss
             *            the ss
             * @param tt
             *            the tt
             *
             * @return the string
             */
            @Mock
            String method(int[] ii, Long l, String[][] ss, Long[] tt) {
                assertTrue(ii.length > 0 && l > 0);
                return "mocked";
            }
        }.getMockInstance();

        assertEquals("mocked", mock.method(new int[] { 1 }, 45L, null, null));
    }

    /**
     * Set up mocks from inner mock class with mock constructor.
     */
    @Test
    public void setUpMocksFromInnerMockClassWithMockConstructor() {
        new MockCollaborator4();
        assertFalse(mockExecuted);

        new CodeUnderTest().doSomething();

        assertTrue(mockExecuted);
    }

    /**
     * The Class MockCollaborator4.
     */
    class MockCollaborator4 extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator4.
         */
        MockCollaborator4() {
        }

        /**
         * Init.
         */
        @Mock
        void $init() {
            mockExecuted = true;
        }

        /**
         * Provide some service.
         */
        @Mock
        void provideSomeService() {
        }
    }

    // Mocks WITH expectations /////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Set up mocks containing expectations.
     */
    @Test
    public void setUpMocksContainingExpectations() {
        new MockCollaboratorWithExpectations();

        int result = codeUnderTest.performComputation(2, true);

        assertEquals(0, result);
    }

    /**
     * The Class MockCollaboratorWithExpectations.
     */
    static class MockCollaboratorWithExpectations extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with expectations.
         */
        MockCollaboratorWithExpectations() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock(minInvocations = 1)
        int getValue() {
            return 0;
        }

        /**
         * Sets the value.
         *
         * @param value
         *            the value
         */
        @Mock(maxInvocations = 2)
        void setValue(int value) {
            assertEquals(1, value);
        }

        /**
         * Complex operation.
         *
         * @param input1
         *            the input1
         * @param otherInputs
         *            the other inputs
         *
         * @return the list
         */
        @Mock
        List<?> complexOperation(Object input1, Object... otherInputs) {
            int i = (Integer) otherInputs[0];
            assertEquals(0, i);

            List<Integer> values = new ArrayList<Integer>();
            values.add((Integer) input1);
            return values;
        }

        /**
         * Provide some service.
         */
        @Mock(invocations = 0)
        void provideSomeService() {
        }
    }

    // TODO 12/2/2023 yukkes Determination of the number of method calls is not yet implemented.
    /**
     * Set up mock with min invocations expectation but fail it.
     */
    @Disabled("Determination of the number of method calls is not yet implemented.")
    @Test
    public void setUpMockWithMinInvocationsExpectationButFailIt() {
        Assertions.assertThrows(MissingInvocation.class, () -> new MockCollaboratorWithMinInvocationsExpectation());
    }

    /**
     * The Class MockCollaboratorWithMinInvocationsExpectation.
     */
    static class MockCollaboratorWithMinInvocationsExpectation extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with min invocations expectation.
         */
        MockCollaboratorWithMinInvocationsExpectation() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock(minInvocations = 2)
        int getValue() {
            return 1;
        }
    }

    // TODO 12/2/2023 yukkes Determination of the number of method calls is not yet implemented.
    /**
     * Set up mock with max invocations expectation but fail it.
     */
    @Disabled("Determination of the number of method calls is not yet implemented.")
    @Test
    public void setUpMockWithMaxInvocationsExpectationButFailIt() {
        new MockCollaboratorWithMaxInvocationsExpectation();

        Assertions.assertThrows(UnexpectedInvocation.class, () -> new Collaborator().setValue(23));
    }

    /**
     * The Class MockCollaboratorWithMaxInvocationsExpectation.
     */
    static class MockCollaboratorWithMaxInvocationsExpectation extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with max invocations expectation.
         */
        MockCollaboratorWithMaxInvocationsExpectation() {
        }

        /**
         * Sets the value.
         *
         * @param v
         *            the v
         */
        @Mock(maxInvocations = 0)
        void setValue(int v) {
            assertEquals(23, v);
        }
    }

    // TODO 12/2/2023 yukkes Determination of the number of method calls is not yet implemented.
    /**
     * Set up mock with invocations expectation but fail it.
     */
    @Disabled("Determination of the number of method calls is not yet implemented.")
    @Test
    public void setUpMockWithInvocationsExpectationButFailIt() {
        new MockCollaboratorWithInvocationsExpectation();

        Assertions.assertThrows(UnexpectedInvocation.class, () -> {
            codeUnderTest.doSomething();
            codeUnderTest.doSomething();
        });
    }

    /**
     * The Class MockCollaboratorWithInvocationsExpectation.
     */
    static class MockCollaboratorWithInvocationsExpectation extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with invocations expectation.
         */
        MockCollaboratorWithInvocationsExpectation() {
        }

        /**
         * Provide some service.
         */
        @Mock(invocations = 1)
        void provideSomeService() {
        }
    }

    // Reentrant mocks /////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Set up reentrant mock.
     */
    @Test
    public void setUpReentrantMock() {
        new MockCollaboratorWithReentrantMock();

        Assertions.assertThrows(RuntimeException.class, () -> codeUnderTest.doSomething());
    }

    /**
     * The Class MockCollaboratorWithReentrantMock.
     */
    static class MockCollaboratorWithReentrantMock extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with reentrant mock.
         */
        MockCollaboratorWithReentrantMock() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        int getValue() {
            return 123;
        }

        /**
         * Provide some service.
         *
         * @param inv
         *            the inv
         */
        @Mock(invocations = 1)
        void provideSomeService(Invocation inv) {
            inv.proceed();
        }
    }

    // Mocks for constructors and static methods ///////////////////////////////////////////////////////////////////////

    /**
     * Set up mock for constructor.
     */
    @Test
    public void setUpMockForConstructor() {
        new MockCollaboratorWithConstructorMock();

        new Collaborator(5);
    }

    /**
     * The Class MockCollaboratorWithConstructorMock.
     */
    static class MockCollaboratorWithConstructorMock extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator with constructor mock.
         */
        MockCollaboratorWithConstructorMock() {
        }

        /**
         * Init.
         *
         * @param value
         *            the value
         */
        @Mock(invocations = 1)
        void $init(int value) {
            assertEquals(5, value);
        }
    }

    /**
     * Set up mock for static method.
     */
    @Test
    public void setUpMockForStaticMethod() {
        new MockCollaboratorForStaticMethod();

        // noinspection deprecation
        Collaborator.doInternal();
    }

    /**
     * The Class MockCollaboratorForStaticMethod.
     */
    static class MockCollaboratorForStaticMethod extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator for static method.
         */
        MockCollaboratorForStaticMethod() {
        }

        /**
         * Do internal.
         *
         * @return the string
         */
        @Mock(invocations = 1)
        static String doInternal() {
            return "";
        }
    }

    /**
     * Set up mock for subclass constructor.
     */
    @Test
    public void setUpMockForSubclassConstructor() {
        new MockSubCollaborator();

        new SubCollaborator(31);
    }

    /**
     * The Class SubCollaborator.
     */
    static class SubCollaborator extends Collaborator {
        /**
         * Instantiates a new sub collaborator.
         *
         * @param i
         *            the i
         */
        SubCollaborator(int i) {
            throw new RuntimeException(String.valueOf(i));
        }

        @Override
        void provideSomeService() {
            value = 123;
        }
    }

    /**
     * The Class MockSubCollaborator.
     */
    static class MockSubCollaborator extends MockUp<SubCollaborator> {
        /**
         * Instantiates a new mock sub collaborator.
         */
        MockSubCollaborator() {
        }

        /**
         * Init.
         *
         * @param i
         *            the i
         */
        @Mock(invocations = 1)
        void $init(int i) {
            assertEquals(31, i);
        }

        /**
         * Do nothing.
         */
        @SuppressWarnings("UnusedDeclaration")
        native void doNothing();
    }

    /**
     * Set up mocks for class hierarchy.
     */
    @Test
    public void setUpMocksForClassHierarchy() {
        new MockUp<SubCollaborator>() {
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
            }

            /**
             * Provide some service.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void provideSomeService(Invocation inv) {
                SubCollaborator it = inv.getInvokedInstance();
                it.value = 45;
            }

            /**
             * Get value.
             *
             * @param inv
             *            the inv
             *
             * @return the int
             */
            @Mock
            int getValue(Invocation inv) {
                assertNotNull(inv.getInvokedInstance());
                // The value of "it" is undefined here; it will be null if this is the first mock invocation reaching
                // this
                // mock class instance, or the last instance of the mocked subclass if a previous invocation of a mock
                // method whose mocked method is defined in the subclass occurred on this mock class instance.
                return 123;
            }
        };

        SubCollaborator collaborator = new SubCollaborator(123);
        collaborator.provideSomeService();
        assertEquals(45, collaborator.value);
        assertEquals(123, collaborator.getValue());
    }

    /**
     * Mock native method in class with register natives.
     */
    @Test
    public void mockNativeMethodInClassWithRegisterNatives() {
        // Native methods annotated with IntrinsicCandidate cannot be mocked.
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            MockSystem mockUp = new MockSystem();
            assertEquals(0, System.nanoTime());

            mockUp.onTearDown();
            assertTrue(System.nanoTime() > 0);
        });
    }

    /**
     * The Class MockSystem.
     */
    static class MockSystem extends MockUp<System> {
        /**
         * Instantiates a new mock system.
         */
        MockSystem() {
        }

        /**
         * Nano time.
         *
         * @return the long
         */
        @Mock
        public static long nanoTime() {
            return 0;
        }
    }

    /**
     * Mock native method in class without register natives.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockNativeMethodInClassWithoutRegisterNatives() throws Exception {
        // Native methods annotated with IntrinsicCandidate cannot be mocked.
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            MockFloat mockUp = new MockFloat();
            assertEquals(0.0, Float.intBitsToFloat(2243019), 0.0);

            mockUp.onTearDown();
            assertTrue(Float.intBitsToFloat(2243019) > 0);
        });
    }

    /**
     * The Class MockFloat.
     */
    static class MockFloat extends MockUp<Float> {
        /**
         * Instantiates a new mock float.
         */
        MockFloat() {
        }

        /**
         * Int bits to float.
         *
         * @param bits
         *            the bits
         *
         * @return the float
         */
        @SuppressWarnings("UnusedDeclaration")
        @Mock
        public static float intBitsToFloat(int bits) {
            return 0;
        }
    }

    /**
     * Set up mock for jre class.
     */
    @Test
    public void setUpMockForJREClass() {
        MockThread mockThread = new MockThread();

        Thread.currentThread().interrupt();

        assertTrue(mockThread.interrupted);
    }

    /**
     * The Class MockThread.
     */
    public static class MockThread extends MockUp<Thread> {
        /** The interrupted. */
        boolean interrupted;

        /**
         * Instantiates a new mock thread.
         */
        public MockThread() {
        }

        /**
         * Interrupt.
         */
        @Mock(invocations = 1)
        public void interrupt() {
            interrupted = true;
        }
    }

    // Stubbing of static class initializers ///////////////////////////////////////////////////////////////////////////

    /**
     * The Class ClassWithStaticInitializers.
     */
    static class ClassWithStaticInitializers {
        /** The str. */
        static String str = "initialized"; // if final it would be a compile-time constant
        /** The obj. */
        static final Object obj = new Object(); // constant, but only at runtime

        /**
         * Instantiates a new class with static initializers.
         */
        ClassWithStaticInitializers() {
        }

        static {
            System.exit(1);
        }

        /**
         * Do something.
         */
        static void doSomething() {
        }

        static {
            try {
                Class.forName("NonExistentClass");
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Mock static initializer.
     */
    @Test
    public void mockStaticInitializer() {
        new MockUp<ClassWithStaticInitializers>() {
            /**
             * Clinit.
             */
            @Mock(invocations = 1)
            void $clinit() {
            }
        };

        ClassWithStaticInitializers.doSomething();

        assertNull(ClassWithStaticInitializers.str);
        assertNull(ClassWithStaticInitializers.obj);
    }

    /**
     * The Class AnotherClassWithStaticInitializers.
     */
    static class AnotherClassWithStaticInitializers {
        static {
            System.exit(1);
        }

        /**
         * Instantiates a new another class with static initializers.
         */
        AnotherClassWithStaticInitializers() {
        }

        /**
         * Do something.
         */
        static void doSomething() {
            throw new RuntimeException();
        }
    }

    /**
     * Stub out static initializer.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void stubOutStaticInitializer() throws Exception {
        new MockForClassWithInitializer();

        AnotherClassWithStaticInitializers.doSomething();
    }

    /**
     * The Class MockForClassWithInitializer.
     */
    static class MockForClassWithInitializer extends MockUp<AnotherClassWithStaticInitializers> {
        /**
         * Instantiates a new mock for class with initializer.
         */
        MockForClassWithInitializer() {
        }

        /**
         * Clinit.
         */
        @Mock
        void $clinit() {
        }

        /**
         * Do something.
         */
        @Mock(minInvocations = 1, maxInvocations = 1)
        void doSomething() {
        }
    }

    /**
     * The Class YetAnotherClassWithStaticInitializer.
     */
    static class YetAnotherClassWithStaticInitializer {
        static {
            System.loadLibrary("none.dll");
        }

        /**
         * Instantiates a new yet another class with static initializer.
         */
        YetAnotherClassWithStaticInitializer() {
        }

        /**
         * Do something.
         */
        static void doSomething() {
        }
    }

    /**
     * The Class MockForYetAnotherClassWithInitializer.
     */
    static class MockForYetAnotherClassWithInitializer extends MockUp<YetAnotherClassWithStaticInitializer> {
        /**
         * Instantiates a new mock for yet another class with initializer.
         */
        MockForYetAnotherClassWithInitializer() {
        }

        /**
         * Clinit.
         */
        @Mock
        void $clinit() {
        }
    }

    // Other tests /////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Stub out static initializer with empty mock class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void stubOutStaticInitializerWithEmptyMockClass() throws Exception {
        new MockForYetAnotherClassWithInitializer();

        YetAnotherClassWithStaticInitializer.doSomething();
    }

    /**
     * Mock jre interface.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockJREInterface() throws Exception {
        CallbackHandler callbackHandler = new MockCallbackHandler().getMockInstance();

        callbackHandler.handle(new Callback[] { new NameCallback("Enter name:") });
    }

    /**
     * The Class MockCallbackHandler.
     */
    public static class MockCallbackHandler extends MockUp<CallbackHandler> {
        /**
         * Instantiates a new mock callback handler.
         */
        public MockCallbackHandler() {
        }

        /**
         * Handle.
         *
         * @param callbacks
         *            the callbacks
         */
        @Mock(invocations = 1)
        public void handle(Callback[] callbacks) {
            assertEquals(1, callbacks.length);
            assertTrue(callbacks[0] instanceof NameCallback);
        }
    }

    /**
     * Mock jre interface with mock up.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockJREInterfaceWithMockUp() throws Exception {
        CallbackHandler callbackHandler = new MockUp<CallbackHandler>() {
            /**
             * Handle.
             *
             * @param callbacks
             *            the callbacks
             */
            @Mock(invocations = 1)
            void handle(Callback[] callbacks) {
                assertEquals(1, callbacks.length);
                assertTrue(callbacks[0] instanceof NameCallback);
            }
        }.getMockInstance();

        callbackHandler.handle(new Callback[] { new NameCallback("Enter name:") });
    }

    /**
     * The Interface AnInterface.
     */
    public interface AnInterface {
        /**
         * Do something.
         *
         * @return the int
         */
        int doSomething();
    }

    /**
     * Mock public interface with mock up having invocation parameter.
     */
    @Test
    public void mockPublicInterfaceWithMockUpHavingInvocationParameter() {
        AnInterface obj = new MockUp<AnInterface>() {
            /**
             * Do something.
             *
             * @param inv
             *            the inv
             *
             * @return the int
             */
            @Mock
            int doSomething(Invocation inv) {
                assertNotNull(inv.getInvokedInstance());
                return 122 + inv.getInvocationCount();
            }
        }.getMockInstance();

        assertEquals(123, obj.doSomething());
    }

    /**
     * The Class AnAbstractClass.
     */
    abstract static class AnAbstractClass {
        /**
         * Instantiates a new an abstract class.
         */
        AnAbstractClass() {
        }

        /**
         * Do something.
         *
         * @return the int
         */
        abstract int doSomething();
    }

    /**
     * Mock abstract class with mock for abstract method having invocation parameter.
     *
     * @param <A>
     *            the a
     */
    @Test
    public <A extends AnAbstractClass> void mockAbstractClassWithMockForAbstractMethodHavingInvocationParameter() {
        final AnAbstractClass obj = new AnAbstractClass() {
            @Override
            int doSomething() {
                return 0;
            }
        };

        new MockUp<A>() {
            /**
             * Do something.
             *
             * @param inv
             *            the inv
             *
             * @return the int
             */
            @Mock
            int doSomething(Invocation inv) {
                assertSame(obj, inv.getInvokedInstance());
                Method invokedMethod = inv.getInvokedMember();
                assertTrue(AnAbstractClass.class.isAssignableFrom(invokedMethod.getDeclaringClass()));
                return 123;
            }
        };

        assertEquals(123, obj.doSomething());
    }

    /**
     * The Interface AnotherInterface.
     */
    interface AnotherInterface {
        /**
         * Do something.
         *
         * @return the int
         */
        int doSomething();
    }

    /** The interface instance. */
    AnotherInterface interfaceInstance;

    /**
     * Instantiates a new mock annotations test.
     */
    public MockAnnotationsTest() {
    }

    /**
     * Attempt to proceed into interface implementation.
     */
    @Test
    public void attemptToProceedIntoInterfaceImplementation() {
        interfaceInstance = new MockUp<AnotherInterface>() {
            /**
             * Do something.
             *
             * @param inv
             *            the inv
             *
             * @return the int
             */
            @Mock
            int doSomething(Invocation inv) {
                return inv.proceed();
            }
        }.getMockInstance();

        Throwable exception = Assertions.assertThrows(UnsupportedOperationException.class,
                () -> interfaceInstance.doSomething());
        assertEquals("Cannot proceed into abstract/interface method", exception.getMessage());
    }

    /**
     * Mock non public interface with mock up having invocation parameter.
     */
    @Test
    public void mockNonPublicInterfaceWithMockUpHavingInvocationParameter() {
        interfaceInstance = new MockUp<AnotherInterface>() {
            /**
             * Do something.
             *
             * @param inv
             *            the inv
             *
             * @return the int
             */
            @Mock
            int doSomething(Invocation inv) {
                AnotherInterface invokedInstance = inv.getInvokedInstance();
                assertSame(interfaceInstance, invokedInstance);

                int invocationCount = inv.getInvocationCount();
                assertTrue(invocationCount > 0);

                return invocationCount == 1 ? invokedInstance.doSomething() : 123;
            }
        }.getMockInstance();

        assertEquals(123, interfaceInstance.doSomething());
    }

    /**
     * Mock generic interface with mock up having invocation parameter.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockGenericInterfaceWithMockUpHavingInvocationParameter() throws Exception {
        Callable<String> mock = new MockUp<Callable<String>>() {
            /**
             * Call.
             *
             * @param inv
             *            the inv
             *
             * @return the string
             */
            @Mock
            String call(Invocation inv) {
                return "mocked";
            }
        }.getMockInstance();

        assertEquals("mocked", mock.call());
    }

    /**
     * The Class GenericClass.
     *
     * @param <T>
     *            the t
     */
    static class GenericClass<T> {
        /**
         * Instantiates a new generic class.
         */
        GenericClass() {
        }

        /**
         * Do something.
         *
         * @return the t
         */
        T doSomething() {
            return null;
        }
    }

    /**
     * Mock generic class with mock up having invocation parameter.
     */
    @Test
    public void mockGenericClassWithMockUpHavingInvocationParameter() {
        new MockUp<GenericClass<String>>() {
            /**
             * Do something.
             *
             * @param inv
             *            the inv
             *
             * @return the string
             */
            @Mock
            String doSomething(Invocation inv) {
                return "mocked";
            }
        };

        GenericClass<String> mock = new GenericClass<String>();
        assertEquals("mocked", mock.doSomething());
    }

    /**
     * Stubbed out annotated method in mocked class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void stubbedOutAnnotatedMethodInMockedClass() throws Exception {
        new MockCollaborator7();

        assertTrue(Collaborator.class.getDeclaredMethod("doInternal").isAnnotationPresent(Deprecated.class));
    }

    /**
     * The Class MockCollaborator7.
     */
    static class MockCollaborator7 extends MockUp<Collaborator> {
        /**
         * Instantiates a new mock collaborator7.
         */
        MockCollaborator7() {
        }

        /**
         * Do internal.
         *
         * @return the string
         */
        @Mock
        String doInternal() {
            return null;
        }

        /**
         * Provide some service.
         */
        @Mock
        void provideSomeService() {
        }
    }

    /**
     * Concurrent mock.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void concurrentMock() throws Exception {
        new MockUp<Collaborator>() {
            /**
             * Get thread specific value.
             *
             * @param i
             *            the i
             *
             * @return the long
             */
            @Mock
            long getThreadSpecificValue(int i) {
                return Thread.currentThread().getId() + 123;
            }
        };

        Thread[] threads = new Thread[5];

        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread() {
                @Override
                public void run() {
                    long threadSpecificValue = Thread.currentThread().getId() + 123;
                    long actualValue = new CodeUnderTest().doSomethingElse(0);
                    assertEquals(threadSpecificValue, actualValue);
                }
            };
        }

        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    /**
     * Mock up affects instances of specified subclass and not of base class.
     */
    @Test
    public void mockUpAffectsInstancesOfSpecifiedSubclassAndNotOfBaseClass() {
        new MockUpForSubclass();

        // Mocking applies to instance methods executed on instances of the subclass:
        assertEquals(123, new SubCollaborator(5).getValue());

        // And to static methods from any class in the hierarchy:
        // noinspection deprecation
        assertEquals("mocked", Collaborator.doInternal());

        // But not to instance methods executed on instances of the base class:
        assertEquals(62, new Collaborator(62).getValue());
    }

    /**
     * The Class MockUpForSubclass.
     */
    static class MockUpForSubclass extends MockUp<SubCollaborator> {
        /**
         * Instantiates a new mock up for subclass.
         */
        MockUpForSubclass() {
        }

        /**
         * Init.
         *
         * @param i
         *            the i
         */
        @Mock
        void $init(int i) {
        }

        /**
         * Do internal.
         *
         * @return the string
         */
        @Mock
        String doInternal() {
            return "mocked";
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        int getValue() {
            return 123;
        }
    }
}
