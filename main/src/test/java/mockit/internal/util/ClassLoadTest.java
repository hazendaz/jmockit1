/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassLoadTest.
 */
final class ClassLoadTest {

    /**
     * Instantiates a new class load test.
     */
    ClassLoadTest() {
    }

    /**
     * Load class by internal name returns correct class.
     */
    @Test
    void loadClassByInternalNameReturnsCorrectClass() {
        Class<String> cls = ClassLoad.loadByInternalName("java/lang/String");
        assertEquals(String.class, cls);
    }

    /**
     * Load class by name returns correct class.
     */
    @Test
    void loadClassByNameReturnsCorrectClass() {
        Class<Integer> cls = ClassLoad.loadClass("java.lang.Integer");
        assertEquals(Integer.class, cls);
    }

    /**
     * Load class throws for unknown class.
     */
    @Test
    void loadClassThrowsForUnknownClass() {
        assertThrows(IllegalArgumentException.class, () -> ClassLoad.loadClass("com.example.DoesNotExist"));
    }

    /**
     * Load class at startup returns correct class.
     */
    @Test
    void loadClassAtStartupReturnsCorrectClass() {
        Class<String> cls = ClassLoad.loadClassAtStartup("java.lang.String");
        assertEquals(String.class, cls);
    }

    /**
     * Load class at startup throws for unknown class.
     */
    @Test
    void loadClassAtStartupThrowsForUnknownClass() {
        assertThrows(IllegalArgumentException.class, () -> ClassLoad.loadClassAtStartup("com.example.DoesNotExist"));
    }

    /**
     * Load class with loader returns null for unknown class.
     */
    @Test
    void loadClassWithLoaderReturnsNullForUnknownClass() {
        Class<?> cls = ClassLoad.loadClass(ClassLoadTest.class.getClassLoader(), "com.example.DoesNotExist");
        assertNull(cls);
    }

    /**
     * Load class with null loader returns null for unknown class.
     */
    @Test
    void loadClassWithNullLoaderReturnsNullForUnknownClass() {
        // Bootstrap classloader - can load JDK classes but not application classes
        Class<?> cls = ClassLoad.loadClass(null, "com.example.DoesNotExist");
        assertNull(cls);
    }

    /**
     * Load from loader returns correct class.
     */
    @Test
    void loadFromLoaderReturnsCorrectClass() {
        Class<String> cls = ClassLoad.loadFromLoader(ClassLoadTest.class.getClassLoader(), "java.lang.String");
        assertEquals(String.class, cls);
    }

    /**
     * Load from loader throws for unknown class.
     */
    @Test
    void loadFromLoaderThrowsForUnknownClass() {
        assertThrows(IllegalArgumentException.class,
                () -> ClassLoad.loadFromLoader(ClassLoadTest.class.getClassLoader(), "com.example.DoesNotExist"));
    }

    /**
     * Search type in classpath returns class when found.
     */
    @Test
    void searchTypeInClasspathReturnsClassWhenFound() {
        Class<? extends String> cls = ClassLoad.searchTypeInClasspath("java.lang.String");
        assertEquals(String.class, cls);
    }

    /**
     * Search type in classpath returns null for unknown class.
     */
    @Test
    void searchTypeInClasspathReturnsNullForUnknownClass() {
        Class<?> cls = ClassLoad.searchTypeInClasspath("com.example.DoesNotExist");
        assertNull(cls);
    }

    /**
     * Search type in classpath with initialize true.
     */
    @Test
    void searchTypeInClasspathWithInitializeTrue() {
        Class<?> cls = ClassLoad.searchTypeInClasspath("java.lang.String", true);
        assertNotNull(cls);
        assertEquals(String.class, cls);
    }

    /**
     * Register loaded class and retrieve.
     */
    @Test
    void registerLoadedClassAndRetrieve() {
        ClassLoad.registerLoadedClass(ClassLoadTest.class);
        Class<ClassLoadTest> cls = ClassLoad.loadClass(ClassLoadTest.class.getName());
        assertEquals(ClassLoadTest.class, cls);
    }

    /**
     * Gets the super class for known class.
     */
    @Test
    void getSuperClassForKnownClass() {
        String superClass = ClassLoad.getSuperClass("java/lang/String");
        assertEquals("java/lang/Object", superClass);
    }

    /**
     * Gets the super class returns object for object itself.
     */
    @Test
    void getSuperClassReturnsObjectForObjectItself() {
        String superClass = ClassLoad.getSuperClass("java/lang/Object");
        assertEquals(ClassLoad.OBJECT, superClass);
    }

    /**
     * Add and get super class.
     */
    @Test
    void addAndGetSuperClass() {
        ClassLoad.addSuperClass("com/example/Child", "com/example/Parent");
        String superClass = ClassLoad.getSuperClass("com/example/Child");
        assertEquals("com/example/Parent", superClass);
    }
}
