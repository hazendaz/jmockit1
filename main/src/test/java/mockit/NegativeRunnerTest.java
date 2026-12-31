/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IllegalFormatCodePointException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import mockit.integration.JUnitTestClass;
import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.invocation.UnexpectedInvocation;
import mockit.internal.state.TestSession;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.runner.JUnitCore;
import org.junit.runners.BlockJUnit4ClassRunner;
import org.testng.TestListenerAdapter;
import org.testng.TestNG;

import otherTests.HelperOnlyFixture;
import otherTests.ReflectiveClassFixture;
import otherTests.ReflectiveFixture;
import otherTests.junit4.JUnit4ViolatedExpectationsTest;
import otherTests.support.ServiceHelper;
import otherTests.testng.TestNGViolatedExpectationsTest;

/** Deliberate failures never participate in ordinary discovery. */
class NegativeRunnerTest {
    /**
     * Instantiates a new negative runner test.
     */
    NegativeRunnerTest() {
    }

    /**
     * Verifies expected failures in an isolated jvm.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void verifiesExpectedFailuresInAnIsolatedJvm(@TempDir Path dir) throws Exception {
        AgentProcess.run(dir, getClass().getName(), "", List.of());
    }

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
        checkHelperCleanup(HelperOnlyFixture.class);
        assertFalse(JUnitTestClass.usesJMockit(ReflectiveFixture.class));
        System.setProperty("fixture.helper", ServiceHelper.class.getName());
        checkClassCleanup(ReflectiveClassFixture.class, ReflectiveClassFixture.class);
        checkClassCleanup(ReflectiveClassFixture.Vintage.class, ReflectiveClassFixture.Jupiter.class);
        checkFailedClassSetup();
        System.setProperty("fixture.operation", "checkFake");
        checkHelperCleanup(ReflectiveFixture.class);
        System.setProperty("fixture.operation", "expectMissingCall");
        checkReflectiveVerification();
        System.clearProperty("fixture.helper");
        System.clearProperty("fixture.operation");
        checkJUnit4();
        checkTestNG();
        checkSealedBuffer();
    }

    /**
     * Check restoration outside each class boundary.
     *
     * @param vintage
     *            JUnit 4 fixture
     * @param jupiter
     *            Jupiter fixture
     */
    private static void checkClassCleanup(Class<?> vintage, Class<?> jupiter) {
        assertFalse(JUnitTestClass.usesJMockit(vintage));
        assertFalse(JUnitTestClass.usesJMockit(jupiter));
        var result = JUnitCore.runClasses(vintage);
        assertEquals(1, result.getRunCount());
        assertTrue(result.wasSuccessful(), () -> result.getFailures().toString());
        assertEquals(1, ServiceHelper.value(), "JUnit 4 leaked the class fake");
        assertFalse(TestSession.isActive());
        var request = LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                .selectors(selectMethod(jupiter, "check")).build();
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(request, listener);
        var summary = listener.getSummary();
        assertTrue(summary.getFailures().isEmpty(), () -> summary.getFailures().get(0).getException().toString());
        assertEquals(1, summary.getTestsSucceededCount());
        assertEquals(1, ServiceHelper.value(), "Jupiter leaked the class fake");
        assertFalse(TestSession.isActive());
    }

    /** Setup failure must release the class session even without a test callback. */
    private static void checkFailedClassSetup() {
        var fixture = ReflectiveClassFixture.FailedSetup.class;
        var result = JUnitCore.runClasses(fixture);
        assertEquals(1, result.getFailureCount());
        assertEquals("class setup failed", result.getFailures().get(0).getMessage());
        assertEquals(1, ServiceHelper.value());
        assertFalse(TestSession.isActive());
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                .filters(includeEngines("junit-jupiter")).selectors(selectMethod(fixture, "check")).build(), listener);
        var failures = listener.getSummary().getFailures();
        assertEquals(1, failures.size());
        assertEquals("class setup failed", failures.get(0).getException().getMessage());
        assertEquals(1, ServiceHelper.value());
        assertFalse(TestSession.isActive());
    }

    /** Both engines must attribute a missed expectation to the reflective test. */
    private static void checkReflectiveVerification() {
        var result = JUnitCore.runClasses(ReflectiveFixture.class);
        assertEquals(1, result.getFailureCount());
        var error = result.getFailures().get(0).getException();
        assertEquals(MissingInvocation.class, error.getClass(), error::toString);
        assertFalse(TestSession.isActive());
        var request = LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                .selectors(selectMethod(ReflectiveFixture.class, "jupiter")).build();
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(request, listener);
        assertEquals(1, listener.getSummary().getTestsFailedCount());
        assertEquals(MissingInvocation.class, listener.getSummary().getFailures().get(0).getException().getClass());
        assertFalse(TestSession.isActive());
    }

    /**
     * Checks for leaked fakes outside each runner's lifecycle.
     *
     * @param fixture
     *            test class to launch
     */
    private static void checkHelperCleanup(Class<?> fixture) {
        var result = JUnitCore.runClasses(fixture);
        assertEquals(1, result.getRunCount());
        assertTrue(result.wasSuccessful(), () -> result.getFailures().toString());
        assertEquals(1, ServiceHelper.value(), "JUnit 4 leaked the helper's fake");
        assertFalse(TestSession.isActive());

        var request = LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                .selectors(selectMethod(fixture, "jupiter")).build();
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(request, listener);
        assertEquals(1, listener.getSummary().getTestsSucceededCount());
        assertEquals(1, ServiceHelper.value(), "Jupiter leaked the helper's fake");
        assertFalse(TestSession.isActive());
    }

    /**
     * Check j unit4.
     *
     * @throws Exception
     *             the exception
     */
    private static void checkJUnit4() throws Exception {
        // An explicit runner bypasses the class-level @Ignore for this launch alone.
        var result = new JUnitCore().run(new BlockJUnit4ClassRunner(JUnit4ViolatedExpectationsTest.class));
        assertEquals(5, result.getRunCount());
        assertEquals(5, result.getFailureCount());
        Map<String, Throwable> failures = new HashMap<>();
        for (var failure : result.getFailures()) {
            failures.put(failure.getDescription().getMethodName(), failure.getException());
        }
        failure(failures, 1, MissingInvocation.class, "Collaborator#doSomething()");
        failure(failures, 2, IllegalFormatCodePointException.class, "0x78");
        for (int id : new int[] { 4, 5, 6 }) {
            Throwable wrapper = failure(failures, id, Exception.class, "Unexpected exception");
            assertEquals(id == 5 ? IllegalFormatCodePointException.class : MissingInvocation.class,
                    wrapper.getCause().getClass());
        }
    }

    /**
     * Check test ng.
     */
    private static void checkTestNG() {
        TestNG suite = new TestNG(false);
        suite.setVerbose(0);
        suite.setTestClasses(new Class<?>[] { TestNGViolatedExpectationsTest.class });
        var listener = new TestListenerAdapter();
        suite.addListener(listener);
        suite.run();
        assertEquals(6, listener.getFailedTests().size());
        assertTrue(listener.getConfigurationFailures().isEmpty());
        Map<String, Throwable> failures = new HashMap<>();
        for (var result : listener.getFailedTests()) {
            failures.put(result.getName(), result.getThrowable());
        }
        failure(failures, 1, MissingInvocation.class, "Collaborator#doSomething()");
        failure(failures, 2, IllegalFormatCodePointException.class, "0x78");
        failure(failures, 3, UnexpectedInvocation.class, "Collaborator#Collaborator()");
        failure(failures, 4, MissingInvocation.class, "Collaborator#doSomething()");
        // TestNG 7.13 reports the actual exception in AssertJ's message without attaching it as the cause.
        failure(failures, 5, AssertionError.class, new IllegalFormatCodePointException('x').toString());
        failure(failures, 6, AssertionError.class, "Expecting code to raise a throwable");
    }

    /**
     * Failure.
     *
     * @param failures
     *            the failures
     * @param id
     *            the id
     * @param type
     *            the type
     * @param fragment
     *            the fragment
     *
     * @return the throwable
     */
    private static Throwable failure(Map<String, Throwable> failures, int id, Class<?> type, String fragment) {
        Throwable error = failures.get("expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_" + id);
        assertEquals(type, error.getClass(), error::toString);
        assertTrue(error.getMessage().contains(fragment), error::toString);
        return error;
    }

    /**
     * Check sealed buffer.
     *
     * @throws Exception
     *             the exception
     */
    private static void checkSealedBuffer() throws Exception {
        var request = LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                .configurationParameter("junit.jupiter.conditions.deactivate",
                        "org.junit.jupiter.engine.extension.DisabledCondition");
        Set<String> names = new HashSet<>();
        for (var method : InstanceSpecificMockingTest.class.getDeclaredMethods()) {
            if (method.getName().startsWith("mockByteBuffer")) {
                names.add(method.getName());
                request.selectors(selectMethod(InstanceSpecificMockingTest.class, method));
            }
        }
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(request.build(), listener);
        var summary = listener.getSummary();
        assertEquals(4, summary.getTestsStartedCount());
        if (!(boolean) Class.class.getMethod("isSealed").invoke(ByteBuffer.class)) {
            assertEquals(4, summary.getTestsSucceededCount());
            return;
        }
        assertEquals(4, summary.getTestsFailedCount());
        for (var failure : summary.getFailures()) {
            MethodSource source = (MethodSource) failure.getTestIdentifier().getSource().orElseThrow();
            assertTrue(names.remove(source.getMethodName()));
            Throwable error = failure.getException();
            assertEquals(IncompatibleClassChangeError.class, error.getClass(), error::toString);
            assertTrue(error.getMessage().contains("ByteBuffer") && error.getMessage().contains("sealed"),
                    error::toString);
        }
        assertTrue(names.isEmpty());
    }
}
