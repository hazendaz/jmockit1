/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit5;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Collectors;

import mockit.Capturing;
import mockit.Injectable;
import mockit.Mocked;
import mockit.Tested;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.faking.FakeStates;
import mockit.internal.injection.PersistenceResources;
import mockit.internal.state.SavePoint;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;
import mockit.internal.util.StackTrace;
import mockit.internal.util.Utilities;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestInstancePostProcessor;
import org.opentest4j.TestAbortedException;

/**
 * The Class JMockitExtension.
 */
public final class JMockitExtension extends TestRunnerDecorator implements BeforeAllCallback, AfterAllCallback,
        TestInstancePostProcessor, BeforeEachCallback, AfterEachCallback, BeforeTestExecutionCallback,
        AfterTestExecutionCallback, ParameterResolver, TestExecutionExceptionHandler {
    /** The exceptions. */
    private static final ExtensionContext.Namespace EXCEPTIONS = ExtensionContext.Namespace
            .create(JMockitExtension.class);

    /** The save point for test class. */
    @Nullable
    private SavePoint savePointForTestClass;
    /** The save point for test. */
    @Nullable
    private SavePoint savePointForTest;
    /** The save point for test method. */
    @Nullable
    private SavePoint savePointForTestMethod;
    /** The parameter values. */
    private Object[] parameterValues;
    /** The init context. */
    private ParamValueInitContext initContext = new ParamValueInitContext(null, null, null,
            "No callbacks have been processed, preventing parameter population");

    /**
     * Instantiates a new j mockit extension.
     */
    public JMockitExtension() {
    }

    @Override
    public void beforeAll(@NonNull ExtensionContext context) {
        if (!isRegularTestClass(context)) {
            return;
        }

        acquireClassSession(context);
        @Nullable
        Class<?> testClass = context.getTestClass().orElse(null);
        savePointForTestClass = new SavePoint();
        // Ensure JMockit state and test class logic is handled before any test instance is created
        if (testClass != null) {
            updateTestClassState(null, testClass);
        }

        if (testClass == null) {
            initContext = new ParamValueInitContext(null, null, null,
                    "@BeforeAll setup failed to acquire 'Class' of test");
            return;
        }

        // @BeforeAll can be used on instance methods depending on @TestInstance(PER_CLASS) usage
        Object testInstance = context.getTestInstance().orElse(null);
        Method beforeAllMethod = Utilities.getAnnotatedDeclaredMethod(testClass, BeforeAll.class);
        if (testInstance == null) {
            initContext = new ParamValueInitContext(null, testClass, beforeAllMethod,
                    "@BeforeAll setup failed to acquire instance of test class");
            return;
        }

        if (beforeAllMethod != null) {
            initContext = new ParamValueInitContext(testInstance, testClass, beforeAllMethod, null);
            parameterValues = createInstancesForAnnotatedParameters(testInstance, beforeAllMethod, null);
        }
    }

    // The store releases ownership even if PER_CLASS instance creation or beforeAll fails.
    /**
     * Acquire class session.
     *
     * @param context
     *            the context
     */
    @SuppressWarnings("deprecation")
    private static void acquireClassSession(ExtensionContext context) {
        TestSession.checkAccess();
        ExtensionContext.Store root = context.getRoot().getStore(EXCEPTIONS);
        if (root.get(PersistenceResources.class) == null) {
            PersistenceResources run = PersistenceResources.openRun();
            root.put(PersistenceResources.class, (ExtensionContext.Store.CloseableResource & AutoCloseable) run::close);
        }
        ExtensionContext.Store store = context.getStore(EXCEPTIONS);
        if (store.get(TestSession.class) == null) {
            TestSession session = TestSession.enter();
            store.put(TestSession.class, (ExtensionContext.Store.CloseableResource & AutoCloseable) session::close);
        }
    }

    /**
     * Is regular test class.
     *
     * @param context
     *            the context
     *
     * @return true, if successful
     */
    private static boolean isRegularTestClass(@NonNull ExtensionContext context) {
        Class<?> testClass = context.getTestClass().orElse(null);
        return testClass != null && !testClass.isAnnotationPresent(Nested.class);
    }

    @Override
    public void postProcessTestInstance(@NonNull Object testInstance, @NonNull ExtensionContext context) {
        if (!isRegularTestClass(context)) {
            return;
        }

        acquireClassSession(context);
        TestRun.enterNoMockingZone();

        try {
            handleMockFieldsForWholeTestClass(testInstance);
        } finally {
            TestRun.exitNoMockingZone();
        }

        TestRun.setRunningIndividualTest(testInstance);
    }

    @Override
    public void beforeEach(@NonNull ExtensionContext context) {
        TestSession.checkAccess();
        Object testInstance = context.getTestInstance().orElse(null);
        Class<?> testClass = context.getTestClass().orElse(null);
        if (testInstance == null) {
            initContext = new ParamValueInitContext(null, null, null,
                    "@BeforeEach setup failed to acquire instance of test class");
            return;
        }

        TestRun.prepareForNextTest();
        TestRun.enterNoMockingZone();

        try {
            savePointForTest = new SavePoint();
            createInstancesForTestedFieldsBeforeSetup(testInstance);

            if (testClass == null) {
                initContext = new ParamValueInitContext(null, null, null,
                        "@BeforeEach setup failed to acquire Class<?> of test");
                return;
            }

            Method beforeEachMethod = Utilities.getAnnotatedDeclaredMethod(testClass, BeforeEach.class);
            if (beforeEachMethod != null) {
                initContext = new ParamValueInitContext(testInstance, testClass, beforeEachMethod, null);
                parameterValues = createInstancesForAnnotatedParameters(testInstance, beforeEachMethod, null);
            }
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    @Override
    public void beforeTestExecution(@NonNull ExtensionContext context) {
        Class<?> testClass = context.getTestClass().orElse(null);
        Method testMethod = context.getTestMethod().orElse(null);
        Object testInstance = context.getTestInstance().orElse(null);

        if (testMethod == null || testInstance == null) {
            initContext = new ParamValueInitContext(testInstance, testClass, testMethod,
                    "@Test failed to acquire instance of test class, or target method");
            return;
        }

        TestRun.enterNoMockingZone();

        try {
            savePointForTestMethod = new SavePoint();
            createInstancesForTestedFieldsFromBaseClasses(testInstance);
            initContext = new ParamValueInitContext(testInstance, testClass, testMethod, null);
            parameterValues = createInstancesForAnnotatedParameters(testInstance, testMethod, null);
            createInstancesForTestedFields(testInstance);
        } catch (Throwable e) {
            if (isExpectedException(context, e)) {
                throw new TestAbortedException("Expected exception occurred in setup: " + e.getMessage());
            }
            throw e;
        } finally {
            TestRun.exitNoMockingZone();
        }

        TestRun.setRunningIndividualTest(testInstance);
    }

    @Override
    public boolean supportsParameter(@NonNull ParameterContext parameterContext,
            @NonNull ExtensionContext extensionContext) {
        return parameterContext.isAnnotated(Tested.class) || parameterContext.isAnnotated(Mocked.class)
                || parameterContext.isAnnotated(Injectable.class) || parameterContext.isAnnotated(Capturing.class);
    }

    @Override
    public Object resolveParameter(@NonNull ParameterContext parameterContext,
            @NonNull ExtensionContext extensionContext) {
        int parameterIndex = parameterContext.getIndex();
        if (parameterValues == null) {
            String warning = initContext.warning;
            StringBuilder exceptionMessage = new StringBuilder(
                    "JMockit failed to provide parameters to JUnit 5 ParameterResolver.");
            if (warning != null) {
                exceptionMessage.append("\nAdditional info: ").append(warning);
            }
            exceptionMessage.append("\n - Class: ").append(initContext.displayClass());
            exceptionMessage.append("\n - Method: ").append(initContext.displayMethod());
            throw new IllegalStateException(exceptionMessage.toString());
        }
        return parameterValues[parameterIndex];
    }

    @Override
    public void handleTestExecutionException(@NonNull ExtensionContext context, @NonNull Throwable throwable)
            throws Throwable {
        if (!(throwable instanceof TestAbortedException) && isExpectedException(context, throwable)) {
            context.getStore(EXCEPTIONS).put(ExpectedException.class, true);
            return;
        }

        StackTrace.filterStackTrace(throwable);
        throw throwable;
    }

    @Override
    public void afterTestExecution(@NonNull ExtensionContext context) {
        SavePoint methodScope = savePointForTestMethod;
        if (methodScope == null) {
            return;
        }

        savePointForTestMethod = null;
        TestRun.enterNoMockingZone();

        try {
            verifyTestExecution(context);
        } finally {
            try {
                cleanUpTestMethod(methodScope);
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    /**
     * Clean up test method.
     *
     * @param methodScope
     *            the method scope
     */
    private static void cleanUpTestMethod(@NonNull SavePoint methodScope) {
        try {
            methodScope.rollback();
        } finally {
            try {
                clearTestedObjectsIfAny();
            } finally {
                TestRun.finishCurrentTestExecution();
            }
        }
    }

    /**
     * Verify test execution.
     *
     * @param context
     *            the context
     */
    private static void verifyTestExecution(@NonNull ExtensionContext context) {
        FakeStates fakeStates = TestRun.getFakeStates();
        try {
            Error replayFailure = RecordAndReplayExecution.endCurrentReplayIfAny();
            if (replayFailure != null && !isExpectedException(context, replayFailure)) {
                StackTrace.filterStackTrace(replayFailure);
                throw replayFailure;
            }

            // Rolling back the method scope removes the states of method-local fakes.
            try {
                fakeStates.verifyMissingInvocations();
            } catch (MissingInvocation missing) {
                if (!isExpectedException(context, missing)) {
                    throw missing;
                }
                return;
            }

            ExpectedException expected = context.getRequiredTestMethod().getAnnotation(ExpectedException.class);
            if (expected != null && replayFailure == null && context.getExecutionException().isEmpty()
                    && context.getStore(EXCEPTIONS).get(ExpectedException.class) == null) {
                throw new AssertionError("Expected " + expected.value().getName() + " to be thrown");
            }
        } finally {
            fakeStates.resetExpectations();
        }
    }

    @Override
    public void afterEach(@NonNull ExtensionContext context) {
        TestSession.checkAccess();
        try {
            finishPersistenceScope();
        } finally {
            if (savePointForTest != null) {
                savePointForTest.rollback();
                savePointForTest = null;
            }
        }
    }

    @Override
    public void afterAll(@NonNull ExtensionContext context) {
        if (context.getStore(EXCEPTIONS).get(TestSession.class) == null) {
            return;
        }
        TestSession.checkAccess();
        if (savePointForTestClass != null && isRegularTestClass(context)) {
            savePointForTestClass.rollback();
            savePointForTestClass = null;

            clearFieldTypeRedefinitions();
            TestRun.setCurrentTestClass(null);
        }
    }

    /**
     * The Class ParamValueInitContext.
     */
    private static class ParamValueInitContext {
        /** The instance. */
        private final Object instance;
        /** The clazz. */
        private final Class<?> clazz;
        /** The method. */
        private final Method method;
        /** The warning. */
        private final String warning;

        /**
         * Instantiates a new param value init context.
         *
         * @param instance
         *            the instance
         * @param clazz
         *            the clazz
         * @param method
         *            the method
         * @param warning
         *            the warning
         */
        ParamValueInitContext(Object instance, Class<?> clazz, Method method, String warning) {
            this.instance = instance;
            this.clazz = clazz;
            this.method = method;
            this.warning = warning;
        }

        /**
         * Checks if is before all method.
         *
         * @return true, if successful
         */
        boolean isBeforeAllMethod() {
            return method != null && method.getDeclaredAnnotation(BeforeAll.class) != null;
        }

        /**
         * Checks if is before each method.
         *
         * @return true, if successful
         */
        boolean isBeforeEachMethod() {
            return method != null && method.getDeclaredAnnotation(BeforeEach.class) != null;
        }

        /**
         * Display class.
         *
         * @return the string
         */
        String displayClass() {
            return clazz == null ? "<no class reference>" : clazz.getName();
        }

        /**
         * Display method.
         *
         * @return the string
         */
        String displayMethod() {
            if (method == null) {
                return "<no method reference>";
            }
            String methodPrefix = isBeforeAllMethod() ? "@BeforeAll " : isBeforeEachMethod() ? "@BeforeEach " : "";
            String args = Arrays.stream(method.getParameterTypes()).map(Class::getName)
                    .collect(Collectors.joining(", "));
            return methodPrefix + method.getName() + "(" + args + ")";
        }

        @Override
        public String toString() {
            return "ParamContext{hasInstance=" + (instance == null ? "false" : "true") + ", class=" + clazz
                    + ", method=" + method + ", warning=" + warning + "}";
        }
    }

    /**
     * Is expected exception.
     *
     * @param context
     *            the context
     * @param throwable
     *            the throwable
     *
     * @return true, if successful
     */
    private static boolean isExpectedException(@NonNull ExtensionContext context, @NonNull Throwable throwable) {
        Method testMethod = context.getTestMethod().orElse(null);
        ExpectedException expectedException = testMethod != null ? testMethod.getAnnotation(ExpectedException.class)
                : null;

        if (expectedException == null) {
            return false;
        }

        return expectedException.value().isInstance(throwable) && matchesExpectedMessages(throwable, expectedException);
    }

    /**
     * Matches expected messages.
     *
     * @param throwable
     *            the throwable
     * @param expectedException
     *            the expected exception
     *
     * @return true, if successful
     */
    private static boolean matchesExpectedMessages(Throwable throwable, ExpectedException expectedException) {
        String[] expectedMessages = expectedException.expectedMessages();
        if (expectedMessages.length == 0) {
            // No message requirement
            return true;
        }

        String actualMessage = throwable.getMessage();
        if (actualMessage == null) {
            return false;
        }

        boolean contains = expectedException.messageContains();
        for (String expected : expectedMessages) {
            if (contains) {
                if (actualMessage.contains(expected)) {
                    return true;
                }
            } else if (actualMessage.equals(expected)) {
                return true;
            }
        }
        return false;
    }

}
