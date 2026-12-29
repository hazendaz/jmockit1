/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Bound worker waits and report failures on the test thread.
 *
 * @param <T>
 *            the t
 */
final class TestWorker<T> {
    /** The task. */
    private final FutureTask<T> task;

    /**
     * Instantiates a new test worker.
     *
     * @param action
     *            the action
     */
    TestWorker(Callable<T> action) {
        task = new FutureTask<>(action);
        Thread thread = new Thread(task, "JMockit test worker");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * On worker.
     *
     * @param <T>
     *            the t
     * @param action
     *            the action
     *
     * @return the t
     */
    static <T> T onWorker(Callable<T> action) {
        return new TestWorker<>(action).await();
    }

    /**
     * Await.
     *
     * @return the t
     */
    T await() {
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new AssertionError("Worker failed", e.getCause());
        } catch (InterruptedException e) {
            task.cancel(true);
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted waiting for worker", e);
        } catch (TimeoutException e) {
            AssertionError timeout = timedOut(e);
            task.cancel(true);
            throw timeout;
        }
    }

    /**
     * Await signal.
     *
     * @param signal
     *            the signal
     *
     * @throws InterruptedException
     *             the interrupted exception
     */
    static void awaitSignal(CountDownLatch signal) throws InterruptedException {
        if (!signal.await(10, TimeUnit.SECONDS)) {
            throw timedOut(new TimeoutException("Missing worker signal"));
        }
    }

    /**
     * Timed out.
     *
     * @param cause
     *            the cause
     *
     * @return the assertion error
     */
    private static AssertionError timedOut(TimeoutException cause) {
        StringBuilder dump = new StringBuilder("Worker timed out");
        Thread.getAllStackTraces().forEach((owner, frames) -> {
            dump.append('\n').append(owner);
            for (StackTraceElement frame : frames) {
                dump.append("\n    at ").append(frame);
            }
        });
        return new AssertionError(dump.toString(), cause);
    }
}
