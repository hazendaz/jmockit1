/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The Class AnEnumTest.
 */
class AnEnumTest extends CoverageTest {
    /** The tested. */
    AnEnum tested;

    /**
     * Instantiates a new an enum test.
     */
    AnEnumTest() {
    }

    /**
     * Use an enum.
     */
    @Test
    void useAnEnum() {
        tested = AnEnum.ONE_VALUE;

        assertEquals(100, fileData.lineCoverageInfo.getCoveragePercentage());
    }
}
