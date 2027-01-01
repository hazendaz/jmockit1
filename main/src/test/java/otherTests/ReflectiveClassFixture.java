/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

import org.junit.jupiter.api.TestInstance;

/** Only the launcher knows the helper class. */
public class ReflectiveClassFixture {
    /** Used by both engines. */
    public ReflectiveClassFixture() {
    }

    /** Install the fake when the runner invokes class setup. */
    @org.junit.BeforeClass
    @org.junit.jupiter.api.BeforeAll
    public static void install() {
        invoke("checkFake");
    }

    /** Validate the fake inside the test and again after method cleanup. */
    @org.junit.Test
    @org.junit.jupiter.api.Test
    public void check() {
        verify();
        invoke("checkMethodFake");
    }

    /** Class cleanup must run after user teardown. */
    @org.junit.AfterClass
    @org.junit.jupiter.api.AfterAll
    public static void verify() {
        org.junit.Assert.assertEquals(2, invoke("value"));
    }

    /**
     * Calls the external helper.
     *
     * @param method
     *            operation to perform
     *
     * @return result of the operation
     */
    @SuppressWarnings("RethrowReflectiveOperationExceptionAsLinkageError")
    private static Object invoke(String method) {
        try {
            return Class.forName(System.getProperty("fixture.helper")).getMethod(method).invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** A fresh class for the JUnit 4 static initializer. */
    public static class Vintage {
        static {
            install();
        }

        /** Created after initialization. */
        public Vintage() {
        }

        /** Static initialization can occur inside the first method boundary. */
        @org.junit.AfterClass
        public static void afterClass() {
            verify();
        }

        /** Check the class fake. */
        @org.junit.Test
        public void check() {
            verify();
        }
    }

    /** Exercises cleanup when no method runs. */
    public static class FailedSetup {
        /** Required by the JUnit 4 runner. */
        public FailedSetup() {
        }

        /** Install a class fake before aborting setup. */
        @org.junit.BeforeClass
        @org.junit.jupiter.api.BeforeAll
        public static void beforeClass() {
            install();
            throw new IllegalStateException("class setup failed");
        }

        /** Should never run. */
        @org.junit.Test
        @org.junit.jupiter.api.Test
        public void check() {
            throw new AssertionError();
        }
    }

    /** Jupiter constructs this instance before its before-all callbacks. */
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    public static class Jupiter {
        static {
            install();
        }

        /** Created after initialization. */
        public Jupiter() {
        }

        /** Check the class fake. */
        @org.junit.jupiter.api.Test
        void check() {
            verify();
        }
    }
}
