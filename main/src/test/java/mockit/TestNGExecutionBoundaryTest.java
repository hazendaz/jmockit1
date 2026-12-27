/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.testng.TestNG;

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
            org.testng.Assert.assertFalse(new Account().active());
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
            org.testng.Assert.assertTrue(new Account().active());
        }

        /**
         * Uses real account.
         */
        @org.testng.annotations.Test
        public void usesRealAccount() {
            org.testng.Assert.assertTrue(new Account().active());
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
