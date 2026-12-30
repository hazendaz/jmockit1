/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

import static org.junit.jupiter.api.Assertions.assertSame;

import mockit.Injectable;
import mockit.Tested;

import org.junit.jupiter.api.Test;

/**
 * The Class QualifiedCase.
 */
public class QualifiedCase {
    /**
     * The Class Pair.
     */
    static class Pair {
        /** The first. */
        final Runnable first;
        /** The second. */
        final Runnable second;

        /**
         * Instantiates a new pair.
         *
         * @param a the a
         * @param b the b
         */
        Pair(@javax.inject.Named("right") @jakarta.inject.Named("right") Runnable a,
                @javax.inject.Named("left") @jakarta.inject.Named("left") Runnable b) {
            first = a;
            second = b;
        }
    }

    /** The left. */
    @Injectable Runnable left;
    /** The right. */
    @Injectable Runnable right;
    /** The pair. */
    @Tested Pair pair;

    /**
     * Instantiates a new qualified case.
     */
    public QualifiedCase() {
    }

    /**
     * Uses qualifiers without parameter names.
     */
    @Test
    void usesQualifiersWithoutParameterNames() {
        assertSame(right, pair.first);
        assertSame(left, pair.second);
    }
}
