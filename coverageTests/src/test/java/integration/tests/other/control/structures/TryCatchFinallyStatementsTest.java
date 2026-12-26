/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

import org.junit.jupiter.api.Test;

import integration.tests.CoverageTest;

/**
 * The Class TryCatchFinallyStatementsTest.
 */
class TryCatchFinallyStatementsTest extends CoverageTest {
    /** The tested. */
    TryCatchFinallyStatements tested;

    /**
     * Instantiates a new try catch finally statements test.
     */
    TryCatchFinallyStatementsTest() {
    }

    /**
     * Try catch.
     */
    @Test
    void tryCatch() {
        tested.tryCatch();
    }

    /**
     * Try catch which throws and catches exception.
     */
    @Test
    void tryCatchWhichThrowsAndCatchesException() {
        tested.tryCatchWhichThrowsAndCatchesException();
    }
}
