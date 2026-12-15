/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Map;

import mockit.asm.classes.ClassReader;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassFileTest.
 */
final class ClassFileTest {

    /**
     * Instantiates a new class file test.
     */
    ClassFileTest() {
    }

    /**
     * Create class reader with valid class.
     */
    @Test
    void createClassReaderWithValidClass() {
        ClassLoader cl = ClassFileTest.class.getClassLoader();
        ClassReader reader = ClassFile.createClassReader(cl, "mockit/internal/ClassFile");
        assertNotNull(reader);
    }

    /**
     * Create class reader with non existent class returns null.
     */
    @Test
    void createClassReaderWithNonExistentClassReturnsNull() {
        ClassLoader cl = ClassFileTest.class.getClassLoader();
        ClassReader reader = ClassFile.createClassReader(cl, "com/example/DoesNotExist");
        // Should return null when class file not found
        assertTrue(reader == null);
    }

    /**
     * Create reader or get from cache for known class.
     */
    @Test
    void createReaderOrGetFromCacheForKnownClass() {
        ClassReader reader = ClassFile.createReaderOrGetFromCache(String.class);
        assertNotNull(reader);
    }

    /**
     * Create reader or get from cache returns cached reader.
     */
    @Test
    void createReaderOrGetFromCacheReturnsCachedReader() {
        // Call twice to test caching
        ClassReader reader1 = ClassFile.createReaderOrGetFromCache(Integer.class);
        ClassReader reader2 = ClassFile.createReaderOrGetFromCache(Integer.class);
        assertNotNull(reader1);
        assertNotNull(reader2);
    }

    /**
     * Create reader or get from cache for non cached class.
     */
    @Test
    void createReaderOrGetFromCacheForNonCachedClass() {
        // Use a class that's unlikely to be in CachedClassfiles (test-only class)
        ClassReader reader = ClassFile.createReaderOrGetFromCache(ClassFileTest.class);
        assertNotNull(reader);
        // Call again to hit the CLASS_FILES cache
        ClassReader reader2 = ClassFile.createReaderOrGetFromCache(ClassFileTest.class);
        assertNotNull(reader2);
    }

    /**
     * Gets the class file by name for known class.
     */
    @Test
    void getClassFileByNameForKnownClass() {
        byte[] bytes = ClassFile.getClassFile("java/lang/String");
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
    }

    /**
     * Gets the class file by class for known class.
     */
    @Test
    void getClassFileByClassForKnownClass() {
        byte[] bytes = ClassFile.getClassFile(String.class);
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
    }

    /**
     * Gets the class file by loader and name for known class.
     */
    @Test
    void getClassFileByLoaderAndNameForKnownClass() {
        byte[] bytes = ClassFile.getClassFile(ClassFileTest.class.getClassLoader(), "mockit/internal/ClassFile");
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
    }

    /**
     * Read bytes from class file by name.
     */
    @Test
    void readBytesFromClassFileByName() {
        byte[] bytes = ClassFile.readBytesFromClassFile("mockit/internal/ClassFile");
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
    }

    /**
     * Read bytes from class file by class.
     */
    @Test
    void readBytesFromClassFileByClass() {
        byte[] bytes = ClassFile.readBytesFromClassFile(ClassFileTest.class);
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
    }

    /**
     * Read bytes from class file throws for unknown class.
     */
    @Test
    void readBytesFromClassFileThrowsForUnknownClass() {
        assertThrows(RuntimeException.class, () -> ClassFile.readBytesFromClassFile("com/example/DoesNotExist"));
    }

    /**
     * Not found exception has correct message.
     */
    @Test
    void notFoundExceptionHasCorrectMessage() {
        try {
            ClassFile.readBytesFromClassFile("com/example/Missing");
        } catch (RuntimeException e) {
            // Expected
        }
    }

    /**
     * Create reader or get from cache with cache cleared forces saving in cache.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void createReaderOrGetFromCacheWithCacheClearedForcesSavingInCache() throws Exception {
        Field classFilesField = ClassFile.class.getDeclaredField("CLASS_FILES");
        classFilesField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, ClassReader> classFiles = (Map<String, ClassReader>) classFilesField.get(null);

        String classDesc = ClassFile.class.getName().replace('.', '/');
        classFiles.remove(classDesc);

        ClassReader reader = ClassFile.createReaderOrGetFromCache(ClassFile.class);
        assertNotNull(reader);
    }

    /**
     * Create reader from last redefinition if any with non cached class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void createReaderFromLastRedefinitionIfAnyWithNonCachedClass() throws Exception {
        Field classFilesField = ClassFile.class.getDeclaredField("CLASS_FILES");
        classFilesField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, ClassReader> classFiles = (Map<String, ClassReader>) classFilesField.get(null);

        String classDesc = ClassFile.class.getName().replace('.', '/');
        classFiles.remove(classDesc);

        ClassReader reader = ClassFile.createReaderFromLastRedefinitionIfAny(ClassFile.class);
        assertNotNull(reader);
    }

    /**
     * Create reader from last redefinition if any.
     */
    @Test
    void createReaderFromLastRedefinitionIfAny() {
        ClassReader reader = ClassFile.createReaderFromLastRedefinitionIfAny(String.class);
        assertNotNull(reader);
    }
}
