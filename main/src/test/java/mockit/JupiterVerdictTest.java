/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.util.LinkedHashMap;
import java.util.Map;

import mockit.integration.junit5.ExpectedException;
import mockit.internal.expectations.invocation.MissingInvocation;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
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

        /**
         * Unmet minimum.
         */
        @Test
        @Order(9)
        void unmetMinimum() {
            new MockUp<Service>() {
                /**
                 * Value.
                 *
                 * @return the int
                 */
                @Mock(minInvocations = 2)
                int value() {
                    return 3;
                }
            };
            assertEquals(3, new Service().value());
        }
    }

    /**
     * The Class AbortingDependency.
     */
    static class AbortingDependency {
        /**
         * Instantiates a new aborting dependency.
         */
        AbortingDependency() {
            throw new TestAbortedException("user aborted construction");
        }
    }

    /**
     * The Class AbortedSetup.
     */
    static class AbortedSetup {
        /** The dependency. */
        @Tested
        AbortingDependency dependency;

        /**
         * Instantiates a new aborted setup.
         */
        AbortedSetup() {
        }

        /**
         * User abort.
         */
        @Test
        @ExpectedException(Exception.class)
        void userAbort() {
            throw new AssertionError("Body ran after aborted setup");
        }
    }

    /**
     * The Class Outcomes.
     */
    private static final class Outcomes implements TestExecutionListener {
        /** The results. */
        final Map<String, TestExecutionResult> results = new LinkedHashMap<>();
        /** The started. */
        int started;

        /**
         * Instantiates a new outcomes.
         */
        private Outcomes() {
        }

        @Override
        public void executionStarted(TestIdentifier id) {
            if (id.isTest()) {
                started++;
            }
        }

        @Override
        public void executionFinished(TestIdentifier id, TestExecutionResult result) {
            if (id.isTest()) {
                MethodSource source = (MethodSource) id.getSource().orElseThrow();
                results.put(source.getMethodName(), result);
            } else if (result.getThrowable().isPresent()) {
                results.put(id.getUniqueId(), result);
            }
        }

        /**
         * Check.
         *
         * @param name
         *            the name
         * @param status
         *            the status
         * @param type
         *            the type
         * @param fragments
         *            the fragments
         *
         * @return the throwable
         */
        Throwable check(String name, TestExecutionResult.Status status, Class<?> type, String... fragments) {
            TestExecutionResult result = results.remove(name);
            assertNotNull(result, name);
            assertEquals(status, result.getStatus(), () -> name + ": " + result);
            Throwable error = result.getThrowable().orElseThrow();
            assertEquals(type, error.getClass());
            for (String fragment : fragments) {
                assertTrue(error.getMessage().contains(fragment), error::getMessage);
            }
            return error;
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
        Outcomes listener = new Outcomes();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                .filters(includeEngines("junit-jupiter")).selectors(selectClass(Fixtures.class)).build(), listener);
        assertEquals(9, listener.started);
        assertEquals(9, listener.results.size());
        for (String name : new String[] { "matchingBody", "restoredAfterFailure", "creationInsideAssertion",
                "matchingReplay" }) {
            assertEquals(TestExecutionResult.Status.SUCCESSFUL, listener.results.remove(name).getStatus(), name);
        }
        listener.check("missingException", TestExecutionResult.Status.FAILED, AssertionError.class,
                "Expected java.lang.IllegalArgumentException to be thrown");
        listener.check("wrongMessage", TestExecutionResult.Status.FAILED, IllegalArgumentException.class, "not exact");
        listener.check("uncalledFake", TestExecutionResult.Status.FAILED, MissingInvocation.class, "exactly 1",
                "value()", "invoked 0 time(s)");
        listener.check("unmetMinimum", TestExecutionResult.Status.FAILED, MissingInvocation.class, "at least 2",
                "value()", "invoked 1 time(s)");
        assertNull(listener
                .check("aborted", TestExecutionResult.Status.ABORTED, TestAbortedException.class, "assumption failed")
                .getCause());
        assertTrue(listener.results.isEmpty());
    }

    /**
     * Setup aborts preserve the original failure.
     */
    @Test
    void setupAbortsPreserveTheOriginalFailure() {
        Outcomes listener = new Outcomes();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                .filters(includeEngines("junit-jupiter")).selectors(selectClass(AbortedSetup.class)).build(), listener);
        assertEquals(1, listener.started);
        assertEquals(1, listener.results.size());
        Throwable userAbort = listener.check("userAbort", TestExecutionResult.Status.ABORTED,
                TestAbortedException.class, "user aborted construction");
        assertEquals("user aborted construction", userAbort.getMessage());
        assertNull(userAbort.getCause());

        checkSetup("mockit.ClassLoadingAndJREMocksTest", "attemptToMockJREClassThatIsNeverMockable", "java.lang.Class",
                IllegalArgumentException.class, "java.lang.Class is not mockable");
        checkSetup("mockit.MisusedMockingAPITest", "attemptingToMockAllInstancesOfExceptionSubclass",
                "mockit.MisusedMockingAPITest$CustomException", IllegalArgumentException.class,
                "CustomException is not mockable (mock parameter \"anyCustomException\")");
        checkSetup("mockit.StandardDI2Test",
                "attemptToCreateTestedObjectThroughAnnotatedConstructorWithMissingInjectables", "",
                IllegalArgumentException.class, "no tested/injectable value was found for parameter \"action\"");
        checkSetup("mockit.TestedClassInjectedFromMockParametersTest",
                "attemptToInstantiateTestedClassWithNoInjectables", "", IllegalArgumentException.class,
                "no tested/injectable value was found for parameter \"first\"");
        checkSetup("mockit.TestedClassWithAnnotatedDITest", "failForAnnotatedFieldWhichLacksAnInjectable", "",
                IllegalStateException.class,
                "Missing @Tested or @Injectable for field Runnable action2 (\"secondAction\")");
        checkSetup("mockit.TestedClassWithAnnotatedDITest",
                "failForAnnotatedFieldHavingAnInjectableOfTheSameTypeWhichWasAlreadyConsumed", "java.lang.Runnable",
                IllegalStateException.class, "Missing @Tested or @Injectable for field int anotherValue");
        for (String suffix : new String[] { "", "2" }) {
            checkSetup("mockit.TestedFieldWithFailedFullDITest",
                    "attemptToUseTestedObjectWhoseCreationFailedDueToInjectableWithNullValue" + suffix, "",
                    IllegalStateException.class,
                    "Missing @Tested or @Injectable for parameter \"value\" in constructor ClassWithParameterizedConstructor(int value)");
        }
        checkSetup("mockit.TestedFieldWithFailedConstructorDITest",
                "attemptToUseTestedObjectWhoseCreationFailedDueToInjectableWithoutAValue", "java.lang.String",
                IllegalArgumentException.class,
                "No injectable value available for parameter \"value\" in constructor ClassWithOneParameter(Integer value)");
        int checked = 0;
        for (var method : JREMockingTest.class.getDeclaredMethods()) {
            if (method.getName().equals("attemptToMockUnmockableJREClass")) {
                String type = method.getParameterTypes()[0].getName();
                String message = type.startsWith("java.io.") ? "Class " + type + " cannot be @Mocked fully"
                        : type + " is not mockable";
                checkSetup(JREMockingTest.class.getName(), method.getName(), type, IllegalArgumentException.class,
                        message);
                checked++;
            }
        }
        assertEquals(24, checked);
    }

    /**
     * Check setup.
     *
     * @param fixture
     *            the fixture
     * @param method
     *            the method
     * @param parameter
     *            the parameter
     * @param causeType
     *            the original setup exception type
     * @param message
     *            the message
     */
    private static void checkSetup(String fixture, String method, String parameter,
            Class<? extends Throwable> causeType, String message) {
        Outcomes listener = new Outcomes();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                .filters(includeEngines("junit-jupiter")).selectors(selectMethod(fixture, method, parameter)).build(),
                listener);
        assertEquals(1, listener.started);
        assertEquals(1, listener.results.size());
        Throwable abort = listener.check(method, TestExecutionResult.Status.ABORTED, TestAbortedException.class,
                "Expected exception occurred in setup", message);
        assertNotNull(abort.getCause(), method);
        assertEquals(causeType, abort.getCause().getClass(), method);
        assertTrue(abort.getCause().getMessage().contains(message));
    }
}
