/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

/**
 * The Class CachedClassfilesTest.
 */
final class CachedClassfilesTest {
    /**
     * The Class OuterTarget.
     */
    static final class OuterTarget {

        /**
         * Instantiates a new outer target.
         */
        OuterTarget() {
        }
    }

    /**
     * The Class NestedTarget.
     */
    static final class NestedTarget {

        /**
         * Instantiates a new nested target.
         */
        NestedTarget() {
        }
    }

    /**
     * Instantiates a new cached classfiles test.
     */
    CachedClassfilesTest() {
    }

    /**
     * Nested lookup preserves pending retransformation.
     *
     * @throws ReflectiveOperationException
     *             the reflective operation exception
     */
    @Test
    void nestedLookupPreservesPendingRetransformation() throws ReflectiveOperationException {
        CachedClassfiles cache = CachedClassfiles.INSTANCE;
        Field pending = CachedClassfiles.class.getDeclaredField("classBeingCached");
        pending.setAccessible(true);
        @SuppressWarnings("unchecked")
        ThreadLocal<Class<?>> request = (ThreadLocal<Class<?>>) pending.get(cache);

        try {
            // Simulate verification loading another class before the JVM calls the outer transformer.
            request.set(OuterTarget.class);
            String nested = NestedTarget.class.getName().replace('.', '/');
            assertNotNull(CachedClassfiles.getClassfile(nested));
            assertSame(OuterTarget.class, request.get());
        } finally {
            request.remove();
        }
    }
}
