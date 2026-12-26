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
 * The Class ClassWithFieldsTest.
 */
class ClassWithFieldsTest extends CoverageTest {
    /** The tested. */
    ClassWithFields tested;

    /**
     * Instantiates a new class with fields test.
     */
    ClassWithFieldsTest() {
    }

    /**
     * Set get static1.
     */
    @Test
    void setGetStatic1() {
        ClassWithFields.setStatic1(1);
        ClassWithFields.setStatic1(2);
        assert ClassWithFields.getStatic1() == 2;

        assertStaticFieldCovered("static1");
    }

    /**
     * Set static2.
     */
    @Test
    void setStatic2() {
        ClassWithFields.setStatic2("test");

        assertStaticFieldUncovered("static2");
    }

    /**
     * Set get set static3.
     */
    @Test
    void setGetSetStatic3() {
        ClassWithFields.setStatic3(1);
        assert ClassWithFields.getStatic3() == 1;
        ClassWithFields.setStatic3(2);

        assertStaticFieldUncovered("static3");
    }

    /**
     * Set get instance1.
     */
    @Test
    void setGetInstance1() {
        tested.setInstance1(true);
        assert tested.isInstance1();

        assertInstanceFieldCovered("instance1");
    }

    /**
     * Set instance2.
     */
    @Test
    void setInstance2() {
        tested.setInstance2(false);

        assertInstanceFieldUncovered("instance2", tested);
    }

    /**
     * Set get set instance3.
     */
    @Test
    void setGetSetInstance3() {
        tested.setInstance3(2.5);
        assert tested.getInstance3() >= 2.5;
        tested.setInstance3(-0.9);

        assertInstanceFieldUncovered("instance3", tested);
    }

    /**
     * Verify data coverage.
     */
    @AfterAll
    static void verifyDataCoverage() {
        verifyDataCoverage(6, 2, 33);
    }
}
