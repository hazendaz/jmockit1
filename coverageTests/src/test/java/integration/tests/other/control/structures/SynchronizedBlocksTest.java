/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class SynchronizedBlocksTest.
 */
class SynchronizedBlocksTest {
    /** The tested. */
    private final SynchronizedBlocks tested = new SynchronizedBlocks();

    /**
     * Instantiates a new synchronized blocks test.
     */
    SynchronizedBlocksTest() {
    }

    /**
     * Do in synchronized block.
     */
    @Test
    void doInSynchronizedBlock() {
        tested.doInSynchronizedBlock();
    }

    /**
     * Do in synchronized block with true.
     */
    @Test
    void doInSynchronizedBlockWithTrue() {
        tested.doInSynchronizedBlockWithParameter(true);
    }

    /**
     * Do in synchronized block with false.
     */
    @Test
    void doInSynchronizedBlockWithFalse() {
        Assertions.assertThrows(RuntimeException.class, () -> {
            tested.doInSynchronizedBlockWithParameter(false);
        });
    }
}
