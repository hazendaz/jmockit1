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
 * The Class ClassWithFieldsAccessedByMultipleTestsTest.
 */
class ClassWithFieldsAccessedByMultipleTestsTest extends CoverageTest {
    /** The tested. */
    ClassWithFieldsAccessedByMultipleTests tested;

    /**
     * Instantiates a new class with fields accessed by multiple tests test.
     */
    ClassWithFieldsAccessedByMultipleTestsTest() {
    }

    /**
     * Only assign static field1.
     */
    @Test
    void onlyAssignStaticField1() {
        ClassWithFieldsAccessedByMultipleTests.setStaticField1(false);
    }

    /**
     * Read and assign static field1.
     */
    @Test
    void readAndAssignStaticField1() {
        ClassWithFieldsAccessedByMultipleTests.isStaticField1();
        ClassWithFieldsAccessedByMultipleTests.setStaticField1(true);
    }

    /**
     * Static field1 should be uncovered.
     */
    @AfterAll
    static void staticField1ShouldBeUncovered() {
        assertStaticFieldUncovered("staticField1");
    }

    /**
     * Assign and read static field2.
     */
    @Test
    void assignAndReadStaticField2() {
        ClassWithFieldsAccessedByMultipleTests.setStaticField2(true);
        ClassWithFieldsAccessedByMultipleTests.isStaticField2();
    }

    /**
     * Assign static field2.
     */
    @Test
    void assignStaticField2() {
        ClassWithFieldsAccessedByMultipleTests.setStaticField2(false);
    }

    /**
     * Static field2 should be covered.
     */
    @AfterAll
    static void staticField2ShouldBeCovered() {
        assertStaticFieldCovered("staticField2");
    }

    /**
     * Only assign instance field1.
     */
    @Test
    void onlyAssignInstanceField1() {
        tested.setInstanceField1(1);
    }

    /**
     * Read and assign instance field1.
     */
    @Test
    void readAndAssignInstanceField1() {
        tested.getInstanceField1();
        tested.setInstanceField1(2);
    }

    /**
     * Instance field1 should be uncovered.
     */
    @AfterAll
    static void instanceField1ShouldBeUncovered() {
        assertInstanceFieldUncovered("instanceField1");
    }

    /**
     * Assign and read instance field2.
     */
    @Test
    void assignAndReadInstanceField2() {
        tested.setInstanceField2(3);
        tested.getInstanceField2();
    }

    /**
     * Assign instance field2.
     */
    @Test
    void assignInstanceField2() {
        tested.setInstanceField2(4);
    }

    /**
     * Instance field2 should be covered.
     */
    @AfterAll
    static void instanceField2ShouldBeCovered() {
        assertInstanceFieldCovered("instanceField2");
    }

    /**
     * Verify data coverage.
     */
    @AfterAll
    static void verifyDataCoverage() {
        verifyDataCoverage(4, 2, 50);
    }
}
