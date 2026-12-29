/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.util.Collections;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.MethodOrdererContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

/** Exercise the same three methods without changing the original dynamic-first rollback scenario. */
class AbstractClassOrderTest {
    /**
     * The Class Reverse.
     */
    static class Reverse implements MethodOrderer {
        /**
         * Instantiates a new reverse.
         */
        Reverse() {
        }

        @Override
        public void orderMethods(MethodOrdererContext context) {
            new MethodOrderer.MethodName().orderMethods(context);
            Collections.reverse(context.getMethodDescriptors());
        }
    }

    // Retain the inherited generatedSubclass field so the identity check spans all three methods.
    /**
     * The Class Reversed.
     */
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @TestMethodOrder(Reverse.class)
    static class Reversed extends TestedAbstractClassTest {

        /**
         * Instantiates a new reversed.
         */
        Reversed() {
        }
    }

    /**
     * The Class Shuffled.
     */
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @TestMethodOrder(MethodOrderer.Random.class)
    static class Shuffled extends TestedAbstractClassTest {

        /**
         * Instantiates a new shuffled.
         */
        Shuffled() {
        }
    }

    /**
     * Instantiates a new abstract class order test.
     */
    AbstractClassOrderTest() {
    }

    /**
     * Rollback is independent of method order.
     */
    @Test
    void rollbackIsIndependentOfMethodOrder() {
        for (Class<?> fixture : new Class<?>[] { Reversed.class, Shuffled.class }) {
            var listener = new SummaryGeneratingListener();
            LauncherFactory.create().execute(
                    LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                            .selectors(selectClass(fixture))
                            .configurationParameter("junit.jupiter.execution.order.random.seed", "337").build(),
                    listener);
            var summary = listener.getSummary();
            if (!summary.getFailures().isEmpty()) {
                throw new AssertionError(fixture.getName(), summary.getFailures().get(0).getException());
            }
            assertEquals(3, summary.getTestsSucceededCount());
        }
    }
}
