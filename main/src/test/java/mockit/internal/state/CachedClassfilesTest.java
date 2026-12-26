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

final class CachedClassfilesTest {
    static final class OuterTarget {
    }

    static final class NestedTarget {
    }

    @Test
    void nestedLookupPreservesPendingRetransformation() throws ReflectiveOperationException {
        CachedClassfiles cache = CachedClassfiles.INSTANCE;
        Field pending = CachedClassfiles.class.getDeclaredField("classBeingCached");
        pending.setAccessible(true);
        Object previous = pending.get(cache);

        try {
            // Simulate verification loading another class before the JVM calls the outer transformer.
            pending.set(cache, OuterTarget.class);
            String nested = NestedTarget.class.getName().replace('.', '/');
            assertNotNull(CachedClassfiles.getClassfile(nested));
            assertSame(OuterTarget.class, pending.get(cache));
        } finally {
            pending.set(cache, previous);
        }
    }
}
