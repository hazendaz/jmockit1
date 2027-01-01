/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

import junit.framework.TestCase;

/** The launcher chooses the helper and operations without linking the fixture to JMockit. */
@SuppressWarnings("JdkObsolete") // This fixture exercises the JUnit 3 adapter and direct TestResult execution.
public class LegacyFixture extends TestCase {
    /** Control for tests running on another thread during an active session. */
    public static class Plain extends TestCase {
        /** Used by the legacy runner. */
        public Plain() {
        }

        /**
         * Ordinary reflection must leave the active owner alone.
         *
         * @throws Exception
         *             if the method cannot be called
         */
        public void testReflection() throws Exception {
            assertEquals(3, String.class.getMethod("length").invoke("abc"));
        }
    }

    /** Used by suite discovery. */
    public LegacyFixture() {
    }

    /**
     * Call a runtime-selected operation.
     *
     * @param operation
     *            helper method name
     *
     * @return its result
     */
    public static Object call(String operation) {
        try {
            return Class.forName(System.getProperty("legacy.helper")).getMethod(operation).invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new LinkageError("Cannot invoke " + operation, e);
        }
    }

    @Override
    protected void setUp() {
        if ("setupFailure".equals(System.getProperty("legacy.phase"))) {
            call("checkFake");
            throw new IllegalStateException("setup failed");
        } else if ("setup".equals(System.getProperty("legacy.phase"))) {
            call("checkFake");
        }
    }

    /** Check setup visibility or perform the operation under test. */
    public void testBody() {
        String phase = System.getProperty("legacy.phase");
        if ("setup".equals(phase) || "class".equals(phase)) {
            assertEquals(2, call("value"));
        } else if ("failure".equals(phase)) {
            call("checkFake");
            fail("deliberate failure");
        } else if ("plain".equals(phase)) {
            assertEquals(3, "abc".length());
        } else if (!"teardown".equals(phase) && !"teardownFailure".equals(phase)) {
            call(phase);
        }
    }

    @Override
    protected void tearDown() {
        if ("teardownFailure".equals(System.getProperty("legacy.phase"))) {
            call("checkFake");
            throw new IllegalStateException("teardown failed");
        }
        if ("teardown".equals(System.getProperty("legacy.phase"))) {
            call("checkFake");
        }
    }
}
