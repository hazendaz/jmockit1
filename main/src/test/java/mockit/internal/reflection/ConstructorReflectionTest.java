/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class ConstructorReflectionTest.
 */
final class ConstructorReflectionTest {

    /**
     * The Class SimpleClass.
     */
    static class SimpleClass {
        /** The value. */
        final int value;

        /**
         * Instantiates a new simple class.
         */
        public SimpleClass() {
            value = 0;
        }

        /**
         * Instantiates a new simple class.
         *
         * @param value
         *            the value
         */
        public SimpleClass(int value) {
            this.value = value;
        }

        /**
         * Instantiates a new simple class.
         *
         * @param str
         *            the str
         */
        public SimpleClass(String str) {
            int parsedValue;
            try {
                parsedValue = Integer.parseInt(str);
            } catch (NumberFormatException e) {
                parsedValue = 0;
            }
            this.value = parsedValue;
        }
    }

    /**
     * The Class NoDefaultConstructor.
     */
    static class NoDefaultConstructor {
        /** The value. */
        final int value;

        /**
         * Instantiates a new no default constructor.
         *
         * @param value
         *            the value
         */
        NoDefaultConstructor(int value) {
            this.value = value;
        }
    }

    /**
     * The Class ThrowingConstructor.
     */
    static class ThrowingConstructor {
        /**
         * Instantiates a new throwing constructor.
         */
        ThrowingConstructor() {
            throw new RuntimeException("constructor failed");
        }
    }

    /**
     * The Class ThrowingCheckedConstructor.
     */
    static class ThrowingCheckedConstructor {
        /**
         * Instantiates a new throwing checked constructor.
         *
         * @param s
         *            the s
         *
         * @throws Exception
         *             the exception
         */
        ThrowingCheckedConstructor(String s) throws Exception {
            throw new Exception("checked: " + s);
        }
    }

    /**
     * Instantiates a new constructor reflection test.
     */
    ConstructorReflectionTest() {
    }

    /**
     * Find specified constructor with matching types.
     */
    @Test
    void findSpecifiedConstructorWithMatchingTypes() {
        var ctor = ConstructorReflection.findSpecifiedConstructor(SimpleClass.class, new Class<?>[] { int.class });
        assertNotNull(ctor);
    }

    /**
     * Find specified constructor with string type.
     */
    @Test
    void findSpecifiedConstructorWithStringType() {
        var ctor = ConstructorReflection.findSpecifiedConstructor(SimpleClass.class, new Class<?>[] { String.class });
        assertNotNull(ctor);
    }

    /**
     * Find specified constructor with checked exception.
     */
    @Test
    void findSpecifiedConstructorWithCheckedException() {
        var ctor = ConstructorReflection.findSpecifiedConstructor(ThrowingCheckedConstructor.class,
                new Class<?>[] { String.class });
        assertNotNull(ctor);
    }

    /**
     * Find specified constructor not found.
     */
    @Test
    void findSpecifiedConstructorNotFound() {
        assertThrows(IllegalArgumentException.class, () -> ConstructorReflection
                .findSpecifiedConstructor(SimpleClass.class, new Class<?>[] { double.class }));
    }

    /**
     * New instance using default constructor creates instance.
     */
    @Test
    void newInstanceUsingDefaultConstructorCreatesInstance() {
        SimpleClass instance = ConstructorReflection.newInstanceUsingDefaultConstructor(SimpleClass.class);
        assertNotNull(instance);
    }

    /**
     * New instance using default constructor throws for missing constructor.
     */
    @Test
    void newInstanceUsingDefaultConstructorThrowsForMissingConstructor() {
        assertThrows(RuntimeException.class,
                () -> ConstructorReflection.newInstanceUsingDefaultConstructor(NoDefaultConstructor.class));
    }

    /**
     * New instance using default constructor throws for throwing constructor.
     */
    @Test
    void newInstanceUsingDefaultConstructorThrowsForThrowingConstructor() {
        assertThrows(RuntimeException.class,
                () -> ConstructorReflection.newInstanceUsingDefaultConstructor(ThrowingConstructor.class));
    }

    /**
     * New instance using default constructor if available returns instance when exists.
     */
    @Test
    void newInstanceUsingDefaultConstructorIfAvailableReturnsInstanceWhenExists() {
        SimpleClass instance = ConstructorReflection.newInstanceUsingDefaultConstructorIfAvailable(SimpleClass.class);
        assertNotNull(instance);
    }

    /**
     * New instance using default constructor if available returns null when no default.
     */
    @Test
    void newInstanceUsingDefaultConstructorIfAvailableReturnsNullWhenNoDefault() {
        NoDefaultConstructor instance = ConstructorReflection
                .newInstanceUsingDefaultConstructorIfAvailable(NoDefaultConstructor.class);
        assertNull(instance);
    }

    /**
     * New instance using public constructor if available returns instance when exists.
     */
    @Test
    void newInstanceUsingPublicConstructorIfAvailableReturnsInstanceWhenExists() {
        SimpleClass instance = ConstructorReflection.newInstanceUsingPublicConstructorIfAvailable(SimpleClass.class,
                new Class<?>[] { int.class }, 42);
        assertNotNull(instance);
    }

    /**
     * New instance using public constructor if available returns null when not found.
     */
    @Test
    void newInstanceUsingPublicConstructorIfAvailableReturnsNullWhenNotFound() {
        SimpleClass instance = ConstructorReflection.newInstanceUsingPublicConstructorIfAvailable(SimpleClass.class,
                new Class<?>[] { double.class }, 3.14);
        assertNull(instance);
    }

    /**
     * New instance using public default constructor creates instance.
     */
    @Test
    void newInstanceUsingPublicDefaultConstructorCreatesInstance() {
        SimpleClass instance = ConstructorReflection.newInstanceUsingPublicDefaultConstructor(SimpleClass.class);
        assertNotNull(instance);
    }

    /**
     * New instance using public default constructor throws when no default.
     */
    @Test
    void newInstanceUsingPublicDefaultConstructorThrowsWhenNoDefault() {
        assertThrows(RuntimeException.class,
                () -> ConstructorReflection.newInstanceUsingPublicDefaultConstructor(NoDefaultConstructor.class));
    }

    /**
     * New uninitialized instance creates instance.
     */
    @Test
    void newUninitializedInstanceCreatesInstance() {
        NoDefaultConstructor instance = ConstructorReflection.newUninitializedInstance(NoDefaultConstructor.class);
        assertNotNull(instance);
    }

    /**
     * New instance using compatible constructor creates instance.
     *
     * @throws ReflectiveOperationException
     *             the reflective operation exception
     */
    @Test
    void newInstanceUsingCompatibleConstructorCreatesInstance() throws ReflectiveOperationException {
        ConstructorReflection.newInstanceUsingCompatibleConstructor(SimpleClass.class, "42");
        // No exception means success
        assertTrue(true);
    }

    /**
     * New instance using compatible constructor throws for missing string ctor.
     */
    @Test
    void newInstanceUsingCompatibleConstructorThrowsForMissingStringCtor() {
        assertThrows(ReflectiveOperationException.class,
                () -> ConstructorReflection.newInstanceUsingCompatibleConstructor(NoDefaultConstructor.class, "x"));
    }
}
