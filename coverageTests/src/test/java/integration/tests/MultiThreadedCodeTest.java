/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import org.junit.jupiter.api.Test;

/**
 * The Class MultiThreadedCodeTest.
 */
class MultiThreadedCodeTest extends CoverageTest {
    /** The tested. */
    final MultiThreadedCode tested = null;

    /**
     * Instantiates a new multi threaded code test.
     */
    MultiThreadedCodeTest() {
    }

    /**
     * Non blocking operation.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void nonBlockingOperation() throws Exception {
        Thread worker = MultiThreadedCode.nonBlockingOperation();
        worker.join();

        assertLines(26, 31, 4);
        assertLine(26, 1, 1, 1);
        assertLine(30, 1, 1, 1);
        assertLine(31, 1, 1, 1);
    }
}
