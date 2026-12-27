/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

import mockit.internal.expectations.RecordAndReplayExecution;

import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

/**
 * The Class ConcurrentRunnerTest.
 */
class ConcurrentRunnerTest {
    /**
     * The Class OtherClass.
     */
    static class OtherClass {
        /**
         * Instantiates a new other class.
         */
        OtherClass() {
        }

        /**
         * Must not start.
         */
        @Test
        void mustNotStart() {
            throw new AssertionError("Competing test started");
        }
    }

    /**
     * Instantiates a new concurrent runner test.
     */
    ConcurrentRunnerTest() {
    }

    /**
     * On worker.
     *
     * @param <T>
     *            the t
     * @param action
     *            the action
     *
     * @return the t
     *
     * @throws Exception
     *             the exception
     */
    private static <T> T onWorker(Callable<T> action) throws Exception {
        FutureTask<T> result = new FutureTask<>(action);
        Thread worker = new Thread(result, "competing runner");
        worker.setDaemon(true);
        worker.start();
        return result.get(10, TimeUnit.SECONDS);
    }

    /**
     * Rejects overlapping class without disturbing replay.
     *
     * @param value
     *            the value
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void rejectsOverlappingClassWithoutDisturbingReplay(@Injectable IntSupplier value) throws Exception {
        new Expectations() {
            {
                value.getAsInt();
                result = 42;
            }
        };
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        onWorker(() -> {
            LauncherFactory.create().execute(
                    LauncherDiscoveryRequestBuilder.request().selectors(selectClass(OtherClass.class)).build(),
                    listener);
            return null;
        });
        assertEquals(0, listener.getSummary().getTestsStartedCount());
        Throwable error = listener.getSummary().getFailures().get(0).getException();
        assertInstanceOf(IllegalStateException.class, error);
        assertTrue(error.getMessage().contains("JMockit test already active"));
        assertEquals(42, onWorker(value::getAsInt));
    }

    /**
     * Another thread cannot end or replace an active phase.
     *
     * @param value
     *            the value
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void anotherThreadCannotEndOrReplaceAnActivePhase(@Injectable IntSupplier value) throws Exception {
        new Expectations() {
            {
                onWorker(() -> {
                    assertThrows(IllegalStateException.class, RecordAndReplayExecution::endCurrentReplayIfAny);
                    assertThrows(IllegalStateException.class, () -> new Expectations() {
                    });
                    assertThrows(IllegalStateException.class, () -> new Verifications() {
                    });
                    return null;
                });
                value.getAsInt();
                result = 7;
            }
        };
        assertEquals(7, value.getAsInt());
    }
}
