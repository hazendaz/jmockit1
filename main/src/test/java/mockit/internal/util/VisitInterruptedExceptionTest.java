/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/**
 * The Class VisitInterruptedExceptionTest.
 */
final class VisitInterruptedExceptionTest {

    /**
     * Instantiates a new visit interrupted exception test.
     */
    VisitInterruptedExceptionTest() {
    }

    /**
     * Instance is not null.
     */
    @Test
    void instanceIsNotNull() {
        assertNotNull(VisitInterruptedException.INSTANCE);
    }

    /**
     * Instance is singleton.
     */
    @Test
    void instanceIsSingleton() {
        assertSame(VisitInterruptedException.INSTANCE, VisitInterruptedException.INSTANCE);
    }

    /**
     * Checks if is runtime exception.
     */
    @Test
    void isRuntimeException() {
        assertNotNull(VisitInterruptedException.INSTANCE);
        // Verify it's a RuntimeException
        RuntimeException instance = VisitInterruptedException.INSTANCE;
        assertNotNull(instance);
    }
}
