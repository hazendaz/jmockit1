/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

/**
 * The Class MethodReflectionTest.
 */
final class MethodReflectionTest {

    /**
     * The Class SampleClass.
     */
    static class SampleClass {
        /**
         * Instantiates a new sample class.
         */
        SampleClass() {
        }

        /**
         * Public method.
         *
         * @param s
         *            the s
         *
         * @return the string
         */
        public String publicMethod(String s) {
            return "public-" + s;
        }

        /**
         * Throwing method.
         *
         * @param msg
         *            the msg
         *
         * @return the string
         */
        public String throwingMethod(String msg) {
            throw new RuntimeException(msg);
        }

        /**
         * Throwing checked exception.
         *
         * @return the string
         *
         * @throws Exception
         *             the exception
         */
        public String throwingCheckedException() throws Exception {
            throw new Exception("checked");
        }

        /**
         * Private static.
         *
         * @return the string
         */
        @SuppressWarnings("UnusedMethod")
        private static String privateStatic() {
            return "static-result";
        }

        /**
         * Add.
         *
         * @param a
         *            the a
         * @param b
         *            the b
         *
         * @return the int
         */
        public int add(int a, int b) {
            return a + b;
        }
    }

    /**
     * Instantiates a new method reflection test.
     */
    MethodReflectionTest() {
    }

    /**
     * Invoke public if available when method exists.
     */
    @Test
    void invokePublicIfAvailableWhenMethodExists() {
        SampleClass obj = new SampleClass();
        String result = MethodReflection.invokePublicIfAvailable(SampleClass.class, obj, "publicMethod",
                new Class<?>[] { String.class }, "test");
        assertEquals("public-test", result);
    }

    /**
     * Invoke public if available when method not found.
     */
    @Test
    void invokePublicIfAvailableWhenMethodNotFound() {
        SampleClass obj = new SampleClass();
        Object result = MethodReflection.invokePublicIfAvailable(SampleClass.class, obj, "nonExistentMethod",
                new Class<?>[] { String.class }, "test");
        assertNull(result);
    }

    /**
     * Invoke with checked throws invokes method.
     *
     * @throws Throwable
     *             the throwable
     */
    @Test
    void invokeWithCheckedThrowsInvokesMethod() throws Throwable {
        SampleClass obj = new SampleClass();
        String result = MethodReflection.invokeWithCheckedThrows(SampleClass.class, obj, "publicMethod",
                new Class<?>[] { String.class }, "hello");
        assertEquals("public-hello", result);
    }

    /**
     * Invoke with checked throws rethrows cause.
     */
    @Test
    void invokeWithCheckedThrowsRethrowsCause() {
        SampleClass obj = new SampleClass();
        assertThrows(Exception.class, () -> MethodReflection.invokeWithCheckedThrows(SampleClass.class, obj,
                "throwingCheckedException", new Class<?>[0]));
    }

    /**
     * Invoke method on instance via method.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void invokeMethodOnInstanceViaMethod() throws NoSuchMethodException {
        SampleClass obj = new SampleClass();
        Method method = SampleClass.class.getMethod("publicMethod", String.class);
        String result = MethodReflection.invoke(obj, method, "world");
        assertEquals("public-world", result);
    }

    /**
     * Invoke throwing runtime exception rethrows it.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void invokeThrowingRuntimeExceptionRethrowsIt() throws NoSuchMethodException {
        SampleClass obj = new SampleClass();
        Method method = SampleClass.class.getMethod("throwingMethod", String.class);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> MethodReflection.invoke(obj, method, "boom"));
        assertEquals("boom", ex.getMessage());
    }

    /**
     * Find compatible method used by deencapsulation.
     */
    @Test
    void findCompatibleMethodUsedByDeencapsulation() {
        Method method = MethodReflection.findCompatibleMethod(SampleClass.class, "publicMethod",
                new Class<?>[] { String.class });
        assertEquals("publicMethod", method.getName());
    }

    /**
     * Invoke by class and method name with compatible arg types.
     */
    @Test
    void invokeByClassAndMethodNameWithCompatibleArgTypes() {
        SampleClass obj = new SampleClass();
        String result = MethodReflection.invoke(SampleClass.class, obj, "publicMethod", new Class<?>[] { String.class },
                "compat");
        assertEquals("public-compat", result);
    }

    /**
     * Invoke by class and method name not found throws.
     */
    @Test
    void invokeByClassAndMethodNameNotFoundThrows() {
        SampleClass obj = new SampleClass();
        assertThrows(IllegalArgumentException.class, () -> MethodReflection.invoke(SampleClass.class, obj,
                "nonExistent", new Class<?>[] { String.class }, "x"));
    }

    /**
     * Find compatible method when not found throws.
     */
    @Test
    void findCompatibleMethodWhenNotFoundThrows() {
        assertThrows(IllegalArgumentException.class, () -> MethodReflection.findCompatibleMethod(SampleClass.class,
                "noSuchMethod", new Class<?>[] { String.class }));
    }

    /**
     * Find specified method in superclass.
     */
    @Test
    void findSpecifiedMethodInSuperclass() {
        /**
         * The Class Sub.
         */
        class Sub extends SampleClass {

            /**
             * Instantiates a new sub.
             */
            Sub() {
            }
        }
        Method method = MethodReflection.findCompatibleMethod(Sub.class, "publicMethod",
                new Class<?>[] { String.class });
        assertEquals("publicMethod", method.getName());
    }

    /**
     * Invoke method with illegal argument throws.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void invokeMethodWithIllegalArgumentThrows() throws NoSuchMethodException {
        SampleClass obj = new SampleClass();
        Method method = SampleClass.class.getMethod("add", int.class, int.class);
        assertThrows(IllegalArgumentException.class, () -> MethodReflection.invoke(obj, method, "wrong", "types"));
    }
}
