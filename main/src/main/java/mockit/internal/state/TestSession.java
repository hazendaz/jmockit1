/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.concurrent.TimeUnit;

/** Class definitions are shared by all runners. Only runner callbacks acquire ownership, never replay workers. */
public final class TestSession implements AutoCloseable {
    // Propagate only an opaque key, so long-lived application threads cannot retain a runner or its session.
    /** The junit test. */
    private static final InheritableThreadLocal<Object> JUNIT_TEST = new InheritableThreadLocal<>();
    /** The current. */
    private static TestSession current;

    /** The owner. */
    private final Thread owner = Thread.currentThread();
    /** The parent. */
    private final TestSession parent;
    /** The junit key. */
    private Object junitKey;
    /** The previous key. */
    private Object previousKey;

    /**
     * Instantiates a new test session.
     */
    private TestSession() {
        parent = current;
    }

    /**
     * Enter.
     *
     * @return the test session
     */
    public static synchronized TestSession enter() {
        checkAccess();
        current = new TestSession();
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
