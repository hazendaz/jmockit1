/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertSame;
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
        IOException failure = new IOException("test checked exception");
        assertSame(failure, assertThrows(IOException.class, () -> ThrowOfCheckedException.doThrow(failure)));
    }

    /**
     * Do throw with runtime exception subclass.
     */
    @Test
    void doThrowWithRuntimeExceptionSubclass() {
        IllegalStateException failure = new IllegalStateException("runtime");
        assertSame(failure, assertThrows(IllegalStateException.class, () -> ThrowOfCheckedException.doThrow(failure)));
    }
}
