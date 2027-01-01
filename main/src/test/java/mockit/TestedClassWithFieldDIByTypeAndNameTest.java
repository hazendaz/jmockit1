/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class TestedClassWithFieldDIByTypeAndNameTest.
 */
@ExtendWith(JMockitExtension.class)
class TestedClassWithFieldDIByTypeAndNameTest {

    /**
     * The Class TestedClass.
     */
    static class TestedClass {

        /** The some value. */
        int someValue;

        /** The another value. */
        int anotherValue;

        /**
         * Instantiates a new tested class.
         */
        TestedClass() {
        }

        /**
         * Gets the some value base.
         *
         * @return the some value base
         */
        final int getSomeValue_base() {
            return someValue;
        }
    }

    /**
     * The Class TestedSubclass.
     */
    static class TestedSubclass extends TestedClass {

        /** The some value. */
        @SuppressWarnings({ "FieldNameHidesFieldInSuperclass", "HidingField" })
        int someValue;

        /** The yet another value. */
        int yetAnotherValue;

        /**
         * Instantiates a new tested subclass.
         */
        TestedSubclass() {
        }
    }

    /** The tested. */
    @Tested
    TestedSubclass tested;

    /**
     * Instantiates a new tested class with field di by type and name test.
     */
    TestedClassWithFieldDIByTypeAndNameTest() {
    }

    /**
     * Inject by field type and name with tested class having multiple fields of same type.
     *
     * @param anotherValue
     *            the another value
     */
    @Test
    void injectByFieldTypeAndNameWithTestedClassHavingMultipleFieldsOfSameType(@Injectable("12") int anotherValue) {
        assertEquals(0, tested.getSomeValue_base());
        assertEquals(0, tested.someValue);
        assertEquals(12, tested.anotherValue);
        assertEquals(0, tested.yetAnotherValue);
    }

    /**
     * Inject by field type and name with tested class having fields of same type but different names.
     *
     * @param val
     *            the val
     */
    @Test
    void injectByFieldTypeAndNameWithTestedClassHavingFieldsOfSameTypeButDifferentNames(@Injectable("45") int val) {
        assertEquals(0, tested.getSomeValue_base());
        assertEquals(0, tested.someValue);
        assertEquals(0, tested.anotherValue);
        assertEquals(0, tested.yetAnotherValue);
    }

    /**
     * Inject by field type and name into fields at different levels of class hierarchy.
     *
     * @param someValue
     *            the some value
     * @param yetAnotherValue
     *            the yet another value
     * @param unused
     *            the unused
     */
    @Test
    void injectByFieldTypeAndNameIntoFieldsAtDifferentLevelsOfClassHierarchy(@Injectable("1") int someValue,
            @Injectable("2") int yetAnotherValue, @Injectable("3") int unused) {
        assertEquals(0, tested.getSomeValue_base());
        assertEquals(1, tested.someValue);
        assertEquals(0, tested.anotherValue);
        assertEquals(2, tested.yetAnotherValue);
    }
}
