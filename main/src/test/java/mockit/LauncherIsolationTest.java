/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.nio.file.Path;
import java.util.List;

import mockit.integration.JUnitTestClass;
import mockit.internal.state.TestSession;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.runner.JUnitCore;

import junit.framework.TestResult;
import junit.framework.TestSuite;
import otherTests.JUnit38StyleTest;
import otherTests.JUnit4Test;
import otherTests.LegacyFixture;
import otherTests.ReflectiveClassFixture;
import otherTests.support.ServiceHelper;

/** Run each entry point in its own agent JVM. */
class LauncherIsolationTest {
    /** Create the parent test. */
    LauncherIsolationTest() {
    }

    /**
     * Run independent probes.
     *
     * @param dir
     *            child working directory
     *
     * @throws Exception
     *             on child failure
     */
    @Test
    void isolatedLaunchers(@TempDir Path dir) throws Exception {
        for (String mode : List.of("direct", "adapter", "vintage", "early", "suite")) {
            AgentProcess.run(dir, getClass().getName(), "", List.of("-Dlauncher.mode=" + mode));
        }
    }

    /**
     * Launch one probe.
     *
     * @param args
     *            unused
     *
     * @throws Exception
     *             on initialization failure
     */
    public static void main(String[] args) throws Exception {
        String mode = System.getProperty("launcher.mode");
        System.setProperty("legacy.helper", ServiceHelper.class.getName());
        assertFalse(JUnitTestClass.usesJMockit(LegacyFixture.class));
        restored();
        if ("early".equals(mode)) {
            checkExternalInitialization();
            System.setProperty("legacy.phase", "class");
            try (JUnitScope ignored = JUnitScope.open(Early.class)) {
                Class.forName(Early.class.getName());
                assertEquals(2, ServiceHelper.value());
                run("adapter", Early.class);
            }
            restored();
            return;
        }
        if ("suite".equals(mode)) {
            checkSuite();
            checkMixedOrder();
            return;
        }
        for (String phase : List.of("plain", "setup", "checkFake", "teardown", "checkMethodFake", "plain")) {
            System.setProperty("legacy.phase", phase);
            run(mode, LegacyFixture.class);
            restored();
        }
        if ("direct".equals(mode)) {
            checkFailures();
        } else {
            System.setProperty("legacy.phase", "expectMissingCall");
            if ("adapter".equals(mode)) {
                var result = JUnitCore.runClasses(LegacyFixture.class);
                assertEquals(1, result.getRunCount());
                assertEquals(1, result.getFailureCount());
                assertEquals(mockit.internal.expectations.invocation.MissingInvocation.class,
                        result.getFailures().get(0).getException().getClass());
            } else {
                var listener = new SummaryGeneratingListener();
                LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                        .filters(includeEngines("junit-vintage")).selectors(selectClass(LegacyFixture.class)).build(),
                        listener);
                assertEquals(1, listener.getSummary().getTestsFailedCount());
                assertEquals(1, listener.getSummary().getTotalFailureCount());
                assertEquals(mockit.internal.expectations.invocation.MissingInvocation.class,
                        listener.getSummary().getFailures().get(0).getException().getClass());
            }
            restored();
        }
    }

    /** The legacy observer checks restoration in setup and the test body. */
    private static void checkMixedOrder() {
        for (Class<?>[] order : List.of(new Class<?>[] { JUnit4Test.class, JUnit38StyleTest.class },
                new Class<?>[] { JUnit38StyleTest.class, JUnit4Test.class })) {
            var result = JUnitCore.runClasses(order);
            assertTrue(result.wasSuccessful(), () -> result.getFailures().toString());
            assertEquals(4, result.getRunCount());
            restored();
        }
    }

    /**
     * Initialize before constructing either runner. Also cover a launch abandoned before discovery.
     *
     * @throws Exception
     *             if the launcher cannot initialize the class
     */
    private static void checkExternalInitialization() throws Exception {
        try (JUnitScope outer = JUnitScope.open(LegacyFixture.class)) {
            try (JUnitScope inner = JUnitScope.open(Early.class)) {
                assertThrows(IllegalStateException.class, outer::close);
                TestWorker.onWorker(() -> assertThrows(IllegalStateException.class, inner::close));
            }
        }
        restored();
        System.setProperty("fixture.helper", ServiceHelper.class.getName());
        Class<?> vintage = ReflectiveClassFixture.Vintage.class;
        try (JUnitScope ignored = JUnitScope.open(vintage)) {
            assertFalse(TestSession.isActive());
            Class.forName(vintage.getName());
            assertEquals(2, ServiceHelper.value());
            var result = JUnitCore.runClasses(vintage);
            assertEquals(1, result.getRunCount());
            assertTrue(result.wasSuccessful(), () -> result.getFailures().toString());
            assertEquals(2, ServiceHelper.value());
        }
        restored();
        Class<?> jupiter = ReflectiveClassFixture.Jupiter.class;
        try (JUnitScope ignored = JUnitScope.open(jupiter)) {
            Class.forName(jupiter.getName());
            assertEquals(2, ServiceHelper.value());
            var listener = new SummaryGeneratingListener();
            LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                    .filters(includeEngines("junit-jupiter")).selectors(selectMethod(jupiter, "check")).build(),
                    listener);
            assertEquals(0, listener.getSummary().getTotalFailureCount());
            assertEquals(1, listener.getSummary().getTestsSucceededCount());
        }
        restored();
        try (JUnitScope ignored = JUnitScope.open(LegacyFixture.class)) {
            ServiceHelper.checkFake();
        }
        restored();
        var failure = assertThrows(ExceptionInInitializerError.class, () -> {
            try (JUnitScope ignored = JUnitScope.open(Broken.class)) {
                Class.forName(Broken.class.getName());
            }
        });
        assertEquals("initializer failed", failure.getCause().getMessage());
        restored();
    }

    /** Ensure verification and cleanup run inside the JUnit 3 result boundary. */
    private static void checkFailures() {
        for (String phase : List.of("setupFailure", "failure", "teardownFailure", "expectMissingCall")) {
            System.setProperty("legacy.phase", phase);
            TestResult result = new TestResult();
            new TestSuite(LegacyFixture.class).run(result);
            assertEquals(1, result.runCount());
            boolean assertion = "failure".equals(phase);
            assertEquals(assertion ? 1 : 0, result.failureCount());
            assertEquals(assertion ? 0 : 1, result.errorCount());
            Throwable error = (assertion ? result.failures() : result.errors()).nextElement().thrownException();
            if ("expectMissingCall".equals(phase)) {
                assertEquals(mockit.internal.expectations.invocation.MissingInvocation.class, error.getClass());
            } else {
                assertEquals(assertion ? "deliberate failure" : phase.replace("Failure", " failed"),
                        error.getMessage());
            }
            restored();
        }
    }

    /** Exercise suite assembly and TestSetup with a nested method using another fake. */
    private static void checkSuite() {
        System.setProperty("legacy.phase", "checkMethodFake");
        TestResult result = new TestResult();
        try (JUnitScope ignored = JUnitScope.open(Assembly.class)) {
            Assembly.suite().run(result);
            assertEquals(1, result.runCount());
            assertEquals(0, result.errorCount());
            assertEquals(0, result.failureCount());
            assertEquals(2, ServiceHelper.value());
        }
        restored();
        result = new TestResult();
        new junit.extensions.TestSetup(new TestSuite(LegacyFixture.class)) {
            @Override
            protected void setUp() {
                ServiceHelper.checkFake();
            }

            @Override
            protected void tearDown() {
                assertEquals(2, ServiceHelper.value());
            }
        }.run(result);
        assertEquals(1, result.runCount());
        assertEquals(0, result.failureCount());
        assertEquals(0, result.errorCount());
        restored();
    }

    /** Constructor invoked by TestSuite during assembly. */
    public static class Assembly extends LegacyFixture {
        /** Install before TestResult exists. */
        public Assembly() {
            call("checkFake");
        }

        /**
         * Construct a classic JUnit 3 suite.
         *
         * @return the assembled suite
         */
        public static TestSuite suite() {
            return new TestSuite(Assembly.class);
        }
    }

    /** Initialization fails after modifying global state. */
    private static final class Broken {
        static {
            ServiceHelper.checkFake();
            if (ServiceHelper.value() == 2) {
                throw new IllegalStateException("initializer failed");
            }
        }

        /** Only class initialization is used. */
        private Broken() {
        }
    }

    /** Check immediately before a later runner has an opportunity to clean up. */
    private static void restored() {
        assertEquals(1, ServiceHelper.value());
        assertFalse(TestSession.isActive());
    }

    /**
     * Run one method through the chosen engine.
     *
     * @param mode
     *            launcher path
     * @param type
     *            fixture type
     */
    private static void run(String mode, Class<? extends LegacyFixture> type) {
        if ("direct".equals(mode)) {
            TestResult result = new TestResult();
            new TestSuite(type).run(result);
            assertEquals(1, result.runCount());
            assertEquals(0, result.failureCount());
            assertEquals(0, result.errorCount());
        } else if ("adapter".equals(mode)) {
            var result = JUnitCore.runClasses(type);
            assertEquals(1, result.getRunCount());
            assertTrue(result.wasSuccessful(), () -> result.getFailures().toString());
        } else {
            var listener = new SummaryGeneratingListener();
            LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                    .filters(includeEngines("junit-vintage")).selectors(selectClass(type)).build(), listener);
            assertEquals(0, listener.getSummary().getTotalFailureCount());
            assertEquals(1, listener.getSummary().getTestsSucceededCount());
        }
    }

    /** Initialized by the launcher before discovery. */
    public static class Early extends LegacyFixture {
        static {
            call("checkFake");
        }

        /** Created by JUnit. */
        public Early() {
        }
    }
}
