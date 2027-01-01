/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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

    /**
     * Finally can preserve or override return.
     */
    @Test
    void finallyCanPreserveOrOverrideReturn() {
        assertEquals(1, tested.regularTryFinally(true));
        assertEquals(0, tested.regularTryFinally(false));
        assertFalse(tested.finallyBlockWhichCannotCompleteNormally(true));
        assertFalse(tested.finallyBlockWhichCannotCompleteNormally(false));
        tested.finallyBlockContainingIfWithBodyInSameLine();
    }
}
