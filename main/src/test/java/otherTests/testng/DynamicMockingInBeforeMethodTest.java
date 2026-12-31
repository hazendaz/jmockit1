/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.Expectations;
import mockit.FullVerifications;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The Class DynamicMockingInBeforeMethodTest.
 */
public final class DynamicMockingInBeforeMethodTest {
    /**
     * The Class MockedClass.
     */
    static final class MockedClass {
        /**
         * Instantiates a new mocked class.
         */
        MockedClass() {
        }

        /**
         * Do something.
         *
         * @param i
         *            the i
         *
         * @return true, if successful
         */
        boolean doSomething(int i) {
            return i > 0;
        }
    }

    /** The an instance. */
    final MockedClass anInstance = new MockedClass();

    /**
     * Instantiates a new dynamic mocking in before method test.
     */
    public DynamicMockingInBeforeMethodTest() {
    }

    /**
     * Record expectations on dynamically mocked class.
     */
    @BeforeMethod
    public void recordExpectationsOnDynamicallyMockedClass() {
        assertTrue(anInstance.doSomething(56));
        assertFalse(anInstance.doSomething(-56));

        new Expectations(anInstance) {
            {
                anInstance.doSomething(anyInt);
                result = true;
                minTimes = 0;
            }
        };
    }

    /**
     * Verify that dynamically mocked class is still mocked.
     */
    @AfterMethod
    public void verifyThatDynamicallyMockedClassIsStillMocked() {
        new FullVerifications() {
            {
                anInstance.doSomething(anyInt);
                times = 1;
            }
        };
    }

    /**
     * Test something.
     */
    @Test
    public void testSomething() {
        assertTrue(anInstance.doSomething(-56));
    }

    /**
     * Test something else.
     */
    @Test
    public void testSomethingElse() {
        assertTrue(anInstance.doSomething(-129));
    }
}
