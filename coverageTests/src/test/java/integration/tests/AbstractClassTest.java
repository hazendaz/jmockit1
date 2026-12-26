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
 * The Class AbstractClassTest.
 */
class AbstractClassTest extends CoverageTest {
    /** The tested. */
    AbstractClassWithNoExecutableLines tested;

    /**
     * Instantiates a new abstract class test.
     */
    AbstractClassTest() {
    }

    /**
     * Set up.
     */
    @BeforeEach
    void setUp() {
        tested = new AbstractClassWithNoExecutableLines() {
            @Override
            void doSomething(String s, boolean b) {
            }

            @Override
            int returnValue() {
                return 0;
            }
        };
    }

    /**
     * Use abstract class.
     */
    @Test
    void useAbstractClass() {
        tested.doSomething("test", true);
        tested.returnValue();

        assertEquals(2, fileData.lineCoverageInfo.getExecutableLineCount());
        assertLines(19, 20, 2);
        assertEquals(100, fileData.lineCoverageInfo.getCoveragePercentage());
    }
}
