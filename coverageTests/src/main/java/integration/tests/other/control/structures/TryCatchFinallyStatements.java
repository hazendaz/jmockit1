/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.other.control.structures;

/**
 * The Class TryCatchFinallyStatements.
 */
@SuppressWarnings({ "CatchAndPrintStackTrace", "Finally", "RedundantControlFlow", "ReturnValueIgnored" })
public final class TryCatchFinallyStatements {
    /**
     * Instantiates a new try catch finally statements.
     */
    public TryCatchFinallyStatements() {
    }

    /**
     * Try catch.
     */
    void tryCatch() {
        try {
            System.gc();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Try catch which throws and catches exception.
     *
     * @return true, if successful
     */
    boolean tryCatchWhichThrowsAndCatchesException() {
        try {
            throw new RuntimeException("testing");
        } catch (RuntimeException e) {
            return true;
        }
    }

    /**
     * Regular try finally.
     *
     * @param b
     *            the b
     *
     * @return the int
     */
    int regularTryFinally(boolean b) {
        try {
            if (b) {
                return 1;
            }
            return 0;
        } finally {
            System.gc();
        }
    }

    // very different from javac with Eclipse compiler
    /**
     * Finally block which cannot complete normally.
     *
     * @param b
     *            the b
     *
     * @return true, if successful
     */
    boolean finallyBlockWhichCannotCompleteNormally(boolean b) {
        while (b) {
            try {
                return true;
            } finally {
                break;
            }
        }
        return false;
    }

    /**
     * While true with try finally inside another.
     *
     * @return the int
     */
    int whileTrueWithTryFinallyInsideAnother() {
        int i = 0;
        while (true) {
            try {
                try {
                    i = 1;
                    // the first finally clause
                } finally {
                    i = 2;
                }
                i = 3;
                // this never completes, because of the continue
                return i;
                // the second finally clause
            } finally {
                if (i == 3) {
                    // this continue overrides the return statement
                    continue;
                }
            }
        }
    }

    /**
     * Finally block containing if with body in same line.
     */
    void finallyBlockContainingIfWithBodyInSameLine() {
        boolean b = false;

        try {
            toString();
        } finally {
            if (b) {
                toString();
            }
        }
    }
}
