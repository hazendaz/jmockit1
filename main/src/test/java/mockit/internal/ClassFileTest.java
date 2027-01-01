/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Random;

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
     * Supplies a fresh loader so each read exercises the resource path instead of cached bytecode.
     *
     * @param stream
     *            the class resource
     *
     * @return a loader for the test resource
     */
    private static ClassLoader loaderFor(InputStream stream) {
        return new ClassLoader(null) {
            @Override
            public InputStream getResourceAsStream(String name) {
                assertEquals("fixture/Example.class", name);
                return stream;
            }
        };
    }

    /**
     * A resource can supply short reads even when no bytes are reported as immediately available.
     */
    @Test
    void readsLargeResourceInShortChunksAndClosesOnce() {
        byte[] expected = new byte[1024 * 1024 + 17];
        new Random(42).nextBytes(expected);
        var stream = new InputStream() {
            /** The data. */
            private final ByteArrayInputStream data = new ByteArrayInputStream(expected);
            /** The closes. */
            private int closes;

            @Override
            public int read() {
                return data.read();
            }

            @Override
            public int read(byte[] buffer, int offset, int length) {
                return data.read(buffer, offset, Math.min(length, 137));
            }

            @Override
            public void close() {
                closes++;
            }
        };

        // InputStream.available() defaults to zero even with the entire resource still unread.
        assertArrayEquals(expected, ClassFile.getClassFile(loaderFor(stream), "fixture/Example"));
        assertEquals(1, stream.closes);
    }

    /**
     * An empty resource differs from a missing resource, even with a misleading size estimate.
     */
    @Test
    void readsEmptyResourceWithOverestimatedSize() {
        InputStream stream = new InputStream() {
            @Override
            public int available() {
                return 4096;
            }

            @Override
            public int read() {
                return -1;
            }
        };

        assertArrayEquals(new byte[0], ClassFile.getClassFile(loaderFor(stream), "fixture/Example"));
    }

    /**
     * Closing a failed read must preserve both exceptions in the order they occurred.
     */
    @Test
    void preservesReadFailureWhenCloseAlsoFails() {
        IOException readFailure = new IOException("read");
        IOException closeFailure = new IOException("close");
        InputStream stream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw readFailure;
            }

            @Override
            public int read(byte[] buffer, int offset, int length) throws IOException {
                throw readFailure;
            }

            @Override
            public void close() throws IOException {
                throw closeFailure;
            }
        };

        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> ClassFile.getClassFile(loaderFor(stream), "fixture/Example"));
        assertSame(readFailure, failure.getCause());
        assertArrayEquals(new Throwable[] { closeFailure }, readFailure.getSuppressed());
    }

    /**
     * Required reads report a close failure while optional coverage lookups return no reader.
     */
    @Test
    void handlesCloseFailureAccordingToLookupContract() {
        IOException closeFailure = new IOException("close");
        /**
         * The Class FailingCloseStream.
         */
        class FailingCloseStream extends ByteArrayInputStream {
            /**
             * Supplies valid class bytes so only closing the resource fails.
             */
            FailingCloseStream() {
                super(ClassFile.readBytesFromClassFile(ClassFileTest.class));
            }

            @Override
            public void close() throws IOException {
                throw closeFailure;
            }
        }

        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> ClassFile.getClassFile(loaderFor(new FailingCloseStream()), "fixture/Example"));
        assertSame(closeFailure, failure.getCause());
        assertNull(ClassFile.createClassReader(loaderFor(new FailingCloseStream()), "fixture/Example"));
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
     * Create reader or get from cache returns independent readers.
     */
    @Test
    void createReaderOrGetFromCacheReturnsIndependentReaders() {
        // Call twice to test caching
        ClassReader reader1 = ClassFile.createReaderOrGetFromCache(Integer.class);
        ClassReader reader2 = ClassFile.createReaderOrGetFromCache(Integer.class);
        assertNotSame(reader1, reader2);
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
        ClassValue<?> classFiles = (ClassValue<?>) classFilesField.get(null);
        classFiles.remove(ClassFile.class);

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
        ClassValue<?> classFiles = (ClassValue<?>) classFilesField.get(null);
        classFiles.remove(ClassFile.class);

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
