/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

/**
 * The Class SwitchStatements.
 */
public final class SwitchStatements {
    /**
     * Instantiates a new switch statements.
     */
    public SwitchStatements() {
    }

    /**
     * Switch statement with sparse cases and default.
     *
     * @param c
     *            the c
     */
    void switchStatementWithSparseCasesAndDefault(char c) {
        switch (c) {
            case 'A':
                System.gc();
                break;
            case 'f': {
                boolean unused = true;
                System.gc();
                System.runFinalization();
                break;
            }
            case '\0':
                return;
            default:
                throw new IllegalArgumentException();
        }
    }

    /**
     * Another switch statement with sparse cases and default.
     *
     * @param c
     *            the c
     */
    void anotherSwitchStatementWithSparseCasesAndDefault(char c) {
        switch (c) {
            case 'B':
                System.gc();
                break;
            default:
                System.runFinalization();
        }
    }

    /**
     * Switch statement with compact cases and default.
     *
     * @param i
     *            the i
     */
    void switchStatementWithCompactCasesAndDefault(int i) {
        switch (i) {
            case 1:
                System.gc();
                break;
            case 2: {
                boolean unused = true;
                System.gc();
                System.runFinalization();
                break;
            }
            case 4:
                return;
            default:
                throw new IllegalArgumentException();
        }
    }

    /**
     * Another switch statement with compact cases and default.
     *
     * @param i
     *            the i
     */
    void anotherSwitchStatementWithCompactCasesAndDefault(int i) {
        // @formatter:off
        switch (i) {
            case 1: System.gc(); break;
            default: System.runFinalization();
        }
        // @formatter:on
    }

    /**
     * Switch statement with sparse cases and no default.
     *
     * @param c
     *            the c
     */
    void switchStatementWithSparseCasesAndNoDefault(char c) {
        switch (c) {
            case 'A':
                System.gc();
                break;
            case 'f':
                System.runFinalization();
                break;
        }
    }

    /**
     * Switch statement with compact cases and no default.
     *
     * @param i
     *            the i
     *
     * @return true, if successful
     */
    boolean switchStatementWithCompactCasesAndNoDefault(int i) {
        boolean b = true;

        // @formatter:off
        switch (i) {
            case 1: System.gc(); return b;
            case 2: System.runFinalization(); return b;
            case 4: b = false;
        }
        // @formatter:on

        return b;
    }

    /**
     * Switch statement with exit in all cases.
     *
     * @param i
     *            the i
     *
     * @return the char
     */
    char switchStatementWithExitInAllCases(int i) {
        switch (i) {
            case 1:
                return 'a';
            case 2:
                return 'b';
            default:
                throw new IllegalArgumentException();
        }
    }

    /**
     * Switch on string.
     *
     * @param s
     *            the s
     * @param b
     *            the b
     *
     * @return the int
     */
    int switchOnString(String s, boolean b) {
        switch (s) {
            case "A":
                return 1;
            default:
                return b ? 2 : 3;
        }
    }
}
