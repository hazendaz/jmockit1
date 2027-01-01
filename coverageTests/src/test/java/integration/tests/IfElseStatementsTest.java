/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class IfElseStatementsTest.
 */
class IfElseStatementsTest extends CoverageTest {
    /** The tested. */
    IfElseStatements tested;

    /**
     * Instantiates a new if else statements test.
     */
    IfElseStatementsTest() {
    }

    /**
     * Simple if.
     */
    @Test
    void simpleIf() {
        tested.simpleIf(true);
        tested.simpleIf(false);

        assertLines(21, 25, 4);
        assertLine(21, 3, 3, 2);
        assertLine(22, 1, 1, 1);
        assertLine(25, 1, 1, 2);

        assertBranchingPoints(21, 2, 2);
        assertBranchingPoints(22, 0, 0);
    }

    /**
     * If and else.
     */
    @Test
    void ifAndElse() {
        tested.ifAndElse(true);
        tested.ifAndElse(false);
    }

    /**
     * Single line if.
     */
    @Test
    void singleLineIf() {
        tested.singleLineIf(true);
        tested.singleLineIf(false);

        assertLines(48, 51, 2);
        assertLine(49, 3, 3, 2);
        assertLine(51, 1, 1, 2);
    }

    /**
     * Single line if and else.
     */
    @Test
    void singleLineIfAndElse() {
        tested.singleLineIfAndElse(true);
        tested.singleLineIfAndElse(false);

        assertLines(60, 63, 2);
        assertLine(61, 3, 3, 2, 1, 1);
        assertLine(63, 1, 1, 2);
    }

    /**
     * Check partial coverage after the else branch, then full coverage after the if branch.
     */
    @Test
    void singleLineIfAndElseBeforeAndAfterBothBranchesRun() {
        tested.anotherSingleLineIfAndElse(false);

        assertLines(253, 253, 1);
        assertLine(253, 3, 2, 1, 0, 1);
        assertEquals(1, tested.anotherSingleLineIfAndElse(true));
        assertLine(253, 3, 3, 2, 1, 1);
    }

    /**
     * Single line if and else where else is executed more times.
     */
    @Test
    void singleLineIfAndElseWhereElseIsExecutedMoreTimes() {
        tested.yetAnotherSingleLineIfAndElse(false);
        tested.yetAnotherSingleLineIfAndElse(true);
        tested.yetAnotherSingleLineIfAndElse(false);

        assertLines(267, 267, 1);
        assertLine(267, 3, 3, 3, 1, 2);
    }

    /**
     * If with boolean and operator.
     */
    @Test
    void ifWithBooleanAndOperator() {
        tested.ifWithBooleanAndOperator(true, false);
        tested.ifWithBooleanAndOperator(false, true);

        assertLines(280, 283, 2);
        assertLine(280, 5, 4, 2, 1);
        assertLine(281, 1, 0, 0);
        assertLine(283, 1, 1, 2);
        tested.ifWithBooleanAndOperator(true, true);
        assertLine(281, 1, 1, 1);
    }

    /**
     * Another if with boolean and operator.
     */
    @Test
    void anotherIfWithBooleanAndOperator() {
        tested.anotherIfWithBooleanAndOperator(true, true);
        tested.anotherIfWithBooleanAndOperator(true, false);
        assertBranchingPoints(308, 4, 3);
        tested.anotherIfWithBooleanAndOperator(false, true);

        assertLines(308, 311, 3);
        // JaCoCo can split the condition into extra segments. The four short-circuit edges stay the same.
        assertBranchingPoints(308, 4, 4);
        assertLine(309, 1, 1, 1);
        assertLine(311, 1, 1, 3);
    }

    /**
     * If with boolean or operator.
     */
    @Test
    void ifWithBooleanOrOperator() {
        tested.ifWithBooleanOrOperator(false, false);
        tested.ifWithBooleanOrOperator(true, true);

        assertLines(294, 297, 3);
        assertLine(294, 5, 4, 2, 1);
        assertLine(295, 1, 1, 1);
        assertLine(297, 1, 1, 2);
        tested.ifWithBooleanOrOperator(false, true);
        assertLine(295, 1, 1, 2);
    }

    /**
     * Method with four different paths and simple lines exercise two opposite paths.
     */
    @Test
    void methodWithFourDifferentPathsAndSimpleLines_exerciseTwoOppositePaths() {
        tested.methodWithFourDifferentPathsAndSimpleLines(true, 0);
        tested.methodWithFourDifferentPathsAndSimpleLines(false, 1);

        // TODO: assertions
    }

    /**
     * Method with four different paths and segmented lines exercise two opposite paths.
     */
    @Test
    void methodWithFourDifferentPathsAndSegmentedLines_exerciseTwoOppositePaths() {
        tested.methodWithFourDifferentPathsAndSegmentedLines(false, -1);
        tested.methodWithFourDifferentPathsAndSegmentedLines(true, 1);

        // TODO: assertions
    }

    /**
     * If else with complex boolean condition.
     */
    @Test
    void ifElseWithComplexBooleanCondition() {
        assertTrue(tested.ifElseWithComplexBooleanCondition(true, false));
        assertTrue(tested.ifElseWithComplexBooleanCondition(false, true));
        assertFalse(tested.ifElseWithComplexBooleanCondition(false, false));

        // TODO: assertions
    }

    /**
     * Return input.
     */
    @Test
    void returnInput() {
        assertEquals(2, tested.returnInput(1, true, false, false));
        assertEquals(2, tested.returnInput(2, false, false, false));
        assertEquals(2, tested.returnInput(3, false, true, false));
        assertEquals(4, tested.returnInput(4, false, false, true));
        assertEquals(5, tested.returnInput(5, true, true, false));
        assertEquals(5, tested.returnInput(6, false, true, true));
        assertEquals(7, tested.returnInput(7, true, true, true));
        assertEquals(9, tested.returnInput(8, true, false, true));
    }

    /**
     * Nested if.
     */
    @Test
    void nestedIf() {
        assertEquals(1, tested.nestedIf(false, false));
        assertEquals(1, tested.nestedIf(true, false));
        assertEquals(2, tested.nestedIf(true, true));

        // TODO: assertions
    }

    /**
     * If else with nested if.
     */
    @Test
    void ifElseWithNestedIf() {
        assertEquals(1, tested.ifElseWithNestedIf(true, false));
        assertEquals(2, tested.ifElseWithNestedIf(true, true));
        assertEquals(3, tested.ifElseWithNestedIf(false, false));

        // TODO: assertions
    }

    /**
     * Nested if else.
     */
    @Test
    void nestedIfElse() {
        assertEquals(1, tested.nestedIfElse(false, false));
        assertEquals(2, tested.nestedIfElse(true, true));
        assertEquals(3, tested.nestedIfElse(true, false));
        assertEquals(4, tested.nestedIfElse(false, true));

        // TODO: assertions
    }

    /**
     * Infeasible paths.
     */
    @Test
    void infeasiblePaths() {
        tested.infeasiblePaths(true);
        tested.infeasiblePaths(false);

        // TODO: assertions
    }

    /**
     * If spanning multiple lines.
     */
    @Test
    void ifSpanningMultipleLines() {
        tested.ifSpanningMultipleLines(true, 0);
        tested.ifSpanningMultipleLines(false, -1);
        tested.ifSpanningMultipleLines(false, 1);

        assertLines(323, 330, 3);
        assertLine(323, 5, 5, 3);
        assertLine(327, 1, 1, 2);
        assertLine(330, 1, 1, 3);
    }

    /**
     * Class loader depends on non empty input.
     */
    @Test
    void classLoaderDependsOnNonEmptyInput() {
        assertNull(tested.methodToBeCalledFromCustomRunnerTest(""));
        assertSame(getClass().getClassLoader(), tested.methodToBeCalledFromCustomRunnerTest("value"));
    }
}
