/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import mockit.integration.TestRunnerDecorator;
import mockit.internal.state.TestSession;

/**
 * A synchronous launcher boundary for fakes installed before JUnit controls a test class. Open before initialization or
 * suite assembly and close after the last test, including when discovery fails. Use a separate scope for each
 * independent launch.
 *
 * <pre>
 * try (JUnitScope scope = JUnitScope.open(MyTest.class)) {
 *     Class.forName(MyTest.class.getName(), true, MyTest.class.getClassLoader());
 *     JUnitCore.runClasses(MyTest.class);
 * }
 * </pre>
 *
 * The class literal does not initialize the class. Only the first mocking operation acquires a session. Existing
 * startup fakes are outside this boundary.
 */
public final class JUnitScope implements AutoCloseable {
    /** Invocation identity used to enforce nesting and thread confinement. */
    private final Object key;
    /** Whether cleanup has already been attempted. */
    private boolean closed;

    /**
     * Begin tracking before the launcher initializes the class.
     *
     * @param type
     *            test or suite class
     */
    private JUnitScope(Class<?> type) {
        key = TestSession.openLauncherScope(type);
    }

    /**
     * Begin a launch on the current thread.
     *
     * @param type
     *            test or suite class, supplied without initialization
     *
     * @return a scope to close on this thread in reverse order of creation
     */
    public static JUnitScope open(Class<?> type) {
        return new JUnitScope(type);
    }

    /** Verify expectations and restore the state preceding the first mocking operation. */
    @Override
    public synchronized void close() {
        if (!closed) {
            TestSession.checkLauncherScope(key);
            closed = true;
            TestRunnerDecorator.finishDeferredJUnitTest();
        }
    }
}
