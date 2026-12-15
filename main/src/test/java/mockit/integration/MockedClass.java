/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration;

/**
 * The Class MockedClass.
 */
public final class MockedClass {
    /**
     * Instantiates a new mocked class.
     */
    public MockedClass() {
    }

    /**
     * Gets the value.
     *
     * @return the value
     */
    public String getValue() {
        return "REAL";
    }

    /**
     * Do something.
     *
     * @param i
     *            the i
     *
     * @return true, if successful
     */
    public boolean doSomething(int i) {
        return i > 0;
    }

    /**
     * Do something else.
     *
     * @param i
     *            the i
     *
     * @return true, if successful
     */
    public boolean doSomethingElse(int i) {
        return i < 0;
    }
}
