/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.data;

/**
 * The Class ClassWithFields.
 */
public class ClassWithFields {
    /** The static1. */
    private static int static1;
    /** The static2. */
    private static String static2 = "B2";
    /** The static3. */
    private static long static3;

    // Instance fields:
    // (coverage accounts for each owner instance)
    /** The instance1. */
    private boolean instance1 = true;
    /** The instance2. */
    private Boolean instance2;
    /** The instance3. */
    private double instance3;

    /**
     * Instantiates a new class with fields.
     */
    public ClassWithFields() {
    }

    /**
     * Gets the static1.
     *
     * @return the static1
     */
    public static int getStatic1() {
        return static1;
    }

    /**
     * Sets the static1.
     *
     * @param static1
     *            the static1
     */
    public static void setStatic1(int static1) {
        ClassWithFields.static1 = static1;
    }

    /**
     * Gets the static2.
     *
     * @return the static2
     */
    public static String getStatic2() {
        return static2;
    }

    /**
     * Sets the static2.
     *
     * @param static2
     *            the static2
     */
    public static void setStatic2(String static2) {
        ClassWithFields.static2 = static2;
    }

    /**
     * Gets the static3.
     *
     * @return the static3
     */
    public static long getStatic3() {
        return static3;
    }

    /**
     * Sets the static3.
     *
     * @param static3
     *            the static3
     */
    public static void setStatic3(long static3) {
        ClassWithFields.static3 = static3;
    }

    /**
     * Indicates whether {@link #instance1} is <code>true</code> or <code>false</code>.
     *
     * @return true, if is instance 1
     */
    public boolean isInstance1() {
        return instance1;
    }

    /**
     * Sets the instance1.
     *
     * @param instance1
     *            the instance1
     */
    public void setInstance1(boolean instance1) {
        this.instance1 = instance1;
    }

    /**
     * Gets the instance2.
     *
     * @return true, if successful
     */
    public Boolean getInstance2() {
        return instance2;
    }

    /**
     * Sets the instance2.
     *
     * @param instance2
     *            the instance2
     */
    public void setInstance2(Boolean instance2) {
        this.instance2 = instance2;
    }

    /**
     * Gets the instance3.
     *
     * @return the instance3
     */
    public double getInstance3() {
        return instance3;
    }

    /**
     * Sets the instance3.
     *
     * @param instance3
     *            the instance3
     */
    public void setInstance3(double instance3) {
        this.instance3 = instance3;
    }
}
