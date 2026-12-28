/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import org.junit.jupiter.api.Test;

/**
 * The Class MockCacheIdentityTest.
 */
final class MockCacheIdentityTest {
    /**
     * The Class First.
     *
     * @param <T>
     *            the t
     */
    static class First<T> {
        /**
         * Instantiates a new first.
         */
        First() {
        }

        /**
         * Value.
         *
         * @return the t
         */
        T value() {
            return null;
        }
    }

    /**
     * The Class Second.
     *
     * @param <T>
     *            the t
     */
    static class Second<T> {
        /**
         * Instantiates a new second.
         */
        Second() {
        }

        /**
         * Value.
         *
         * @return the t
         */
        T value() {
            return null;
        }
    }

    /**
     * The Class CollidingType.
     */
    private static final class CollidingType implements ParameterizedType {
        /** The raw. */
        private final Class<?> raw;

        /**
         * Instantiates a new colliding type.
         *
         * @param raw
         *            the raw
         */
        CollidingType(Class<?> raw) {
            this.raw = raw;
        }

        @Override
        public Type getRawType() {
            return raw;
        }

        @Override
        public Type getOwnerType() {
            return raw.getDeclaringClass();
        }

        @Override
        public Type[] getActualTypeArguments() {
            return new Type[] { String.class };
        }

        @Override
        public int hashCode() {
            return 42;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CollidingType && raw == ((CollidingType) other).raw;
        }
    }

    /**
     * Instantiates a new mock cache identity test.
     */
    MockCacheIdentityTest() {
    }

    /**
     * Equal hashes cannot select another types factory.
     */
    @Test
    void equalHashesCannotSelectAnotherTypesFactory() {
        InstanceFactory first = factoryFor(First.class);
        assertNotSame(first, factoryFor(Second.class));
        assertSame(first, factoryFor(First.class));
        TypeRedefinitions.clearMockCaches();
        assertNotSame(first, factoryFor(First.class));
    }

    /**
     * Factory for.
     *
     * @param type
     *            the type
     *
     * @return the instance factory
     */
    private static InstanceFactory factoryFor(Class<?> type) {
        MockedType metadata = new MockedType("value", new CollidingType(type));
        return new TypeRedefinition(metadata).redefineType();
    }
}
