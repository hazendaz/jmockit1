/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.support;

import mockit.Expectations;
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

    /** The runner must report this missing call even when no fake was constructed. */
    public static void expectMissingCall() {
        ServiceFake.expectMissingCall();
    }
}

/** Keeps the anonymous fake two calls away from the test. */
final class ServiceFake {
    /** Provides static operations only. */
    private ServiceFake() {
    }

    /** Records an invocation without replaying it. */
    static void expectMissingCall() {
        Runnable task = new Runnable() {
            @Override
            public void run() {
            }
        };
        new Expectations(task) {
            {
                task.run();
                times = 1;
            }
        };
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
