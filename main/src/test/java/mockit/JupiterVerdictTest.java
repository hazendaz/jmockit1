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

import mockit.integration.junit5.ExpectedException;
import mockit.internal.expectations.invocation.MissingInvocation;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.opentest4j.TestAbortedException;

/** Check the engine's verdict, including failures raised after the test method returns. */
class JupiterVerdictTest {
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
     * The Class Fixtures.
     */
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class Fixtures {
        /**
         * Instantiates a new fixtures.
         */
        Fixtures() {
        }

        /**
         * Matching body.
         */
        @Test
        @Order(1)
        @ExpectedException(value = IllegalArgumentException.class, expectedMessages = { "first", "second" })
        void matchingBody() {
            throw new IllegalArgumentException("the second option");
        }

        /**
         * Missing exception.
         */
        @Test
        @Order(2)
        @ExpectedException(IllegalArgumentException.class)
        void missingException() {
        }

        /**
         * Wrong message.
         */
        @Test
        @Order(3)
        @ExpectedException(value = IllegalArgumentException.class, expectedMessages = "exact", messageContains = false)
        void wrongMessage() {
            throw new IllegalArgumentException("not exact");
        }

        /**
         * Uncalled fake.
         */
        @Test
        @Order(4)
        void uncalledFake() {
            new MockUp<Service>() {
                /**
                 * Value.
                 *
                 * @return the int
                 */
                @Mock(invocations = 1)
                int value() {
                    return 2;
                }
            };
        }

        /**
         * Restored after failure.
         */
        @Test
        @Order(5)
        void restoredAfterFailure() {
            assertEquals(1, new Service().value());
        }

        /**
         * Creation inside assertion.
         */
        @Test
        @Order(6)
        void creationInsideAssertion() {
            assertThrows(IllegalStateException.class, () -> {
                new MockUp<Service>() {
                    /**
                     * Value.
                     *
                     * @return the int
                     */
                    @Mock(minInvocations = 1)
                    int value() {
                        return 2;
                    }
                };
                assertEquals(2, new Service().value());
                throw new IllegalStateException();
            });
        }

        /**
         * Matching replay.
         *
         * @param task
         *            the task
         */
        @Test
        @Order(7)
        @ExpectedException(MissingInvocation.class)
        void matchingReplay(@Injectable Runnable task) {
            new Expectations() {
                {
                    task.run();
                }
            };
        }

        /**
         * Aborted.
         */
        @Test
        @Order(8)
        @ExpectedException(Exception.class)
        void aborted() {
            throw new TestAbortedException("assumption failed");
        }
    }

    /**
     * Instantiates a new jupiter verdict test.
     */
    JupiterVerdictTest() {
    }

    /**
     * Verifies outcomes across invocations.
     */
    @Test
    void verifiesOutcomesAcrossInvocations() {
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(
                LauncherDiscoveryRequestBuilder.request().selectors(selectClass(Fixtures.class)).build(), listener);
        TestExecutionSummary summary = listener.getSummary();
        assertEquals(8, summary.getTestsStartedCount());
        assertEquals(1, summary.getTestsAbortedCount());
        assertEquals(4, summary.getTestsSucceededCount());
        assertEquals(3, summary.getTotalFailureCount());
        Throwable missing = summary.getFailures().get(0).getException();
        assertInstanceOf(AssertionError.class, missing);
        assertTrue(missing.getMessage().contains(IllegalArgumentException.class.getName()));
        assertInstanceOf(IllegalArgumentException.class, summary.getFailures().get(1).getException());
        assertInstanceOf(MissingInvocation.class, summary.getFailures().get(2).getException());
    }
}
