/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.support;

import mockit.Mock;
import mockit.MockUp;

/** Delegates fake installation without referencing the mocking API in its bytecode. */
public final class ServiceHelper {
    /** Provides static operations only. */
    private ServiceHelper() {
    }

    /**
     * Returns the service value used to detect leaks.
     *
     * @return 1 unless the test's fake is active
     */
    public static int value() {
        return 1;
    }

    /** Verifies the fake before control returns to the runner. */
    public static void checkFake() {
        ServiceFake.install();
        org.junit.Assert.assertEquals(2, value());
    }
}

/** Keeps the anonymous fake two calls away from the test. */
final class ServiceFake {
    /** Provides static operations only. */
    private ServiceFake() {
    }

    /** Leaves restoration to the runner. */
    static void install() {
        new MockUp<ServiceHelper>() {
            /**
             * Value.
             *
             * @return the int
             */
            @Mock
            public int value() {
                return 2;
            }
        };
    }
}
