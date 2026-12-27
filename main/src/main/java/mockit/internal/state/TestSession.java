/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import java.util.concurrent.TimeUnit;

/** Class definitions are shared by all runners. Only runner callbacks acquire ownership, never replay workers. */
public final class TestSession implements AutoCloseable {
    private static TestSession current;

    private final Thread owner = Thread.currentThread();
    private final TestSession parent;

    private TestSession() {
        parent = current;
    }

    public static synchronized TestSession enter() {
        checkAccess();
        current = new TestSession();
        return current;
    }

    /** TestNG can schedule several invocations of one test on a pool. Bound the wait for a busy worker. */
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

    public static synchronized void checkAccess() {
        if (current != null && !current.isOwner()) {
            throw new IllegalStateException("JMockit test already active on " + current.owner.getName()
                    + ". Run tests sequentially or use separate JVMs.");
        }
    }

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
            current = parent;
            TestSession.class.notifyAll();
        }
    }
}
