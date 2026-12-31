/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

import otherTests.support.ServiceHelper;

/** Both runners must restore the service after the test returns. */
public class HelperOnlyFixture {
    /** Creates a fixture for either runner. */
    public HelperOnlyFixture() {
    }

    /** Installs the fake on the JUnit 4 timeout worker. */
    @org.junit.Test(timeout = 5000)
    public void vintage() {
        ServiceHelper.checkFake();
    }

    /** Exercises the same helper through the Jupiter extension. */
    @org.junit.jupiter.api.Test
    void jupiter() {
        ServiceHelper.checkFake();
    }
}
