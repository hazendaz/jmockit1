/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;

/** Class definitions are shared by all runners. Only runner callbacks acquire ownership, never replay workers. */
public final class TestSession implements AutoCloseable {
    /** Timeout workers inherit the invocation key. Deferred keys are detached when the runner finishes. */
    private static final InheritableThreadLocal<Object> JUNIT_TEST = new InheritableThreadLocal<>();
    /** The current. */
    private static TestSession current;

    /** The owner. */
    private final Thread owner;
    /** The parent. */
    private final TestSession parent;
    /** The junit key. */
    private Object junitKey;
    /** The previous key. */
    private Object previousKey;
    /** State immediately before the first dynamic use of JMockit. */
    private SavePoint deferredPoint;

    /**
     * Instantiates a new test session.
     *
     * @param owner
     *            runner thread responsible for closing the session
     */
    private TestSession(Thread owner) {
        this.owner = owner;
        parent = current;
    }

    /**
     * Enter.
     *
     * @return the test session
     */
    public static synchronized TestSession enter() {
        checkAccess();
        current = new TestSession(Thread.currentThread());
        return current;
    }

    /**
     * Checks if is active.
     *
     * @return true, if successful
     */
    public static synchronized boolean isActive() {
        return current != null;
    }

    /** A runner boundary without session ownership or changes to global mocking state. */
    private static final class Deferred {
        /** Thread responsible for the runner callbacks. */
        private Thread runner = Thread.currentThread();
        /** Enclosing invocation, if any. */
        private Object previous = JUNIT_TEST.get();
        /** Ownership acquired at first use. */
        private TestSession session;
        /** Only a class scope may lend its ownership to a nested method. */
        private String className;

        /**
         * Instantiates a new deferred.
         */
        private Deferred() {
        }
    }

    /** Remember where to roll back if a dynamically selected helper starts mocking. */
    public static void deferJUnitTest() {
        JUNIT_TEST.set(new Deferred());
    }

    /**
     * Track class initialization without acquiring the global mocking session.
     *
     * @param type
     *            class being run
     */
    public static void deferJUnitClass(Class<?> type) {
        openLauncherScope(type);
    }

    /**
     * Push an inactive boundary before class initialization.
     *
     * @param type
     *            test or suite class
     *
     * @return the identity of this invocation
     */
    public static Object openLauncherScope(Class<?> type) {
        Deferred deferred = new Deferred();
        deferred.className = type.getName();
        JUNIT_TEST.set(deferred);
        return deferred;
    }

    /**
     * Reject out-of-order cleanup, including on threads inheriting the launcher's key.
     *
     * @param key
     *            identity returned when opening the scope
     */
    @SuppressWarnings("ReferenceEquality")
    public static void checkLauncherScope(Object key) {
        if (JUNIT_TEST.get() != key || ((Deferred) key).runner != Thread.currentThread()) {
            throw new IllegalStateException("Close JUnit scopes on their opening thread in reverse order");
        }
    }

    /**
     * JUnit 4 can construct the first instance after firing the method-start event.
     *
     * @param method
     *            current deferred method
     *
     * @return the enclosing class if its static initializer is still running
     */
    private static Deferred initializationScope(Deferred method) {
        if (method.session == null && method.className == null && method.previous instanceof Deferred) {
            Deferred parent = (Deferred) method.previous;
            if (parent.className != null && StackWalker.getInstance()
                    .walk(frames -> frames.anyMatch(frame -> "<clinit>".equals(frame.getMethodName())
                            && parent.className.equals(frame.getClassName())))) {
                return parent;
            }
        }
        return method;
    }

    /** Acquire ownership only on actual JMockit API use, before changing any mock state. */
    @SuppressWarnings("ReferenceEquality")
    public static synchronized void activateDeferredTest() {
        Object key = JUNIT_TEST.get();
        if (!(key instanceof Deferred)) {
            return;
        }
        Deferred deferred = initializationScope((Deferred) key);
        if (deferred.runner == null) {
            throw new IllegalStateException("JUnit test has already finished");
        }
        if (deferred.session != null) {
            checkAccess();
            return;
        }
        TestSession session = new TestSession(deferred.runner);
        session.junitKey = deferred;
        if (!session.isOwner() && !session.isTimeoutWorker()) {
            throw new IllegalStateException("Only the JUnit test thread or its timeout worker can start mocking");
        }
        if (current != null) {
            Deferred parent = deferred.previous instanceof Deferred ? (Deferred) deferred.previous : null;
            // A launcher may enclose an inactive runner class boundary for the same fixture.
            while (parent != null && parent.className != null && parent.session == null
                    && parent.runner == deferred.runner && parent.previous instanceof Deferred) {
                parent = (Deferred) parent.previous;
            }
            if (parent == null || parent.className == null || parent.session != current
                    || parent.runner != deferred.runner) {
                checkAccess();
                throw new IllegalStateException("Cannot start reflective mocking inside another JMockit test");
            }
        }
        session.deferredPoint = new SavePoint();
        deferred.session = session;
        current = session;
        TestRun.prepareForNextTest();
    }

    /**
     * Detach the inherited key before cleanup, including from workers that outlive their test.
     *
     * @return the session to verify and close if mocking began
     */
    @Nullable
    public static synchronized TestSession finishDeferredTest() {
        Object key = JUNIT_TEST.get();
        if (!(key instanceof Deferred)) {
            return null;
        }
        Deferred deferred = (Deferred) key;
        TestSession session = deferred.session;
        if (session != null) {
            session.junitKey = null;
        }
        if (deferred.previous == null) {
            JUNIT_TEST.remove();
        } else {
            JUNIT_TEST.set(deferred.previous);
        }
        deferred.previous = null;
        deferred.runner = null;
        deferred.session = null;
        return session;
    }

    /**
     * Gets the snapshot for a dynamically activated session.
     *
     * @return the state to restore after verification
     */
    public SavePoint deferredPoint() {
        return deferredPoint;
    }

    /**
     * Start the scope shared by a JUnit test and its timeout worker.
     *
     * @return the test session
     */
    public static synchronized TestSession enterJUnitTest() {
        TestSession session = enter();
        session.previousKey = JUNIT_TEST.get();
        session.junitKey = new Object();
        JUNIT_TEST.set(session.junitKey);
        return session;
    }

    /**
     * A timeout worker borrows the notifier's session without pushing a new one. The notifier must be able to close its
     * session even when a timed-out worker is still unwinding.
     *
     * @return the new session to close, or null when borrowing the notifier's session
     */
    @Nullable
    public static synchronized TestSession enterJUnit4Method() {
        if (current != null && current.isTimeoutWorker()) {
            return null;
        }
        return enter();
    }

    /**
     * Checks if is timeout worker.
     *
     * @return true, if successful
     */
    @SuppressWarnings("ReferenceEquality")
    private boolean isTimeoutWorker() {
        if (junitKey == null || JUNIT_TEST.get() != junitKey || isOwner()) {
            return false;
        }
        // Ordinary child threads inherit the key too. Only JUnit's statement runs on behalf of the runner.
        return StackWalker.getInstance().walk(frames -> frames.anyMatch(frame -> isTimeoutFrame(frame.getClassName())));
    }

    /**
     * Is timeout frame.
     *
     * @param name
     *            the name
     *
     * @return true, if successful
     */
    private static boolean isTimeoutFrame(String name) {
        return name.startsWith("org.junit.internal.runners.statements.FailOnTimeout$")
                || name.equals("org.junit.jupiter.api.timeout.PreemptiveTimeoutUtils")
                || name.equals("org.junit.jupiter.api.AssertTimeoutPreemptively")
                || name.equals("org.junit.jupiter.engine.extension.SeparateThreadTimeoutInvocation");
    }

    /**
     * TestNG can schedule several invocations of one test on a pool. Bound the wait for a busy worker.
     *
     * @return the test session
     */
    public static synchronized TestSession enterTestNG() {
        long remaining = TimeUnit.SECONDS.toNanos(5);
        long deadline = System.nanoTime() + remaining;
        while (current != null && !current.isOwner() && remaining > 0) {
            try {
                TimeUnit.NANOSECONDS.timedWait(TestSession.class, remaining);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted waiting for JMockit test execution", e);
            }
            remaining = deadline - System.nanoTime();
        }
        return enter();
    }

    /**
     * Check access.
     */
    public static synchronized void checkAccess() {
        if (current != null && !current.isOwner() && !current.isTimeoutWorker()) {
            throw new IllegalStateException("JMockit test already active on " + current.owner.getName()
                    + ". Run tests sequentially or use separate JVMs.");
        }
    }

    /**
     * Checks if is owner.
     *
     * @return true, if successful
     */
    @SuppressWarnings("ReferenceEquality")
    public boolean isOwner() {
        return owner == Thread.currentThread();
    }

    @Override
    public void close() {
        synchronized (TestSession.class) {
            if (current != this) {
                throw new IllegalStateException("JMockit test sessions closed out of order");
            }
            if (junitKey != null) {
                if (previousKey == null) {
                    JUNIT_TEST.remove();
                } else {
                    JUNIT_TEST.set(previousKey);
                }
            }
            current = parent;
            TestSession.class.notifyAll();
        }
    }
}
