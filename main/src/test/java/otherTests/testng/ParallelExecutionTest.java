/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.testng.Assert.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import mockit.Expectations;
import mockit.Injectable;

import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

// Just to make sure no NPEs or other exceptions occur from JMockit-TestNG integration.
/**
 * The Class ParallelExecutionTest.
 */
public final class ParallelExecutionTest {
    /** The counter. */
    final AtomicInteger counter = new AtomicInteger();
    /** The active. */
    private final AtomicInteger active = new AtomicInteger();

    /** The task. */
    @Injectable
    Runnable task;

    /**
     * Record task.
     */
    @BeforeMethod
    public void recordTask() {
        assertEquals(active.incrementAndGet(), 1);
        new Expectations() {
            {
                task.run();
                times = 1;
            }
        };
    }

    /**
     * Release task.
     */
    @AfterMethod(alwaysRun = true)
    public void releaseTask() {
        assertEquals(active.decrementAndGet(), 0);
    }

    /**
     * Instantiates a new parallel execution test.
     */
    public ParallelExecutionTest() {
    }

    /**
     * Parallel execution.
     */
    @Test(threadPoolSize = 4, invocationCount = 10)
    public void parallelExecution() {
        task.run();
        counter.incrementAndGet();
    }

    /**
     * Check counter.
     */
    @AfterClass
    public void checkCounter() {
        assertEquals(counter.get(), 10);
    }
}
