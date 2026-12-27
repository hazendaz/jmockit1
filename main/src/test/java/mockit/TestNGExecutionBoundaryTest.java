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

class TestNGExecutionBoundaryTest {
    public static class Account {
        public boolean active() {
            return true;
        }
    }

    public static class FullyMocked {
        @Mocked
        Account account;

        @org.testng.annotations.Test
        public void usesFullMock() {
            org.testng.Assert.assertFalse(new Account().active());
        }
    }

    public static class RealAccount {
        @org.testng.annotations.BeforeMethod
        public void checkRestoration() {
            org.testng.Assert.assertTrue(new Account().active());
        }

        @org.testng.annotations.Test
        public void usesRealAccount() {
            org.testng.Assert.assertTrue(new Account().active());
        }
    }

    @Test
    void repeatedFirstClassGetsAFreshRollbackPoint() {
        runSuite(FullyMocked.class);
        runSuite(FullyMocked.class, RealAccount.class);
    }

    private static void runSuite(Class<?>... classes) {
        TestNG suite = new TestNG(false);
        suite.setVerbose(0);
        suite.setTestClasses(classes);
        suite.run();
        assertEquals(0, suite.getStatus());
        assertTrue(new Account().active(), "Full mock survived TestNG execution");
    }
}
