/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The Class AnInterfaceTest.
 */
class AnInterfaceTest extends CoverageTest {
    /** The tested. */
    AnInterface tested;

    /**
     * Instantiates a new an interface test.
     */
    AnInterfaceTest() {
    }

    /**
     * Set up.
     */
    @BeforeEach
    void setUp() {
        tested = new AnInterface() {
            @Override
            public void doSomething(String s, boolean b) {
            }

            @Override
            public int returnValue() {
                return 0;
            }
        };
    }

    /**
     * Use an interface.
     */
    @Test
    void useAnInterface() {
        tested.doSomething("test", true);

        assertEquals(0, fileData.lineCoverageInfo.getExecutableLineCount());
        assertEquals(-1, fileData.lineCoverageInfo.getCoveragePercentage());
        assertEquals(0, fileData.lineCoverageInfo.getTotalItems());
        assertEquals(0, fileData.lineCoverageInfo.getCoveredItems());
    }
}
