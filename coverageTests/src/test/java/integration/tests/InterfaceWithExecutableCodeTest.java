/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class InterfaceWithExecutableCodeTest.
 */
class InterfaceWithExecutableCodeTest extends CoverageTest {
    /** The tested. */
    InterfaceWithExecutableCode tested;

    /**
     * Instantiates a new interface with executable code test.
     */
    InterfaceWithExecutableCodeTest() {
    }

    /**
     * Exercise executable line in interface.
     */
    @Test
    void exerciseExecutableLineInInterface() {
        assertTrue(InterfaceWithExecutableCode.N > 0);

        assertLines(16, 16, 1);
        assertLine(16, 1, 1, 1);
    }
}
