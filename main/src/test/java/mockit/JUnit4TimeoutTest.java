/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;

import java.util.function.IntSupplier;

import mockit.internal.state.TestSession;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

/** JUnit 4 invokes timed methods on a different thread from the notifier. */
public final class JUnit4TimeoutTest {
    /** The runner. */
    private final Thread runner = Thread.currentThread();

    /**
     * Instantiates a new j unit4 timeout test.
     */
    public JUnit4TimeoutTest() {
    }

    /**
     * Plain timed method.
     */
    @Test(timeout = 5000)
    public void plainTimedMethod() {
        assertNotSame(runner, Thread.currentThread());
    }

    /**
     * Timed method can record without granting access to child threads.
     *
     * @param value
     *            the value
     *
     * @throws Exception
     *             the exception
     */
    @Test(timeout = 5000)
    public void timedMethodCanRecordWithoutGrantingAccessToChildThreads(@Injectable IntSupplier value)
            throws Exception {
        new Expectations() {
            {
                int unused = value.getAsInt();
                result = 42;
            }
        };
        TestWorker.onWorker(() -> assertThrows(IllegalStateException.class, TestSession::checkAccess));
        assertEquals(42, value.getAsInt());
    }

    /**
     * Timeout rule runs setup and test on worker.
     */
    @Test
    public void timeoutRuleRunsSetupAndTestOnWorker() {
        var result = org.junit.runner.JUnitCore.runClasses(RuleFixture.class);
        assertEquals(result.getFailures().toString(), 0, result.getFailureCount());
        assertEquals(1, result.getRunCount());
    }

    /**
     * The Class RuleFixture.
     */
    public static final class RuleFixture {
        /** The timeout. */
        @Rule
        public final Timeout timeout = Timeout.seconds(5);

        /** The value. */
        @Injectable
        IntSupplier value;

        /**
         * Instantiates a new rule fixture.
         */
        public RuleFixture() {
        }

        /**
         * Record.
         */
        @org.junit.Before
        public void record() {
            new Expectations() {
                {
                    int unused = value.getAsInt();
                    result = 23;
                }
            };
        }

        /**
         * Replay.
         */
        @Test
        public void replay() {
            assertEquals(23, value.getAsInt());
        }
    }
}
