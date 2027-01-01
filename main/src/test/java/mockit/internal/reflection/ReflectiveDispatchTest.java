/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

/**
 * The Class ReflectiveDispatchTest.
 */
class ReflectiveDispatchTest {
    /**
     * The Class Parent.
     */
    static class Parent {
        /** The label. */
        @SuppressWarnings("UnusedVariable")
        private String label = "parent";

        /**
         * Instantiates a new parent.
         */
        Parent() {
        }

        /**
         * Select.
         *
         * @param value
         *            the value
         *
         * @return the string
         */
        String select(Integer value) {
            return "integer";
        }

        /**
         * Select.
         *
         * @param value
         *            the value
         *
         * @return the string
         */
        String select(Number value) {
            return "number";
        }
    }

    /**
     * The Class Child.
     */
    static class Child extends Parent {
        /**
         * Instantiates a new child.
         */
        Child() {
        }

        /**
         * Select.
         *
         * @param value
         *            the value
         *
         * @return the string
         */
        String select(Object value) {
            return "object";
        }

        /**
         * Describe.
         *
         * @param value
         *            the value
         *
         * @return the string
         */
        static String describe(int value) {
            return "value " + value;
        }
    }

    /**
     * Chooses most specific compatible inherited overload.
     */
    @Test
    void choosesMostSpecificCompatibleInheritedOverload() {
        Child target = new Child();
        assertEquals("integer", MethodReflection.invoke(Child.class, target, "select", 1));
        assertEquals("number", MethodReflection.invoke(Child.class, target, "select", 1.5));
        assertEquals("object", MethodReflection.invoke(Child.class, target, "select", "text"));
        assertEquals("number",
                MethodReflection.invoke(Child.class, target, "select", new Class<?>[] { Number.class }, 1));
        assertEquals("value 4", MethodReflection.invoke(Child.class, (Object) null, "describe", 4));
    }

    /**
     * Distinguishes missing and non static methods.
     */
    @Test
    void distinguishesMissingAndNonStaticMethods() {
        var missing = assertThrows(IllegalArgumentException.class,
                () -> MethodReflection.invoke(Child.class, (Object) null, "describe", "text"));
        assertTrue(missing.getMessage().contains("No compatible static method"));
        var instance = assertThrows(IllegalArgumentException.class,
                () -> MethodReflection.invoke(Child.class, (Object) null, "select", "text"));
        assertTrue(instance.getMessage().contains("non-static"));
        assertThrows(IllegalArgumentException.class,
                () -> MethodReflection.findCompatibleMethod(Runnable.class, "missing", new Class<?>[0]));
    }

    /** The token. */
    private final Object token = new Object();

    /**
     * Instantiates a new reflective dispatch test.
     */
    ReflectiveDispatchTest() {
    }

    /**
     * The Class Inner.
     */
    class Inner {
        /**
         * The Class Nested.
         */
        class Nested {
            /**
             * Instantiates a new nested.
             */
            Nested() {
            }

            /**
             * Read.
             *
             * @return the object
             */
            Object read() {
                return token;
            }
        }

        /**
         * Instantiates a new inner.
         */
        Inner() {
        }
    }

    /**
     * Resolves enclosing instances but rejects unrelated receivers.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void resolvesEnclosingInstancesButRejectsUnrelatedReceivers() throws Exception {
        Field field = ReflectiveDispatchTest.class.getDeclaredField("token");
        Inner.Nested target = new Inner().new Nested();
        assertSame(target.read(), FieldReflection.getFieldValue(field, target));
        assertThrows(IllegalArgumentException.class, () -> FieldReflection.getFieldValue(field, new Child()));
    }

    /**
     * Finds private inherited fields by name and type.
     */
    @Test
    void findsPrivateInheritedFieldsByNameAndType() {
        Child target = new Child();
        assertEquals("parent", FieldReflection.getField(Child.class, String.class, target));
        FieldReflection.setField(Child.class, target, null, "updated");
        assertEquals("updated", FieldReflection.getField(Child.class, "label", target));
        assertThrows(IllegalArgumentException.class,
                () -> FieldReflection.getField(Child.class, Integer.class, target));
    }
}
