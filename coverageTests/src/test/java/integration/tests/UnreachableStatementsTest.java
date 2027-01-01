/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * The Class UnreachableStatementsTest.
 */
@TestMethodOrder(MethodOrderer.MethodName.class)
class UnreachableStatementsTest extends CoverageTest {
    /** The tested. */
    UnreachableStatements tested;

    /**
     * Instantiates a new unreachable statements test.
     */
    UnreachableStatementsTest() {
    }

    /**
     * Static class initializer should have no branches.
     */
    @Test
    void staticClassInitializerShouldHaveNoBranches() {
        assertLine(8, 0, 0, 0); // one execution for each test (the constructor), plus one for the static initializer
    }

    /**
     * Non branching method with unreachable lines.
     */
    @Test
    void nonBranchingMethodWithUnreachableLines() {
        try {
            tested.nonBranchingMethodWithUnreachableLines();
        } catch (AssertionError ignore) {
            // Expected on this path.
        }

        assertLines(23, 26, 2);
        assertLine(23, 1, 1, 1);
        assertLine(24, 1, 1, 1);
        assertLine(25, 1, 0, 0);
        assertLine(26, 1, 0, 0);
    }

    /**
     * Branching method with unreachable lines avoid assertion.
     */
    @Test
    void branchingMethodWithUnreachableLines_avoidAssertion() {
        tested.branchingMethodWithUnreachableLines(0);

        assertLines(35, 41, 3);
        assertLine(35, 3, 2, 1);
        assertLine(36, 1, 0, 0);
        assertLine(37, 1, 0, 0);
        assertLine(40, 1, 1, 1);
        assertLine(41, 1, 1, 1);
    }

    /**
     * Branching method with unreachable lines hit and fail assertion.
     */
    @Test
    void branchingMethodWithUnreachableLines_hitAndFailAssertion() {
        try {
            tested.branchingMethodWithUnreachableLines(1);
        } catch (AssertionError ignore) {
            // Expected on this path.
        }

        // Accounts for executions from previous test.
        assertLines(35, 41, 4);
        assertLine(35, 3, 3, 2);
        assertLine(36, 1, 1, 1);
        assertLine(37, 1, 0, 0);
    }
}
