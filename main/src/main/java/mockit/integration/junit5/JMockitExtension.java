/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit5;

import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.Capturing;
import mockit.Injectable;
import mockit.Mocked;
import mockit.Tested;
import mockit.integration.JUnitTestClass;
import mockit.integration.TestRunnerDecorator;
import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.mocking.ParameterTypeRedefinitions;
import mockit.internal.faking.FakeStates;
import mockit.internal.injection.PersistenceResources;
import mockit.internal.injection.TestedClassInstantiations;
import mockit.internal.injection.TestedParameters;
import mockit.internal.state.SavePoint;
import mockit.internal.state.TestRun;
import mockit.internal.state.TestSession;
import mockit.internal.util.ParameterNameExtractor;
import mockit.internal.util.StackTrace;
import mockit.internal.util.TestMethod;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestInstancePostProcessor;
import org.junit.platform.commons.support.AnnotationSupport;
import org.opentest4j.TestAbortedException;

/**
 * Integrates JMockit with JUnit Jupiter. The startup agent enables extension autodetection by default. With
 * {@code -Djunit.jupiter.extensions.autodetection.enabled=false}, register this extension explicitly using
 * {@code @ExtendWith(JMockitExtension.class)} on each test class that uses JMockit.
 */
public final class JMockitExtension extends TestRunnerDecorator implements BeforeAllCallback, AfterAllCallback,
        TestInstancePostProcessor, BeforeEachCallback, AfterEachCallback, BeforeTestExecutionCallback,
        AfterTestExecutionCallback, ParameterResolver, TestExecutionExceptionHandler, InvocationInterceptor {
    /** The exceptions. */
    private static final ExtensionContext.Namespace EXCEPTIONS = ExtensionContext.Namespace
            .create(JMockitExtension.class);

    /**
     * The Class Scope.
     */
    private static final class Scope {
        /** The arguments. */
        final Map<Method, Object[]> arguments = new HashMap<>();
        /** The class cleanup. */
        final List<Runnable> classCleanup = new ArrayList<>();
        /** The outer. */
        SavePoint outer;
        /** The method. */
        SavePoint method;
        /** The needs cleanup. */
        boolean needsCleanup;

        /**
         * Instantiates a new scope.
         */
        private Scope() {
        }
    }

    // Stores inherit entries from ancestors, so a nested test must use its own key.
    /**
     * Scope.
     *
     * @param context
     *            the context
     *
     * @return the scope
     */
    private static Scope scope(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(EXCEPTIONS);
        String key = context.getUniqueId();
        Scope scope = store.get(key, Scope.class);
        if (scope == null) {
            scope = new Scope();
            store.put(key, scope);
        }
        return scope;
    }

    /**
     * Instantiates a new j mockit extension.
     */
    public JMockitExtension() {
    }

    /**
     * Participates.
     *
     * @param context
     *            the context
     *
     * @return true, if successful
     */
    private static boolean participates(ExtensionContext context) {
        return JUnitTestClass.usesJMockit(context.getRequiredTestClass());
    }

    @Override
    public <T> T interceptTestClassConstructor(Invocation<T> invocation,
            ReflectiveInvocationContext<Constructor<T>> constructor, ExtensionContext context) throws Throwable {
        if (context.getTestInstanceLifecycle().orElse(null) == TestInstance.Lifecycle.PER_CLASS
                && !participates(context)) {
            deferClass(context);
        }
        return invocation.proceed();
    }

    /**
     * Bind cleanup to the class store so a failed constructor still releases its session.
     *
     * @param context
     *            Jupiter class context
     */
    @SuppressWarnings("deprecation")
    private static void deferClass(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(EXCEPTIONS);
        String key = "deferred:" + context.getUniqueId();
        if (store.get(key) == null) {
            TestSession.deferJUnitClass(context.getRequiredTestClass());
            store.put(key,
                    (ExtensionContext.Store.CloseableResource & AutoCloseable) TestRunnerDecorator::finishDeferredJUnitTest);
        }
    }

    @Override
    public void beforeAll(@NonNull ExtensionContext context) {
        if (!participates(context)) {
            deferClass(context);
            return;
        }
        if (!isRegularTestClass(context)) {
            TestSession.checkAccess();
            scope(context).outer = new SavePoint();
            return;
        }

        acquireClassSession(context);
        Scope scope = scope(context);
        if (scope.outer == null) {
            scope.outer = new SavePoint();
            updateTestClassState(null, context.getRequiredTestClass());
        }
    }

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
        if (!participates(context)) {
            return;
        }
        if (!isRegularTestClass(context)) {
            return;
        }

        acquireClassSession(context);
        TestRun.enterNoMockingZone();

        try {
            // PER_CLASS creates the instance before beforeAll. Switch classes before scanning fields.
            if (context.getTestMethod().isEmpty() && scope(context).outer == null) {
                scope(context).outer = new SavePoint();
            }
            updateTestClassState(testInstance, context.getRequiredTestClass());
        } finally {
            TestRun.exitNoMockingZone();
        }

        TestRun.setRunningIndividualTest(testInstance);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void beforeEach(@NonNull ExtensionContext context) {
        if (!participates(context)) {
            TestSession.deferJUnitTest();
            return;
        }
        TestSession methodSession = TestSession.enterJUnitTest();
        context.getStore(EXCEPTIONS).put(TestSession.class,
                (ExtensionContext.Store.CloseableResource & AutoCloseable) methodSession::close);
        Scope scope = scope(context);
        TestRun.prepareForNextTest();
        scope.outer = new SavePoint();
        scope.needsCleanup = true;
        Object owner = fieldOwner(context);
        TestRun.setRunningIndividualTest(owner);
        createInstancesForTestedFieldsBeforeSetup(owner);
    }

    /**
     * Field owner.
     *
     * @param context
     *            the context
     *
     * @return the object
     */
    private static Object fieldOwner(ExtensionContext context) {
        // Nested methods run on the inner instance, but the extension scans fields on the outer class.
        return context.getRequiredTestInstances().getAllInstances().get(0);
    }

    @Override
    public void beforeTestExecution(@NonNull ExtensionContext context) {
        if (!participates(context)) {
            return;
        }
        Scope scope = scope(context);
        Method method = context.getRequiredTestMethod();
        try {
            scope.method = new SavePoint();
            Object owner = fieldOwner(context);
            createInstancesForTestedFieldsFromBaseClasses(owner);
            if (method.getParameterCount() > 0) {
                arguments(scope, method, owner);
            }
            createInstancesForTestedFields(owner);
        } catch (Throwable e) {
            if (!(e instanceof TestAbortedException) && isExpectedException(context, e)) {
                throw new TestAbortedException("Expected exception occurred in setup: " + e.getMessage(), e);
            }
            throw e;
        }
    }

    @Override
    public boolean supportsParameter(@NonNull ParameterContext parameter, @NonNull ExtensionContext context) {
        if (!participates(context) || !(parameter.getDeclaringExecutable() instanceof Method)) {
            return false;
        }
        Method method = (Method) parameter.getDeclaringExecutable();
        boolean supported = context.getTestMethod().filter(method::equals).isPresent()
                || AnnotationSupport.isAnnotated(method, BeforeEach.class)
                || AnnotationSupport.isAnnotated(method, AfterEach.class)
                || AnnotationSupport.isAnnotated(method, BeforeAll.class)
                || AnnotationSupport.isAnnotated(method, AfterAll.class);
        return supported && (parameter.isAnnotated(Tested.class) || parameter.isAnnotated(Mocked.class)
                || parameter.isAnnotated(Injectable.class) || parameter.isAnnotated(Capturing.class));
    }

    @Override
    public Object resolveParameter(@NonNull ParameterContext parameter, @NonNull ExtensionContext context) {
        TestSession.checkAccess();
        Method method = (Method) parameter.getDeclaringExecutable();
        Scope scope = scope(context);
        if (context.getTestMethod().isEmpty()) {
            return scope.arguments.computeIfAbsent(method, m -> classArguments(scope, m, context))[parameter
                    .getIndex()];
        }
        return arguments(scope, method, fieldOwner(context))[parameter.getIndex()];
    }

    // Class callbacks can run without an instance. Their parameters must never change the owner of test fields.
    /**
     * Class arguments.
     *
     * @param scope
     *            the scope
     * @param method
     *            the method
     * @param context
     *            the context
     *
     * @return the object[]
     */
    private static Object[] classArguments(Scope scope, Method method, ExtensionContext context) {
        TestRun.enterNoMockingZone();
        try {
            ParameterNameExtractor.extractNames(method.getDeclaringClass());
            Object[] values = new Object[method.getParameterCount()];
            TestMethod info = new TestMethod(method, values);
            ParameterTypeRedefinitions mocks = new ParameterTypeRedefinitions(info, values);
            scope.classCleanup.add(0, mocks::cleanUp);
            TestedClassInstantiations objects = new TestedClassInstantiations();
            scope.classCleanup.add(0, objects::finishPersistenceScope);
            scope.classCleanup.add(0, objects::clearTestedObjects);
            Object target = context.getTestInstance().orElse(method.getDeclaringClass());
            new TestedParameters(info, objects).createTestedParameters(target, mocks.getInjectableParameters());
            return values;
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * Arguments.
     *
     * @param scope
     *            the scope
     * @param method
     *            the method
     * @param target
     *            the target
     *
     * @return the object[]
     */
    private static Object[] arguments(Scope scope, Method method, Object target) {
        Object[] values = scope.arguments.get(method);
        if (values == null) {
            scope.needsCleanup = true;
            ParameterNameExtractor.extractNames(method.getDeclaringClass());
            values = createInstancesForAnnotatedParameters(target, method, null);
            scope.arguments.put(method, values);
        }
        return values;
    }

    @Override
    public void handleTestExecutionException(@NonNull ExtensionContext context, @NonNull Throwable throwable)
            throws Throwable {
        if (!participates(context)) {
            throw throwable;
        }
        if (!(throwable instanceof TestAbortedException) && isExpectedException(context, throwable)) {
            context.getStore(EXCEPTIONS).put(ExpectedException.class, true);
            return;
        }

        StackTrace.filterStackTrace(throwable);
        throw throwable;
    }

    @Override
    public void afterTestExecution(@NonNull ExtensionContext context) {
        if (!participates(context)) {
            return;
        }
        Scope scope = scope(context);
        if (scope.method != null) {
            TestRun.enterNoMockingZone();
            try {
                runAll(() -> verifyTestExecution(context), () -> cleanUpTestMethod(scope));
            } finally {
                TestRun.exitNoMockingZone();
            }
        }
    }

    /**
     * Clean up test method.
     *
     * @param scope
     *            the scope
     */
    private static void cleanUpTestMethod(Scope scope) {
        SavePoint method = scope.method;
        scope.method = null;
        scope.needsCleanup = false;
        runAll(() -> {
            if (method != null) {
                method.rollback();
            }
        }, TestRunnerDecorator::clearTestedObjectsIfAny, TestRun::finishCurrentTestExecution);
    }

    // Like try-with-resources, keep the first failure and attach any later cleanup failures.
    /**
     * Run all.
     *
     * @param steps
     *            the steps
     */
    private static void runAll(Runnable... steps) {
        Throwable first = null;
        for (Runnable step : steps) {
            try {
                step.run();
            } catch (RuntimeException | Error failure) {
                if (first == null) {
                    first = failure;
                } else if (!sameInstance(first, failure)) {
                    first.addSuppressed(failure);
                }
            }
        }
        if (first instanceof Error) {
            throw (Error) first;
        }
        if (first != null) {
            throw (RuntimeException) first;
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
        if (!participates(context)) {
            finishDeferredJUnitTest();
            return;
        }
        TestSession.checkAccess();
        Scope scope = scope(context);
        scope.arguments.clear();
        TestRun.enterNoMockingZone();
        try {
            // A failed setup can skip afterTestExecution. Teardown can also create new parameters.
            runAll(() -> {
                if (scope.needsCleanup) {
                    runAll(TestRun.getFakeStates()::resetExpectations, () -> cleanUpTestMethod(scope));
                }
            }, TestRunnerDecorator::finishPersistenceScope, TestRunnerDecorator::clearTestedObjectsCreatedDuringSetup,
                    () -> rollback(scope), () -> TestRun.getExecutingTest().setRecordAndReplay(null),
                    TestRun::clearCurrentTestInstance);
        } finally {
            TestRun.exitNoMockingZone();
        }
    }

    /**
     * Rollback.
     *
     * @param scope
     *            the scope
     */
    private static void rollback(Scope scope) {
        SavePoint savePoint = scope.outer;
        scope.outer = null;
        if (savePoint != null) {
            savePoint.rollback();
        }
    }

    @Override
    public void afterAll(@NonNull ExtensionContext context) {
        if (!participates(context)) {
            return;
        }
        if (context.getStore(EXCEPTIONS).get(TestSession.class) == null) {
            return;
        }
        TestSession.checkAccess();
        Scope scope = scope(context);
        scope.classCleanup.add(() -> rollback(scope));
        if (isRegularTestClass(context)) {
            scope.classCleanup.add(TestRunnerDecorator::clearFieldTypeRedefinitions);
            scope.classCleanup.add(() -> TestRun.setTestedClassInstantiations(null));
            scope.classCleanup.add(() -> TestRun.setCurrentTestClass(null));
        }
        TestRun.enterNoMockingZone();
        try {
            runAll(scope.classCleanup.toArray(new Runnable[0]));
        } finally {
            scope.arguments.clear();
            scope.classCleanup.clear();
            TestRun.exitNoMockingZone();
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
