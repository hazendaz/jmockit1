/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

/** No JMockit references. Both engines must run this fixture outside the active test's session. */
public class PlainJUnitFixture {
    @org.junit.Test(timeout = 5000)
    public void vintage() {
    }

    @org.junit.jupiter.api.Test
    void jupiter() {
    }
}
