/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.loops;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class WhileStatements.
 */
public class WhileStatements {

    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(WhileStatements.class);

    /**
     * Instantiates a new while statements.
     */
    public WhileStatements() {
    }

    /**
     * While block in separate lines.
     */
    void whileBlockInSeparateLines() {
        int i = 0;

        while (i < 5) {
            i++;
        }
    }

    /**
     * While block in single line.
     *
     * @param i
     *            the i
     */
    void whileBlockInSingleLine(int i) {
        // @formatter:off
        while (i < 2) { i++; }
        // @formatter:on
    }

    /**
     * While with continue.
     *
     * @param i
     *            the i
     *
     * @return the int
     */
    int whileWithContinue(int i) {
        while (i < 2) {
            if (i == 1) {
                i = 3;
                continue;
            }

            i++;
        }

        return i;
    }

    /**
     * While with break.
     *
     * @param i
     *            the i
     *
     * @return the int
     */
    int whileWithBreak(int i) {
        while (i < 2) {
            if (i == 1) {
                break;
            }

            i++;
        }

        return i;
    }

    /**
     * Nested while.
     *
     * @param i
     *            the i
     * @param j
     *            the j
     */
    void nestedWhile(int i, int j) {
        while (j < 2) {
            while (i < j) {
                i++;
            }

            j++;
        }
    }

    /**
     * Do while in separate lines.
     */
    void doWhileInSeparateLines() {
        int i = 0;

        do {
            i++;
        } while (i < 3);
    }

    /**
     * Both kinds of while combined.
     *
     * @param i
     *            the i
     * @param j
     *            the j
     */
    void bothKindsOfWhileCombined(int i, int j) {
        while (true) {
            do {
                i++;
            }
            // @formatter:off
            while (i < j);
            // @formatter:on

            j++;

            if (j >= 2) {
                return;
            }
        }
    }

    /**
     * While true ending with an if.
     *
     * @param i
     *            the i
     */
    void whileTrueEndingWithAnIf(int i) {
        while (true) {
            i++;

            if (i >= 2) {
                return;
            }
        }
    }

    /**
     * While true starting with an if.
     *
     * @param i
     *            the i
     */
    void whileTrueStartingWithAnIf(int i) {
        while (true) {
            if (i >= 2) {
                return;
            }

            i++;
        }
    }

    /**
     * While true without exit condition.
     */
    void whileTrueWithoutExitCondition() {
        while (true) {
            doSomething();
        }
    }

    /**
     * While true containing try finally.
     */
    void whileTrueContainingTryFinally() {
        while (true) {
            try {
                doSomething();
            } finally {
                doNothing();
            }
        }
    }

    /**
     * Do something.
     */
    private static void doSomething() {
        throw new IllegalStateException();
    }

    /**
     * Do nothing.
     */
    private static void doNothing() {
    }

    /**
     * While with if else.
     *
     * @param i
     *            the i
     *
     * @return the int
     */
    int whileWithIfElse(int i) {
        while (i <= 2) {
            if (i % 2 == 0) {
                logger.info("even");
            } else {
                logger.info("odd");
            }

            i++;
        }

        return i;
    }
}
