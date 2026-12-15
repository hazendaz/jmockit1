/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;

import org.junit.jupiter.api.Test;

/**
 * The Class ThrowOfCheckedExceptionTest.
 */
final class ThrowOfCheckedExceptionTest {

    /**
     * Instantiates a new throw of checked exception test.
     */
    ThrowOfCheckedExceptionTest() {
    }

    /**
     * Do throw throws checked exception.
     */
    @Test
    void doThrowThrowsCheckedException() {
        // ThrowOfCheckedException.doThrow should throw the given checked exception
        assertThrows(IOException.class, () -> {
            try {
                ThrowOfCheckedException.doThrow(new IOException("test checked exception"));
            } catch (Exception e) {
                if (e instanceof IOException) {
                    throw (IOException) e;
                }
                throw e;
            }
        });
    }

    /**
     * Do throw with runtime exception subclass.
     */
    @Test
    void doThrowWithRuntimeExceptionSubclass() {
        // Test with a non-runtime checked exception
        assertThrows(Exception.class, () -> ThrowOfCheckedException.doThrow(new Exception("generic")));
    }
}
