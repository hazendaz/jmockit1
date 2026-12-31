/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.TestNG;

import otherTests.testng.ParallelExecutionTest;
import otherTests.testng.TestNGSharedMockFieldTest;

/**
 * The Class TestNGExecutionBoundaryTest.
 */
class TestNGExecutionBoundaryTest {
    /**
     * The Class Account.
     */
    public static class Account {
        /**
         * Instantiates a new account.
         */
        public Account() {
        }

        /**
         * Active.
         *
         * @return true, if successful
         */
        public boolean active() {
            return true;
        }
    }

    /**
     * The Class FullyMocked.
     */
    public static class FullyMocked {
        /** The account. */
        @Mocked
        Account account;

        /**
         * Instantiates a new fully mocked.
         */
        public FullyMocked() {
        }

        /**
         * Uses full mock.
         */
        @org.testng.annotations.Test
        public void usesFullMock() {
            assertFalse(new Account().active());
        }
    }

    /**
     * The Class RealAccount.
     */
    public static class RealAccount {
        /**
         * Instantiates a new real account.
         */
        public RealAccount() {
        }

        /**
         * Check restoration.
         */
        @org.testng.annotations.BeforeMethod
        public void checkRestoration() {
            assertTrue(new Account().active());
        }

        /**
         * Uses real account.
         */
        @org.testng.annotations.Test
        public void usesRealAccount() {
            assertTrue(new Account().active());
        }
    }

    /**
     * Instantiates a new test ng execution boundary test.
     */
    TestNGExecutionBoundaryTest() {
    }

    /**
     * Repeated first class gets a fresh rollback point.
     */
    @Test
    void repeatedFirstClassGetsAFreshRollbackPoint() {
        runSuite(FullyMocked.class);
        runSuite(FullyMocked.class, RealAccount.class);
    }

    /**
     * Runnable capture ends before test ng starts workers.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void runnableCaptureEndsBeforeTestNGStartsWorkers(@TempDir Path dir) throws Exception {
        AgentProcess.run(dir, TestNGExecutionBoundaryTest.class.getName(), "", List.of());
    }

    // Use a separate JVM because the parent Jupiter session owns the runner thread.
    /**
     * Main.
     *
     * @param args
     *            the args
     *
     * @throws Exception
     *             the exception
     */
    public static void main(String[] args) throws Exception {
        // Load the executor machinery before capturing Runnable, as happens in a full suite.
        ExecutorService pool = Executors.newFixedThreadPool(1);
        try {
            pool.submit(() -> 1).get(5, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        TestNG suite = new TestNG(false);
        suite.setPreserveOrder(true);
        suite.setTestClasses(new Class<?>[] { TestNGSharedMockFieldTest.class, ParallelExecutionTest.class });
        List<Class<?>> passed = new CopyOnWriteArrayList<>();
        suite.addListener(new ITestListener() {
            @Override
            public void onTestSuccess(ITestResult result) {
                passed.add(result.getTestClass().getRealClass());
            }
        });
        suite.run();
        assertEquals(0, suite.getStatus());
        assertEquals(TestNGSharedMockFieldTest.class, passed.get(0));
        assertEquals(10, passed.stream().filter(ParallelExecutionTest.class::equals).count());
    }

    /**
     * Run suite.
     *
     * @param classes
     *            the classes
     */
    private static void runSuite(Class<?>... classes) {
        TestNG suite = new TestNG(false);
        suite.setVerbose(0);
        suite.setTestClasses(classes);
        suite.run();
        assertEquals(0, suite.getStatus());
        assertTrue(new Account().active(), "Full mock survived TestNG execution");
    }
}
