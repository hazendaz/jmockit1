/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static mockit.TestWorker.onWorker;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.concurrent.CountDownLatch;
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
     * Unrelated j unit classes do not acquire the active session.
     *
     * @param value
     *            the value
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void unrelatedJUnitClassesDoNotAcquireTheActiveSession(@Injectable IntSupplier value) throws Exception {
        new Expectations() {
            {
                int unused = value.getAsInt();
                result = 42;
            }
        };
        onWorker(() -> {
            try (JUnitScope ignored = JUnitScope.open(otherTests.LegacyFixture.Plain.class)) {
                var legacy = new junit.framework.TestResult();
                new junit.framework.TestSuite(otherTests.LegacyFixture.Plain.class).run(legacy);
                assertEquals(1, legacy.runCount());
                assertEquals(0, legacy.errorCount());
                assertEquals(0, legacy.failureCount());
            }
            var adapter = org.junit.runner.JUnitCore.runClasses(otherTests.LegacyFixture.Plain.class);
            assertEquals(1, adapter.getRunCount());
            assertTrue(adapter.wasSuccessful(), adapter.getFailures().toString());
            try (JUnitScope ignored = JUnitScope.open(otherTests.LegacyFixture.class)) {
                assertThrows(IllegalStateException.class, otherTests.support.ServiceHelper::checkFake);
            }
            var result = org.junit.runner.JUnitCore.runClasses(otherTests.PlainJUnitFixture.class);
            assertEquals(1, result.getRunCount());
            assertTrue(result.wasSuccessful(), result.getFailures().toString());
            var listener = new SummaryGeneratingListener();
            LauncherFactory.create()
                    .execute(LauncherDiscoveryRequestBuilder.request()
                            .filters(org.junit.platform.launcher.EngineFilter.includeEngines("junit-jupiter"))
                            .selectors(selectClass(otherTests.PlainJUnitFixture.class)).build(), listener);
            assertEquals(1, listener.getSummary().getTestsSucceededCount());
            return null;
        });
        assertEquals(42, value.getAsInt());
    }

    /**
     * Jupiter timeout can record.
     *
     * @param value
     *            the value
     */
    @Test
    @org.junit.jupiter.api.Timeout(value = 5, threadMode = org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD)
    void jupiterTimeoutCanRecord(@Injectable IntSupplier value) {
        recordAndReplay(value);
    }

    /**
     * Preemptive assertion can record.
     *
     * @param value
     *            the value
     */
    @Test
    void preemptiveAssertionCanRecord(@Injectable IntSupplier value) {
        org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(5),
                () -> recordAndReplay(value));
    }

    /**
     * Record and replay.
     *
     * @param value
     *            the value
     */
    private static void recordAndReplay(IntSupplier value) {
        new Expectations() {
            {
                int unused = value.getAsInt();
                result = 42;
            }
        };
        assertEquals(42, value.getAsInt());
    }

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
     * The Class Service.
     */
    static class Service {
        /**
         * Instantiates a new service.
         */
        Service() {
        }

        /**
         * Value.
         *
         * @return the int
         */
        int value() {
            return 1;
        }
    }

    /**
     * Worker sees real method after rollback.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void workerSeesRealMethodAfterRollback() throws Exception {
        var point = new mockit.internal.state.SavePoint();
        CountDownLatch replayed = new CountDownLatch(1);
        CountDownLatch restored = new CountDownLatch(1);
        TestWorker<Integer> worker;
        try {
            new MockUp<Service>() {
                /**
                 * Value.
                 *
                 * @return the int
                 */
                @Mock
                int value() {
                    return 2;
                }
            };
            worker = new TestWorker<>(() -> {
                Service service = new Service();
                try {
                    assertEquals(2, service.value());
                } finally {
                    replayed.countDown();
                }
                TestWorker.awaitSignal(restored);
                return service.value();
            });
            TestWorker.awaitSignal(replayed);
        } finally {
            point.rollback();
            restored.countDown();
        }
        assertEquals(1, worker.await());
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
                int unused = value.getAsInt();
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
                int unused = value.getAsInt();
                result = 7;
            }
        };
        assertEquals(7, value.getAsInt());
    }
}
