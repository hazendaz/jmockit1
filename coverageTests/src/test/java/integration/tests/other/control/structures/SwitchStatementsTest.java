/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import integration.tests.CoverageTest;

/**
 * The Class SwitchStatementsTest.
 */
class SwitchStatementsTest extends CoverageTest {
    /** The tested. */
    final SwitchStatements tested = new SwitchStatements();

    /**
     * Instantiates a new switch statements test.
     */
    SwitchStatementsTest() {
    }

    /**
     * Switch statement with sparse cases and default.
     */
    @Test
    void switchStatementWithSparseCasesAndDefault() {
        tested.switchStatementWithSparseCasesAndDefault('A');
        tested.switchStatementWithSparseCasesAndDefault('\0');

        assertLines(25, 40, 5);
        assertLine(25, 1, 1, 2);
        assertLine(27, 1, 1, 1);
        assertLine(28, 1, 1, 1);
        assertLine(36, 1, 1, 1);
        assertLine(38, 1, 0, 0);
        assertLine(40, 1, 1, 1);

        tested.switchStatementWithSparseCasesAndDefault('f');
        assertThrows(IllegalArgumentException.class, () -> tested.switchStatementWithSparseCasesAndDefault('x'));
        assertLine(38, 1, 1, 1);
    }

    /**
     * Switch statement with sparse cases and default on default case.
     */
    @Test
    void switchStatementWithSparseCasesAndDefaultOnDefaultCase() {
        tested.anotherSwitchStatementWithSparseCasesAndDefault('B');
        tested.anotherSwitchStatementWithSparseCasesAndDefault('x');

        // TODO: assertions
    }

    /**
     * Switch statement with compact cases and default.
     */
    @Test
    void switchStatementWithCompactCasesAndDefault() {
        tested.switchStatementWithCompactCasesAndDefault(1);
        tested.switchStatementWithCompactCasesAndDefault(2);
        assertThrows(IllegalArgumentException.class, () -> tested.switchStatementWithCompactCasesAndDefault(3));
        tested.switchStatementWithCompactCasesAndDefault(4);

        // TODO: assertions
    }

    /**
     * Switch statement with compact cases and default on default case.
     */
    @Test
    void switchStatementWithCompactCasesAndDefaultOnDefaultCase() {
        tested.anotherSwitchStatementWithCompactCasesAndDefault(1);
        tested.anotherSwitchStatementWithCompactCasesAndDefault(5);

        assertLines(89, 95, 4);
        assertLine(90, 1, 1, 2);
        assertLine(91, 1, 1, 1);
        assertLine(92, 1, 1, 1);
        assertLine(95, 1, 1, 2);
    }

    /**
     * Switch statement with sparse cases and no default.
     */
    @Test
    void switchStatementWithSparseCasesAndNoDefault() {
        tested.switchStatementWithSparseCasesAndNoDefault('f');
        tested.switchStatementWithSparseCasesAndNoDefault('b');

        assertLines(104, 112, 3);
        assertLine(104, 1, 1, 2);
        assertLine(106, 1, 0, 0);
        assertLine(107, 1, 0, 0);
        assertLine(109, 1, 1, 1);
        assertLine(110, 0, 0, 0);
        assertLine(112, 1, 1, 2);
        tested.switchStatementWithSparseCasesAndNoDefault('A');
        assertLine(106, 1, 1, 1);
    }

    /**
     * Switch statement with compact cases and no default.
     */
    @Test
    void switchStatementWithCompactCasesAndNoDefault() {
        tested.switchStatementWithCompactCasesAndNoDefault(0);
        tested.switchStatementWithCompactCasesAndNoDefault(4);
        tested.switchStatementWithCompactCasesAndNoDefault(5);

        assertLines(123, 133, 4);
        assertLine(123, 1, 1, 3);
        assertLine(126, 1, 1, 3);
        assertLine(127, 1, 0, 0);
        assertLine(128, 1, 0, 0);
        assertLine(129, 1, 1, 1);
        assertLine(133, 1, 1, 3);
        assertTrue(tested.switchStatementWithCompactCasesAndNoDefault(1));
        assertTrue(tested.switchStatementWithCompactCasesAndNoDefault(2));
        assertLine(133, 1, 1, 3);
    }

    /**
     * Switch statement with exit in all cases.
     */
    @Test
    void switchStatementWithExitInAllCases() {
        assertEquals('a', tested.switchStatementWithExitInAllCases(1));
        assertEquals('b', tested.switchStatementWithExitInAllCases(2));

        assertLines(145, 151, 3);
        assertLine(145, 1, 1, 2);
        assertLine(147, 1, 1, 1);
        assertLine(149, 1, 1, 1);
        assertLine(151, 1, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> tested.switchStatementWithExitInAllCases(0));
        assertLine(151, 1, 1, 1);
    }

    /**
     * Switch on string.
     */
    @Test
    void switchOnString() {
        tested.switchOnString("A", true);
        tested.switchOnString("M", false);

        assertLines(166, 170, 3);
        assertLine(166, 1, 1, 2);
        assertLine(170, 1, 1, 1);
        assertEquals(2, tested.switchOnString("M", true));
        assertLine(170, 1, 1, 2);
    }
}
