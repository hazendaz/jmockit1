/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests;

import org.junit.jupiter.api.Test;

/**
 * The Class ShutdownTest.
 */
class ShutdownTest {
    /**
     * Instantiates a new shutdown test.
     */
    ShutdownTest() {
    }

    /**
     * Add shutdown hook to exercise sut after test run has finished.
     */
    @Test
    void addShutdownHookToExerciseSUTAfterTestRunHasFinished() {
        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override
            public void run() {
                exerciseSUT();
            }
        });
    }

    /**
     * Exercise sut.
     */
    void exerciseSUT() {
        new ClassNotExercised().doSomething(123, "not to be counted");
        ClassWithNestedClasses.doSomething();
    }
}
