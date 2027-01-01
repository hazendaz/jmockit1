/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

/**
 * The Class SynchronizedBlocks.
 */
@SuppressWarnings("ReturnValueIgnored")
public final class SynchronizedBlocks {
    /** The lock. */
    private final Object LOCK;

    /**
     * Instantiates a new synchronized blocks.
     */
    public SynchronizedBlocks() {
        LOCK = new Object();
    }

    /**
     * Do in synchronized block.
     */
    public void doInSynchronizedBlock() {
        synchronized (LOCK) {
            // Do something.
            LOCK.toString();
        }
    }

    /**
     * Do in synchronized block with parameter.
     *
     * @param b
     *            the b
     */
    public void doInSynchronizedBlockWithParameter(boolean b) {
        synchronized (LOCK) {
            if (!b) {
                throw new RuntimeException();
            }
        }
    }
}
