/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.loops;

import static java.util.Arrays.asList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import integration.tests.CoverageTest;

/**
 * The Class ForStatementsTest.
 */
class ForStatementsTest extends CoverageTest {
    /** The tested. */
    ForStatements tested;

    /**
     * Instantiates a new for statements test.
     */
    ForStatementsTest() {
    }

    /**
     * For in separate lines.
     */
    @Test
    void forInSeparateLines() {
        tested.forInSeparateLines();
        tested.forInSeparateLines();

        assertLines(26, 29, 3);
        assertLine(26, 2, 2, 6); // TODO: should have 3 segments
        assertLine(27, 1, 1, 4);
        assertLine(29, 1, 1, 2);
    }

    /**
     * For in single line.
     */
    @Test
    void forInSingleLine() {
        tested.forInSingleLine(1);
        tested.forInSingleLine(2);

        assertLines(38, 41, 2);
        assertLine(39, 2, 2, 3); // TODO: should have 5 segments
        assertLine(41, 1, 1, 2);
    }

    /**
     * For each array element.
     */
    @Test
    void forEachArrayElement() {
        int sum = tested.forEachArrayElement(1, 2, 3);
        assertEquals(6, sum);

        assertLines(52, 58, 4);
        assertLine(52, 1, 1, 1);
        assertLine(54, 2, 2, 4);
        assertLine(55, 1, 1, 3);
        assertLine(58, 1, 1, 1);
    }

    /**
     * For each collection element.
     */
    @Test
    void forEachCollectionElement() {
        String result = tested.forEachCollectionElement(asList("a", "b", "c"));
        assertEquals("abc", result);

        assertLines(70, 76, 5);
        assertLine(70, 1, 1, 1);
        assertLine(72, 2, 2, 1);
        assertLine(73, 1, 1, 3);
        assertLine(76, 1, 1, 1);
    }

    /**
     * For using iterator.
     */
    @Test
    void forUsingIterator() {
        List<? extends Number> numbers = new ArrayList<Number>(asList(1, 0L, 2.0));
        tested.forUsingIterator(numbers);

        assertLines(86, 93, 6);
        assertLine(86, 2, 2, 1);
        assertLine(87, 1, 1, 3);
        assertLine(89, 3, 3, 3);
        assertLine(90, 1, 1, 1);
        assertLine(93, 1, 1, 1);
    }

    /**
     * For with nested if which returns.
     */
    @Test
    void forWithNestedIfWhichReturns() {
        assertTrue(tested.forWithNestedIfWhichReturns(2, 1, 2, 3));
        assertFalse(tested.forWithNestedIfWhichReturns(4, 1, 2, 3));

        assertBranchingPoints(144, 2, 2);
        assertLine(145, 1, 1, 1);
        assertLine(149, 1, 1, 1);
    }

    /**
     * Break skips increment and continue performs it.
     */
    @Test
    void breakSkipsIncrementAndContinuePerformsIt() {
        assertEquals(-1, tested.forWithBreakAndContinue(-1));
        assertEquals(4, tested.forWithBreakAndContinue(0));
        assertEquals(2, tested.forWithBreakAndContinue(2));
    }

    /**
     * Nested loop skips inner body for non positive bounds.
     */
    @Test
    void nestedLoopSkipsInnerBodyForNonPositiveBounds() {
        List<Integer> bounds = asList(0, -1);
        tested.nestedFor(bounds);
        assertEquals(asList(0, -1), bounds);
        assertEquals(0, fileData.lineCoverageInfo.getExecutionCount(127));
        assertEquals(2, fileData.lineCoverageInfo.getExecutionCount(126));
    }
}
