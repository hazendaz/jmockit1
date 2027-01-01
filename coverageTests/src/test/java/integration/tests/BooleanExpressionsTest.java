/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * The Class BooleanExpressionsTest.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
class BooleanExpressionsTest extends CoverageTest {
    /** The tested. */
    BooleanExpressions tested;

    /**
     * Instantiates a new boolean expressions test.
     */
    BooleanExpressionsTest() {
    }

    /**
     * Eval buggy combination.
     */
    @Test
    void evalBuggyCombination() {
        // Only this combination will fail if the third condition in eval1 is changed to "z < 0",
        // which demonstrates that a more sophisticated metric than branch coverage is needed.
        assertTrue(tested.eval1(true, false, 1));
        assertFalse(tested.eval1(false, true, 1));

        // assertLine(12, 3, 3, 1, 1, 1);
    }

    /**
     * Eval only some combinations.
     */
    @Test // includes executions from the previous test
    void evalOnlySomeCombinations() {
        assertTrue(tested.eval1(true, true, 0));
        assertFalse(tested.eval1(true, false, 0));

        // assertLine(12, 3, 3, 3, 3, 2);
    }

    /**
     * Eval all combinations.
     */
    @Test
    void evalAllCombinations() {
        assertTrue(tested.eval2(true, true, 0));
        assertTrue(tested.eval2(true, false, 1));
        assertFalse(tested.eval2(true, false, 0));
        assertFalse(tested.eval2(false, true, 0));

        // assertLine(23, 3, 3, 4, 3, 2);
    }

    /**
     * Eval all paths.
     */
    @Test
    void evalAllPaths() {
        assertFalse(tested.eval3(false, true, false));
        assertTrue(tested.eval3(true, true, false));
        assertTrue(tested.eval3(true, false, true));
        assertFalse(tested.eval3(true, false, false));

        // assertLine(28, 3, 3, 4, 3, 2);
    }

    /**
     * Evaluate all combinations of the negated middle operand and its alternatives.
     */
    @Test
    void evalWithNegatedMiddleOperand() {
        assertFalse(tested.eval4(false, true, false));
        assertFalse(tested.eval4(false, false, false));
        assertFalse(tested.eval4(false, true, true));
        assertFalse(tested.eval4(false, false, true));
        assertTrue(tested.eval4(true, false, false));
        assertTrue(tested.eval4(true, false, true));
        assertTrue(tested.eval4(true, true, true));
        assertFalse(tested.eval4(true, true, false));
    }

    /**
     * Eval5.
     */
    @Test
    void eval5() {
        assertTrue(tested.eval5(true, false, true));
        assertFalse(tested.eval5(false, false, true));
        assertFalse(tested.eval5(false, true, true));
        assertTrue(tested.eval5(false, false, false));

        // assertLine(41, 1, 1, 1);
    }

    /**
     * Method with complex expression which calls another in same class.
     */
    @Test
    void methodWithComplexExpressionWhichCallsAnotherInSameClass() {
        assertTrue(BooleanExpressions.isSameTypeIgnoringAutoBoxing(String.class, String.class));
        assertFalse(BooleanExpressions.isSameTypeIgnoringAutoBoxing(String.class, Object.class));
        assertFalse(BooleanExpressions.isSameTypeIgnoringAutoBoxing(int.class, long.class));

        Class<?>[] primitives = { int.class, long.class, double.class, float.class, boolean.class };
        Class<?>[] wrappers = { Integer.class, Long.class, Double.class, Float.class, Boolean.class };
        for (int i = 0; i < primitives.length; i++) {
            Class<?> primitive = primitives[i];
            assertTrue(BooleanExpressions.isSameTypeIgnoringAutoBoxing(primitive, wrappers[i]));
            assertTrue(BooleanExpressions.isSameTypeIgnoringAutoBoxing(wrappers[i], primitive));
            assertFalse(BooleanExpressions.isSameTypeIgnoringAutoBoxing(primitive, String.class));
            assertFalse(BooleanExpressions.isSameTypeIgnoringAutoBoxing(String.class, primitive));
        }
    }

    /**
     * Complex condition distinguishes sum and fallback comparison.
     */
    @Test
    void complexConditionDistinguishesSumAndFallbackComparison() {
        assertTrue(tested.methodWithTooManyConditionsForPathAnalysis(1, 2, true));
        assertFalse(tested.methodWithTooManyConditionsForPathAnalysis(1, 2, false));
        assertFalse(tested.methodWithTooManyConditionsForPathAnalysis(2, 5, true));
        assertTrue(tested.methodWithTooManyConditionsForPathAnalysis(0, 6, false));
        assertTrue(tested.methodWithTooManyConditionsForPathAnalysis(0, 3, true));
        assertFalse(tested.methodWithTooManyConditionsForPathAnalysis(4, 5, false));
        assertTrue(tested.methodWithTooManyConditionsForPathAnalysis(-1, 0, false));
        assertFalse(tested.methodWithTooManyConditionsForPathAnalysis(0, -1, false));
    }

    /**
     * Negation through local variable matches direct negation.
     */
    @Test
    void negationThroughLocalVariableMatchesDirectNegation() {
        assertFalse(tested.returnsNegatedInput(true));
        assertTrue(tested.returnsNegatedInputFromLocalVariable(false));
        assertFalse(tested.returnsNegatedInputFromLocalVariable(true));
    }

    /**
     * Trivial method which returns boolean input.
     */
    @Test
    void trivialMethodWhichReturnsBooleanInput() {
        assertTrue(tested.simplyReturnsInput(true));
        assertFalse(tested.simplyReturnsInput(false));

        assertLine(148, 1, 1, 2);
    }

    /**
     * Method which returns negated boolean.
     */
    @Test
    void methodWhichReturnsNegatedBoolean() {
        assertTrue(tested.returnsNegatedInput(false));

        // assertLine(69, 1, 1, 1);
    }

    /**
     * Method with if else and trivial ternary operator.
     */
    @Test
    void methodWithIfElseAndTrivialTernaryOperator() {
        assertTrue(tested.returnsTrivialResultFromInputAfterIfElse(false, 1));
        assertFalse(tested.returnsTrivialResultFromInputAfterIfElse(true, 0));
    }

    /**
     * Method with trivial ternary operator and trivial if else.
     */
    @Test
    void methodWithTrivialTernaryOperatorAndTrivialIfElse() {
        assertTrue(tested.returnsResultPreviouslyComputedFromInput(false, 1));
        assertFalse(tested.returnsResultPreviouslyComputedFromInput(false, 0));
        assertTrue(tested.returnsResultPreviouslyComputedFromInput(true, 1));
        assertTrue(tested.returnsResultPreviouslyComputedFromInput(true, -1));

        assertLines(196, 206, 6);
        assertLine(196, 3, 3, 4, 2, 2);
        assertLine(199, 1, 1, 4, 3);
        assertLine(202, 1, 1, 1);
        assertLine(203, 1, 1, 1);
        assertLine(206, 1, 1, 4);
    }
}
