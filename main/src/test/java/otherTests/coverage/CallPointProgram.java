/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.List;

import mockit.coverage.testRedundancy.TestCoverage;

import org.junit.jupiter.api.Test;

/**
 * The Class CallPointProgram.
 */
public final class CallPointProgram {
    /**
     * Instantiates a new call point program.
     */
    public CallPointProgram() {
    }

    /**
     * Main.
     *
     * @param args
     *            the args
     *
     * @throws Exception
     *             the exception
     */
    @SuppressWarnings("JUnitMethodInvoked")
    public static void main(String[] args) throws Exception {
        TestCoverage coverage = TestCoverage.INSTANCE;
        Method first = CallPointProgram.class.getDeclaredMethod("firstCaller");
        Method second = CallPointProgram.class.getDeclaredMethod("secondCaller");
        CallPointProgram program = new CallPointProgram();
        coverage.setCurrentTestMethod(first);
        program.firstCaller();
        coverage.setCurrentTestMethod(second);
        program.secondCaller();
        coverage.setCurrentTestMethod(null);
        assertEquals(List.of(second), coverage.getRedundantTests());
        System.out.println("redundancy verified");
    }

    /**
     * First caller.
     */
    @Test
    void firstCaller() {
        for (int i = 0; i < 3; i++) {
            assertEquals(3, new Counter().count(true));
        }
    }

    /**
     * Second caller.
     */
    @Test
    void secondCaller() {
        assertEquals(3, new Counter().count(true));
    }

    /**
     * The Class Counter.
     */
    static final class Counter {
        /** The value. */
        private int value;

        /**
         * Instantiates a new counter.
         */
        Counter() {
        }

        /**
         * Count.
         *
         * @param enabled
         *            the enabled
         *
         * @return the int
         */
        int count(boolean enabled) {
            value = enabled ? 3 : 0;
            return value;
        }
    }
}
