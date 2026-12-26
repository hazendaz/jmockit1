/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.data;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import integration.tests.CoverageTest;

/**
 * The Class ClassWithInstanceFieldsTest.
 */
class ClassWithInstanceFieldsTest extends CoverageTest {
    /** The tested. */
    ClassWithInstanceFields tested;

    /**
     * Instantiates a new class with instance fields test.
     */
    ClassWithInstanceFieldsTest() {
    }

    /**
     * Final field.
     */
    @Test
    void finalField() {
        assert tested.getFinalField() == 123;

        assertFieldIgnored("finalField");
    }

    /**
     * Covered boolean field on multiple instances.
     */
    @Test
    void coveredBooleanFieldOnMultipleInstances() {
        tested.setBooleanField(true);
        assert tested.isBooleanField();

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setBooleanField(false);
        assert !tested2.isBooleanField();

        assertInstanceFieldCovered("booleanField");
    }

    /**
     * Uncovered byte field on multiple instances.
     */
    @Test
    void uncoveredByteFieldOnMultipleInstances() {
        assert tested.getByteField() == 0;
        tested.setByteField((byte) 1);
        assert tested.getByteField() == 1;

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        assert tested2.getByteField() == 0;

        ClassWithInstanceFields tested3 = new ClassWithInstanceFields();
        tested3.setByteField((byte) 3);

        assertInstanceFieldUncovered("byteField", tested3);
    }

    /**
     * Covered char field.
     */
    @Test
    void coveredCharField() {
        tested.setCharField('c');
        assert tested.getCharField() == 'c';
        assert tested.getCharField() != 'd';

        assertInstanceFieldCovered("charField");
    }

    /**
     * Uncovered short field on multiple instances.
     */
    @Test
    void uncoveredShortFieldOnMultipleInstances() {
        tested.setShortField((short) 1);

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setShortField((short) 2);

        assertInstanceFieldUncovered("shortField", tested, tested2);
    }

    /**
     * Covered int field on multiple instances.
     */
    @Test
    void coveredIntFieldOnMultipleInstances() {
        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();

        tested.setIntField(1);
        tested2.setIntField(-1);

        assert tested2.getIntField() == -1;
        assert tested.getIntField() == 1;

        assertInstanceFieldCovered("intField");
    }

    /**
     * Covered long field on multiple instances.
     */
    @Test
    void coveredLongFieldOnMultipleInstances() {
        tested.setLongField(1);
        assert tested.getLongField() == 1;

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setLongField(2);
        assert tested2.getLongField() == 2;

        assertInstanceFieldCovered("longField");
    }

    /**
     * Uncovered float field on multiple instances.
     */
    @Test
    void uncoveredFloatFieldOnMultipleInstances() {
        tested.setFloatField(1);

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setFloatField(2.0F);
        assert tested2.getFloatField() >= 2.0F;

        assertInstanceFieldUncovered("floatField", tested);
    }

    /**
     * Covered double field on multiple instances.
     */
    @Test
    void coveredDoubleFieldOnMultipleInstances() {
        tested.setDoubleField(1);
        assert tested.getDoubleField() >= 1;

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setDoubleField(2);
        assert tested2.getDoubleField() <= 2;

        assertInstanceFieldCovered("doubleField");
    }

    /**
     * Covered array field on multiple instances.
     */
    @Test
    void coveredArrayFieldOnMultipleInstances() {
        tested.setArrayField(null);
        assert tested.getArrayField() == null;

        ClassWithInstanceFields tested2 = new ClassWithInstanceFields();
        tested2.setArrayField(new int[0]);
        assert tested2.getArrayField().length == 0;

        assertInstanceFieldCovered("arrayField");
    }

    /**
     * Verify data coverage.
     */
    @AfterAll
    static void verifyDataCoverage() {
        verifyDataCoverage(9, 6, 67);
    }
}
