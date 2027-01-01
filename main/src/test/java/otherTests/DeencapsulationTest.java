/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import mockit.Deencapsulation;

import org.junit.jupiter.api.Test;

/**
 * The Class DeencapsulationTest.
 */
final class DeencapsulationTest {

    /**
     * The Class Subclass.
     */
    static final class Subclass extends BaseClass {
        /** The secure random. */
        private static final SecureRandom SECURE_RANDOM = new SecureRandom();
        /** The initial value. */
        final int INITIAL_VALUE = SECURE_RANDOM.nextInt();
        /** The initial value. */
        final int initialValue = -1;

        /** The constant field. */
        @SuppressWarnings("unused")
        private static final Integer constantField = 123;

        /** The buffer. */
        private static StringBuilder buffer;
        /** The static1. */
        @SuppressWarnings("unused")
        private static char static1;
        /** The static2. */
        @SuppressWarnings("unused")
        private static char static2;

        /**
         * Gets the buffer.
         *
         * @return the buffer
         */
        static StringBuilder getBuffer() {
            return buffer;
        }

        /**
         * Sets the buffer.
         *
         * @param buffer
         *            the buffer
         */
        static void setBuffer(StringBuilder buffer) {
            Subclass.buffer = buffer;
        }

        /** The string field. */
        private String stringField;
        /** The int field. */
        private int intField;
        /** The int field2. */
        private int intField2;
        /** The list field. */
        private List<String> listField;

        /**
         * Instantiates a new subclass.
         */
        Subclass() {
        }

        /**
         * Private method.
         *
         * @param value
         *            the value
         *
         * @return the string
         */
        @SuppressWarnings("unused")
        private String privateMethod(int value) {
            return "result-" + value;
        }

        /**
         * Private static method.
         *
         * @param arg
         *            the arg
         *
         * @return the string
         */
        @SuppressWarnings("unused")
        private static String privateStaticMethod(String arg) {
            return "static-" + arg;
        }

        /**
         * Gets the int field.
         *
         * @return the int field
         */
        int getIntField() {
            return intField;
        }

        /**
         * Sets the int field.
         *
         * @param intField
         *            the int field
         */
        void setIntField(int intField) {
            this.intField = intField;
        }

        /**
         * Gets the int field2.
         *
         * @return the int field2
         */
        int getIntField2() {
            return intField2;
        }

        /**
         * Sets the int field2.
         *
         * @param intField2
         *            the int field2
         */
        void setIntField2(int intField2) {
            this.intField2 = intField2;
        }

        /**
         * Gets the string field.
         *
         * @return the string field
         */
        String getStringField() {
            return stringField;
        }

        /**
         * Sets the string field.
         *
         * @param stringField
         *            the string field
         */
        void setStringField(String stringField) {
            this.stringField = stringField;
        }

        /**
         * Gets the list field.
         *
         * @return the list field
         */
        List<String> getListField() {
            return listField;
        }

        /**
         * Sets the list field.
         *
         * @param listField
         *            the list field
         */
        void setListField(List<String> listField) {
            this.listField = listField;
        }
    }

    /** The an instance. */
    final Subclass anInstance = new Subclass();

    /**
     * Instantiates a new deencapsulation test.
     */
    DeencapsulationTest() {
    }

    /**
     * Gets the instance field by name.
     */
    @Test
    void getInstanceFieldByName() {
        anInstance.setIntField(3);
        anInstance.setStringField("test");
        anInstance.setListField(List.of());

        Integer intValue = Deencapsulation.getField(anInstance, "intField");
        String stringValue = Deencapsulation.getField(anInstance, "stringField");
        List<String> listValue = Deencapsulation.getField(anInstance, "listField");

        assertEquals(anInstance.getIntField(), intValue.intValue());
        assertEquals(anInstance.getStringField(), stringValue);
        assertSame(anInstance.getListField(), listValue);
    }

    /**
     * Attempt to get instance field by name with wrong name.
     */
    @Test
    public void attemptToGetInstanceFieldByNameWithWrongName() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.getField(anInstance, "noField");
        });
        assertEquals("No instance field of name \"noField\" found in class otherTests.BaseClass",
                throwable.getMessage());
    }

    /**
     * Gets the inherited instance field by name.
     */
    @Test
    void getInheritedInstanceFieldByName() {
        anInstance.baseInt = 3;
        anInstance.baseString = "test";
        anInstance.baseSet = Set.of();

        Integer intValue = Deencapsulation.getField(anInstance, "baseInt");
        String stringValue = Deencapsulation.getField(anInstance, "baseString");
        Set<Boolean> listValue = Deencapsulation.getField(anInstance, "baseSet");

        assertEquals(anInstance.baseInt, intValue.intValue());
        assertEquals(anInstance.baseString, stringValue);
        assertSame(anInstance.baseSet, listValue);
    }

    /**
     * Gets the instance field by type.
     */
    @Test
    @SuppressWarnings("unchecked")
    void getInstanceFieldByType() {
        anInstance.setStringField("by type");
        anInstance.setListField(new ArrayList<String>());

        String stringValue = Deencapsulation.getField(anInstance, String.class);
        List<String> listValue = Deencapsulation.getField(anInstance, List.class);
        List<String> listValue2 = Deencapsulation.getField(anInstance, ArrayList.class);

        assertEquals(anInstance.getStringField(), stringValue);
        assertSame(anInstance.getListField(), listValue);
        assertSame(listValue, listValue2);
    }

    /**
     * Attempt to get instance field by type with wrong type.
     */
    @Test
    public void attemptToGetInstanceFieldByTypeWithWrongType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.getField(anInstance, Byte.class);
        });
        assertEquals("Instance field of type byte or Byte not found in class otherTests.BaseClass",
                throwable.getMessage());
    }

    /**
     * Attempt to get instance field by type for class with multiple fields of that type.
     */
    @Test
    public void attemptToGetInstanceFieldByTypeForClassWithMultipleFieldsOfThatType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.getField(anInstance, int.class);
        });
        assertEquals("More than one instance field from which a value of type int "
                + "can be read exists in class otherTests.DeencapsulationTest$Subclass: "
                + "INITIAL_VALUE, initialValue", throwable.getMessage());
    }

    /**
     * Gets the inherited instance field by type.
     */
    @Test
    @SuppressWarnings("unchecked")
    void getInheritedInstanceFieldByType() {
        Set<Boolean> fieldValueOnInstance = new HashSet<>();
        anInstance.baseSet = fieldValueOnInstance;

        Set<Boolean> setValue = Deencapsulation.getField(anInstance, fieldValueOnInstance.getClass());
        Set<Boolean> setValue2 = Deencapsulation.getField(anInstance, HashSet.class);

        assertSame(fieldValueOnInstance, setValue);
        assertSame(setValue, setValue2);
    }

    /**
     * Gets the instance field on base class by type.
     */
    @Test
    void getInstanceFieldOnBaseClassByType() {
        anInstance.setLongField(15);

        long longValue = Deencapsulation.getField(anInstance, long.class);

        assertEquals(15, longValue);
    }

    /**
     * Gets the static field by name.
     */
    @Test
    void getStaticFieldByName() {
        Subclass.setBuffer(new StringBuilder());

        StringBuilder b = Deencapsulation.getField(Subclass.class, "buffer");

        assertSame(Subclass.getBuffer(), b);
    }

    /**
     * Attempt to get static field by name from wrong class.
     */
    @Test
    public void attemptToGetStaticFieldByNameFromWrongClass() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.getField(BaseClass.class, "buffer");
        });
        assertEquals("No static field of name \"buffer\" found in class otherTests.BaseClass", throwable.getMessage());
    }

    /**
     * Gets the static field by type.
     */
    @Test
    void getStaticFieldByType() {
        Subclass.setBuffer(new StringBuilder());

        StringBuilder b = Deencapsulation.getField(Subclass.class, StringBuilder.class);

        assertSame(Subclass.getBuffer(), b);
    }

    /**
     * Set instance field by name.
     */
    @Test
    void setInstanceFieldByName() {
        anInstance.setIntField2(1);

        Deencapsulation.setField(anInstance, "intField2", 901);

        assertEquals(901, anInstance.getIntField2());
    }

    /**
     * Attempt to set instance field by name with wrong name.
     */
    @Test
    public void attemptToSetInstanceFieldByNameWithWrongName() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(anInstance, "noField", 901);
        });
        assertEquals("No instance field of name \"noField\" found in class otherTests.BaseClass",
                throwable.getMessage());
    }

    /**
     * Set instance field by type.
     */
    @Test
    void setInstanceFieldByType() {
        anInstance.setStringField("");

        Deencapsulation.setField(anInstance, "Test");

        assertEquals("Test", anInstance.getStringField());
    }

    /**
     * Attempt to set instance field by type with wrong type.
     */
    @Test
    public void attemptToSetInstanceFieldByTypeWithWrongType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(anInstance, (byte) 123);
        });
        assertEquals("Instance field of type byte or Byte not found in class otherTests.BaseClass",
                throwable.getMessage());
    }

    /**
     * Attempt to set instance field by type for class with multiple fields of that type.
     */
    @Test
    public void attemptToSetInstanceFieldByTypeForClassWithMultipleFieldsOfThatType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(anInstance, 901);
        });
        assertEquals(
                "More than one instance field to which a value of type int "
                        + "or Integer can be assigned exists in class "
                        + "otherTests.DeencapsulationTest$Subclass: INITIAL_VALUE, initialValue",
                throwable.getMessage());
    }

    /**
     * Set static field by name.
     */
    @SuppressWarnings("UnnecessaryStringBuilder")
    @Test
    void setStaticFieldByName() {
        Subclass.setBuffer(null);

        Deencapsulation.setField(Subclass.class, "buffer", new StringBuilder());

        assertNotNull(Subclass.getBuffer());
    }

    /**
     * Attempt to set static field by name with wrong name.
     */
    @Test
    public void attemptToSetStaticFieldByNameWithWrongName() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(Subclass.class, "noField", null);
        });
        assertEquals("No static field of name \"noField\" found in class otherTests.BaseClass", throwable.getMessage());
    }

    /**
     * Set static field by type.
     */
    @SuppressWarnings("UnnecessaryStringBuilder")
    @Test
    void setStaticFieldByType() {
        Subclass.setBuffer(null);

        Deencapsulation.setField(Subclass.class, new StringBuilder());

        assertNotNull(Subclass.getBuffer());
    }

    /**
     * Attempt to set field by type without a value.
     */
    @Test
    public void attemptToSetFieldByTypeWithoutAValue() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(Subclass.class, null);
        });
        assertEquals("Missing field value when setting field by type", throwable.getMessage());
    }

    /**
     * Attempt to set static field by type with wrong type.
     */
    @Test
    public void attemptToSetStaticFieldByTypeWithWrongType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(Subclass.class, new String());
        });
        assertEquals("Static field of type String not found in class otherTests.BaseClass", throwable.getMessage());
    }

    /**
     * Attempt to set static field by type for class with multiple fields of that type.
     */
    @Test
    public void attemptToSetStaticFieldByTypeForClassWithMultipleFieldsOfThatType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            Deencapsulation.setField(Subclass.class, 'A');
        });
        assertEquals("More than one static field to which a value of type char or "
                + "Character can be assigned exists in class "
                + "otherTests.DeencapsulationTest$Subclass: static1, static2", throwable.getMessage());
    }

    /**
     * Set final instance fields.
     *
     * @throws NoSuchFieldException
     *             the no such field exception
     */
    @Test
    void setFinalInstanceFields() throws NoSuchFieldException {
        Subclass obj = new Subclass();

        // Determine the VM's policy independently of JMockit, including strict final-field mutation mode.
        var field = Subclass.class.getDeclaredField("INITIAL_VALUE");
        assertTrue(field.trySetAccessible());
        try {
            field.setInt(new Subclass(), 123);
        } catch (IllegalAccessException denied) {
            int original = obj.INITIAL_VALUE;
            var failure = assertThrows(IllegalStateException.class,
                    () -> Deencapsulation.setField(obj, "INITIAL_VALUE", 123));
            assertTrue(failure.getCause() instanceof IllegalAccessException);
            assertTrue(failure.getMessage().contains("INITIAL_VALUE"));
            assertEquals(original, obj.INITIAL_VALUE);
            return;
        }

        Deencapsulation.setField(obj, "INITIAL_VALUE", 123);
        Deencapsulation.setField(obj, "initialValue", 123);

        assertEquals(123, obj.INITIAL_VALUE);
        assertEquals(123, (int) Deencapsulation.getField(obj, "initialValue"));
        assertEquals(-1, obj.initialValue); // in this case, the compile-time constant gets embedded in client code
    }

    /**
     * Attempt to set a static final field.
     */
    @Test
    public void attemptToSetAStaticFinalField() {
        Throwable throwable = assertThrows(RuntimeException.class, () -> {
            Deencapsulation.setField(Subclass.class, "constantField", 54);
        });
        assertEquals(
                "java.lang.IllegalAccessException: Can not set static final java.lang.Integer "
                        + "field otherTests.DeencapsulationTest$Subclass.constantField to java.lang.Integer",
                throwable.getMessage());
    }

    /**
     * Invoke instance method with explicit parameter types.
     */
    @Test
    void invokeInstanceMethodWithExplicitParameterTypes() {
        String result = Deencapsulation.invoke(anInstance, "privateMethod", new Class<?>[] { int.class }, 42);

        assertEquals("result-42", result);
    }

    /**
     * Invoke instance method with non null args.
     */
    @Test
    void invokeInstanceMethodWithNonNullArgs() {
        String result = Deencapsulation.invoke(anInstance, "privateMethod", 7);

        assertEquals("result-7", result);
    }

    /**
     * Invoke static method with explicit parameter types.
     */
    @Test
    void invokeStaticMethodWithExplicitParameterTypes() {
        String result = Deencapsulation.invoke(Subclass.class, "privateStaticMethod", new Class<?>[] { String.class },
                "hello");

        assertEquals("static-hello", result);
    }

    /**
     * Invoke static method with non null args.
     */
    @Test
    void invokeStaticMethodWithNonNullArgs() {
        String result = Deencapsulation.invoke(Subclass.class, "privateStaticMethod", "world");

        assertEquals("static-world", result);
    }

    /**
     * Invoke static method by class name.
     */
    @Test
    void invokeStaticMethodByClassName() {
        String result = Deencapsulation.invoke("otherTests.DeencapsulationTest$Subclass", "privateStaticMethod",
                "byName");

        assertEquals("static-byName", result);
    }
}
