/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.loops;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import integration.tests.CoverageTest;

/**
 * The Class WhileStatementsTest.
 */
class WhileStatementsTest extends CoverageTest {
    /** The tested. */
    WhileStatements tested;

    /**
     * Instantiates a new while statements test.
     */
    WhileStatementsTest() {
    }

    /**
     * While block in separate lines.
     */
    @Test
    void whileBlockInSeparateLines() {
        tested.whileBlockInSeparateLines();

        assertLines(29, 34, 4);
        assertLine(29, 1, 1, 1);
        assertLine(31, 1, 1, 6);
        assertLine(32, 1, 1, 5);
        assertLine(34, 1, 1, 1);
    }

    /**
     * While block in single line.
     */
    @Test
    void whileBlockInSingleLine() {
        tested.whileBlockInSingleLine(0);
        tested.whileBlockInSingleLine(1);
        tested.whileBlockInSingleLine(2);

        assertLines(43, 46, 2);
        assertLine(44, 2, 2, 6);
        assertLine(46, 1, 1, 3);
    }

    /**
     * While with if else.
     */
    @Test
    void whileWithIfElse() {
        tested.whileWithIfElse(0);
        tested.whileWithIfElse(1);
        tested.whileWithIfElse(2);

        assertLines(208, 227, 5);
    }

    /**
     * While with continue.
     */
    @Test
    void whileWithContinue() {
        tested.whileWithContinue(0);
        tested.whileWithContinue(1);
        tested.whileWithContinue(2);

        assertLines(57, 66, 6);
        assertLine(57, 1, 1, 6);
        assertLine(58, 1, 1, 3);
        assertLine(59, 1, 1, 2);
        assertLine(60, 1, 1, 2);
        assertLine(63, 1, 1, 1);
        assertLine(66, 1, 1, 3);
    }

    /**
     * While with break.
     */
    @Test
    void whileWithBreak() {
        tested.whileWithBreak(0);
        tested.whileWithBreak(1);
        tested.whileWithBreak(2);

        assertLines(78, 86, 5);
        assertLine(78, 2, 2, 4);
        assertLine(79, 1, 1, 3);
        assertLine(80, 1, 1, 2);
        assertLine(83, 1, 1, 1);
        assertLine(86, 1, 1, 3);
    }

    /**
     * Nested while.
     */
    @Test
    void nestedWhile() {
        tested.nestedWhile(0, 2);
        tested.nestedWhile(1, 1);

        assertLines(98, 105, 4);
        assertLine(98, 2, 2, 3);
        assertLine(99, 1, 1, 1);
        assertLine(100, 1, 0, 0);
        assertLine(103, 1, 1, 1);
        assertLine(105, 1, 1, 2);
        tested.nestedWhile(0, 1);
        assertLine(100, 1, 1, 1);
    }

    /**
     * Do while in separate lines.
     */
    @Test
    void doWhileInSeparateLines() {
        tested.doWhileInSeparateLines();

        assertLines(111, 116, 4);
        assertLine(111, 1, 1, 1);
        assertLine(114, 1, 1, 3);
        assertLine(115, 2, 2, 3);
        assertLine(116, 1, 1, 1);
    }

    /**
     * Both kinds of while combined.
     */
    @Test
    void bothKindsOfWhileCombined() {
        tested.bothKindsOfWhileCombined(0, 0);
        tested.bothKindsOfWhileCombined(0, 2);
        tested.bothKindsOfWhileCombined(1, 1);

        assertLines(129, 137, 4);
        assertLine(129, 1, 1, 5);
        assertLine(132, 2, 2, 5);
        assertLine(135, 1, 1, 4);
        assertLine(137, 2, 2, 4);
    }

    /**
     * While true ending with an if.
     */
    @Test
    void whileTrueEndingWithAnIf() {
        tested.whileTrueEndingWithAnIf(0);

        // TODO: assertions
    }

    /**
     * While true starting with an if.
     */
    @Test
    void whileTrueStartingWithAnIf() {
        tested.whileTrueStartingWithAnIf(0);

        // TODO: assertions
    }

    /**
     * While true without exit condition.
     */
    @Test
    void whileTrueWithoutExitCondition() {
        Assertions.assertThrows(IllegalStateException.class, () -> {
            tested.whileTrueWithoutExitCondition();
        });
    }

    /**
     * While true containing try finally.
     */
    @Test
    public void whileTrueContainingTryFinally() {
        Assertions.assertThrows(IllegalStateException.class, () -> {
            tested.whileTrueContainingTryFinally();
        });
    }
}
