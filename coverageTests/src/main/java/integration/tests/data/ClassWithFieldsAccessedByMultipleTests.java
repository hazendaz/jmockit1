/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.data;

/**
 * The Class ClassWithFieldsAccessedByMultipleTests.
 */
public class ClassWithFieldsAccessedByMultipleTests {
    /** The static field1. */
    private static boolean staticField1;
    /** The static field2. */
    private static boolean staticField2;

    /** The instance field1. */
    private long instanceField1;
    /** The instance field2. */
    private long instanceField2;

    /**
     * Instantiates a new class with fields accessed by multiple tests.
     */
    public ClassWithFieldsAccessedByMultipleTests() {
    }

    /**
     * Checks if is static field1.
     *
     * @return true, if successful
     */
    public static boolean isStaticField1() {
        return staticField1;
    }

    /**
     * Sets the static field1.
     *
     * @param staticField
     *            the static field
     */
    public static void setStaticField1(boolean staticField) {
        staticField1 = staticField;
    }

    /**
     * Checks if is static field2.
     *
     * @return true, if successful
     */
    public static boolean isStaticField2() {
        return staticField2;
    }

    /**
     * Sets the static field2.
     *
     * @param staticField
     *            the static field
     */
    public static void setStaticField2(boolean staticField) {
        staticField2 = staticField;
    }

    /**
     * Gets the instance field1.
     *
     * @return the instance field1
     */
    public long getInstanceField1() {
        return instanceField1;
    }

    /**
     * Sets the instance field1.
     *
     * @param instanceField
     *            the instance field
     */
    public void setInstanceField1(long instanceField) {
        instanceField1 = instanceField;
    }

    /**
     * Gets the instance field2.
     *
     * @return the instance field2
     */
    public long getInstanceField2() {
        return instanceField2;
    }

    /**
     * Sets the instance field2.
     *
     * @param instanceField
     *            the instance field
     */
    public void setInstanceField2(long instanceField) {
        instanceField2 = instanceField;
    }
}
