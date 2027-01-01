/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.security.CodeSource;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The Class UtilitiesTest.
 */
final class UtilitiesTest {

    /**
     * The Annotation TestAnnotation.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface TestAnnotation {
    }

    /**
     * The Class AnnotatedClass.
     */
    static class AnnotatedClass {
        /**
         * Instantiates a new annotated class.
         */
        AnnotatedClass() {
        }

        /**
         * Annotated method.
         */
        @TestAnnotation
        public void annotatedMethod() {
        }

        /**
         * Unannotated method.
         */
        public void unannotatedMethod() {
        }

        /**
         * Private annotated method.
         */
        @SuppressWarnings("UnusedMethod")
        @TestAnnotation
        private void privateAnnotatedMethod() {
        }
    }

    /**
     * Instantiates a new utilities test.
     */
    UtilitiesTest() {
    }

    /**
     * Gets the annotated method finds public annotated method.
     */
    @Test
    void getAnnotatedMethodFindsPublicAnnotatedMethod() {
        Method method = Utilities.getAnnotatedMethod(AnnotatedClass.class, TestAnnotation.class);
        assertNotNull(method);
        assertEquals("annotatedMethod", method.getName());
    }

    /**
     * Gets the annotated method returns null when not found.
     */
    @Test
    void getAnnotatedMethodReturnsNullWhenNotFound() {
        Method method = Utilities.getAnnotatedMethod(AnnotatedClass.class, Deprecated.class);
        assertNull(method);
    }

    /**
     * Gets the annotated declared method finds declared annotated method.
     */
    @Test
    void getAnnotatedDeclaredMethodFindsDeclaredAnnotatedMethod() {
        Method method = Utilities.getAnnotatedDeclaredMethod(AnnotatedClass.class, TestAnnotation.class);
        assertNotNull(method);
        // Should find one of the annotated declared methods
        assertNotNull(method.getAnnotation(TestAnnotation.class));
    }

    /**
     * Gets the annotated declared method returns null when not found.
     */
    @Test
    void getAnnotatedDeclaredMethodReturnsNullWhenNotFound() {
        Method method = Utilities.getAnnotatedDeclaredMethod(AnnotatedClass.class, Deprecated.class);
        assertNull(method);
    }

    /**
     * Gets the class type from class.
     */
    @Test
    void getClassTypeFromClass() {
        Class<?> type = Utilities.getClassType(String.class);
        assertEquals(String.class, type);
    }

    /**
     * Gets the class type from parameterized type.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void getClassTypeFromParameterizedType() throws NoSuchMethodException {
        // Get a ParameterizedType from a method return type
        Method method = AnnotatedWithGeneric.class.getMethod("getList");
        Type genericReturnType = method.getGenericReturnType();
        assertTrue(genericReturnType instanceof ParameterizedType);
        Class<?> type = Utilities.getClassType(genericReturnType);
        assertEquals(List.class, type);
    }

    /**
     * Gets the class type from generic array type.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void getClassTypeFromGenericArrayType() throws NoSuchMethodException {
        // Get a GenericArrayType
        Method method = AnnotatedWithGeneric.class.getMethod("getArray");
        Type genericReturnType = method.getGenericReturnType();
        assertTrue(genericReturnType instanceof GenericArrayType);
        Class<?> type = Utilities.getClassType(genericReturnType);
        assertEquals(Object.class, type);
    }

    /**
     * Gets the class type from type variable.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void getClassTypeFromTypeVariable() throws NoSuchMethodException {
        // Get a TypeVariable
        Method method = AnnotatedWithGeneric.class.getMethod("getT");
        Type genericReturnType = method.getGenericReturnType();
        assertTrue(genericReturnType instanceof TypeVariable);
        Class<?> type = Utilities.getClassType(genericReturnType);
        assertNotNull(type);
    }

    /**
     * Gets the class type from wildcard type.
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @Test
    void getClassTypeFromWildcardType() throws NoSuchMethodException {
        // Get a WildcardType from a bounded generic parameter
        Method method = AnnotatedWithGeneric.class.getMethod("getWildcard");
        Type genericReturnType = method.getGenericReturnType();
        // The return type is List<? extends Number>
        assertTrue(genericReturnType instanceof ParameterizedType);
        Type wildcard = ((ParameterizedType) genericReturnType).getActualTypeArguments()[0];
        assertTrue(wildcard instanceof WildcardType);
        Class<?> type = Utilities.getClassType(wildcard);
        assertEquals(Number.class, type);
    }

    /**
     * Contains reference returns true when found.
     */
    @Test
    void containsReferenceReturnsTrueWhenFound() {
        Object obj = new Object();
        List<Object> list = Arrays.asList(new Object(), obj, new Object());
        assertTrue(Utilities.containsReference(list, obj));
    }

    /**
     * Contains reference returns false when not found.
     */
    @Test
    void containsReferenceReturnsFalseWhenNotFound() {
        Object obj = new Object();
        List<Object> list = Arrays.asList(new Object(), new Object());
        // containsReference uses == (identity), obj is not in list
        boolean result = Utilities.containsReference(list, obj);
        // We can't guarantee false for equal objects, but new instances should differ
        assertEquals(false, result);
    }

    /**
     * Contains reference returns true for null in list.
     */
    @Test
    void containsReferenceReturnsTrueForNullInList() {
        List<Object> list = Arrays.asList(null, new Object());
        assertTrue(Utilities.containsReference(list, null));
    }

    /**
     * Gets the class file location path from class.
     */
    @Test
    void getClassFileLocationPathFromClass() {
        // Use a class that has a code source (from a jar or classpath)
        String path = Utilities.getClassFileLocationPath(UtilitiesTest.class);
        assertNotNull(path);
        assertFalse(path.isEmpty());
    }

    /**
     * Gets the class file location path from code source.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void getClassFileLocationPathFromCodeSource() throws Exception {
        CodeSource codeSource = UtilitiesTest.class.getProtectionDomain().getCodeSource();
        if (codeSource != null) {
            String path = Utilities.getClassFileLocationPath(codeSource);
            assertNotNull(path);
            assertFalse(path.isEmpty());
        }
    }

    /**
     * Assert false.
     *
     * @param b
     *            the b
     */
    static void assertFalse(boolean b) {
        assertEquals(false, b);
    }

    /**
     * Is empty.
     *
     * @param s
     *            the s
     *
     * @return true, if successful
     */
    static boolean isEmpty(String s) {
        return s == null || s.isEmpty();
    }

    /**
     * Is empty.
     *
     * @param arr
     *            the arr
     *
     * @return true, if successful
     */
    static boolean isEmpty(String[] arr) {
        return arr == null || arr.length == 0;
    }
}

/**
 * The Class AnnotatedWithGeneric.
 *
 * @param <T>
 *            the t
 */
class AnnotatedWithGeneric<T> {
    /**
     * Instantiates a new annotated with generic.
     */
    AnnotatedWithGeneric() {
    }

    /**
     * Gets the list.
     *
     * @return the list
     */
    public List<String> getList() {
        return null;
    }

    /**
     * Gets the array.
     *
     * @return the array
     */
    public T[] getArray() {
        return null;
    }

    /**
     * Gets the t.
     *
     * @return the t
     */
    public T getT() {
        return null;
    }

    /**
     * Gets the wildcard.
     *
     * @return the wildcard
     */
    public List<? extends Number> getWildcard() {
        return null;
    }
}
