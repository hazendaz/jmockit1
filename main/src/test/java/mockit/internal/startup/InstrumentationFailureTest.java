/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.startup;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import mockit.integration.TestRunnerDecorator;
import mockit.internal.ClassFile;
import mockit.internal.state.MockFixture;
import mockit.internal.state.SavePoint;
import mockit.internal.state.TestRun;

import org.junit.jupiter.api.Test;

/**
 * The Class InstrumentationFailureTest.
 */
final class InstrumentationFailureTest {
    /**
     * The Class Target.
     */
    private static final class Target {

        /**
         * Instantiates a new target.
         */
        private Target() {
        }
    }

    /**
     * The Class Runner.
     */
    private static final class Runner extends TestRunnerDecorator {
        /**
         * Instantiates a new runner.
         */
        private Runner() {
            // Do not allow 'public' instantiation.
        }

        /**
         * Finish.
         *
         * @param point
         *            the point
         * @param primary
         *            the primary
         *
         * @throws Throwable
         *             the throwable
         */
        static void finish(SavePoint point, Throwable primary) throws Throwable {
            concludeTestMethodExecution(point, primary, false);
        }
    }

    /**
     * Instantiates a new instrumentation failure test.
     */
    InstrumentationFailureTest() {
    }

    /**
     * Rejected batch leaves fixture unchanged.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void rejectedBatchLeavesFixtureUnchanged() throws Exception {
        InternalError rejected = new InternalError("rejected batch");
        Instrumentation stub = (Instrumentation) Proxy.newProxyInstance(Instrumentation.class.getClassLoader(),
                new Class<?>[] { Instrumentation.class }, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isModifiableClass":
                            return true;
                        case "retransformClasses":
                            throw new UnmodifiableClassException();
                        case "redefineClasses":
                            throw rejected;
                        default:
                            throw new AssertionError(method);
                    }
                });
        Field field = Startup.class.getDeclaredField("instrumentation");
        field.setAccessible(true);
        Instrumentation previous = Startup.instrumentation();
        MockFixture fixture = TestRun.mockFixture();
        byte[] before = fixture.getRedefinedClassfile(Target.class);
        SavePoint point = new SavePoint();
        boolean inside = TestRun.isInsideNoMockingZone();
        try {
            field.set(null, stub);
            assertFalse(Startup.retransformClass(Target.class));
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                    () -> fixture.redefineMethods(Map.of(Target.class, new byte[0])));
            assertSame(rejected, failure.getCause());
            assertTrue(failure.getMessage().contains(Target.class.getName()));
            assertSame(before, fixture.getRedefinedClassfile(Target.class));

            fixture.addRedefinedClass(
                    new ClassDefinition(Target.class, ClassFile.readBytesFromClassFile(Target.class)));
            AssertionError original = new AssertionError("test failure");
            assertSame(original, assertThrows(AssertionError.class, () -> Runner.finish(point, original)));
            assertSame(rejected, original.getSuppressed()[0].getCause());
            assertTrue(inside == TestRun.isInsideNoMockingZone());
        } finally {
            field.set(null, previous);
            point.rollback();
        }
        assertSame(before, fixture.getRedefinedClassfile(Target.class));
    }

    /**
     * Temporary transformer removed when hosts already loaded.
     */
    @Test
    void temporaryTransformerRemovedWhenHostsAlreadyLoaded() {
        AtomicReference<Object> installed = new AtomicReference<>();
        Instrumentation stub = (Instrumentation) Proxy.newProxyInstance(Instrumentation.class.getClassLoader(),
                new Class<?>[] { Instrumentation.class }, (proxy, method, args) -> {
                    if ("addTransformer".equals(method.getName())) {
                        installed.set(args[0]);
                        return null;
                    }
                    if ("removeTransformer".equals(method.getName())) {
                        assertSame(installed.getAndSet(null), args[0]);
                        return true;
                    }
                    throw new AssertionError(method);
                });
        assertThrows(IllegalStateException.class, () -> ClassLoadingBridgeFields.install(stub, "java.lang.Object"));
        assertNull(installed.get());
    }
}
