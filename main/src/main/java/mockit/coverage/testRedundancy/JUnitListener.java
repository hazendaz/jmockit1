/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.testRedundancy;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.Method;

import org.junit.runner.Description;
import org.junit.runner.notification.RunListener;

/**
 * The Class JUnitListener.
 */
public final class JUnitListener extends RunListener {
    /** The test coverage. */
    @NonNull
    private final TestCoverage testCoverage;

    /**
     * Instantiates a new j unit listener.
     *
     * @param testCoverage
     *            the test coverage
     */
    public JUnitListener(@NonNull TestCoverage testCoverage) {
        this.testCoverage = testCoverage;
    }

    @Override
    public void testStarted(@NonNull Description description) {
        if (description.isTest()) {
            Class<?> testClass = description.getTestClass();
            String testMethodName = description.getMethodName();

            for (Method testMethod : testClass.getDeclaredMethods()) {
                if (testMethod.getName().equals(testMethodName)) {
                    testCoverage.setCurrentTestMethod(testMethod);
                    return;
                }
            }
        }
    }

    @Override
    public void testFinished(@NonNull Description description) {
        if (description.isTest()) {
            testCoverage.setCurrentTestMethod(null);
        }
    }
}
