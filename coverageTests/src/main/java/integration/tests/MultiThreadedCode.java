/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

/**
 * The Class MultiThreadedCode.
 */
public final class MultiThreadedCode {

    /**
     * Instantiates a new multi threaded code.
     */
    private MultiThreadedCode() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Non blocking operation.
     *
     * @return the thread
     */
    public static Thread nonBlockingOperation() {
        Thread worker = new Thread(() -> new Object() // NPE only happened with this line break
        {
        });

        worker.start();
        return worker;
    }
}
