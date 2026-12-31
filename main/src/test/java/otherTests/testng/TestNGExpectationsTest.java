/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.Expectations;
import mockit.FullVerifications;
import mockit.Injectable;
import mockit.Tested;
import mockit.Verifications;
import mockit.VerificationsInOrder;
import mockit.integration.MockedClass;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import otherTests.TestedClass;

/**
 * The Class TestNGExpectationsTest.
 */
public final class TestNGExpectationsTest {
    /** The tested. */
    @Tested
    TestedClass tested;
    /** The dependency. */
    @Injectable
    MockedClass dependency;
    /** The mock2. */
    @Injectable
    MockedClass mock2;

    /**
     * Instantiates a new test ng expectations test.
     */
    public TestNGExpectationsTest() {
    }

    /**
     * Set up test method1.
     */
    @BeforeMethod
    void setUpTestMethod1() {
        new Expectations() {
            {
                mock2.doSomethingElse(anyInt);
                result = true;
                minTimes = 0;
            }
        };
    }

    /**
     * Set up test method2.
     */
    @BeforeMethod
    void setUpTestMethod2() {
        new Expectations() {
            {
                dependency.getValue();
                result = "mocked";
                minTimes = 0;
            }
        };
    }

    /**
     * Tear down test method.
     */
    @AfterMethod
    public void tearDownTestMethod() {
        new Verifications() {
            {
                mock2.doSomethingElse(6);
            }
        };
    }

    /**
     * Test something.
     */
    @Test
    public void testSomething() {
        new Expectations() {
            {
                dependency.doSomething(anyInt);
                result = true;
                times = 2;
            }
        };

        assertTrue(dependency.doSomething(5));
        assertEquals("mocked", dependency.getValue());
        assertTrue(tested.doSomething(-5));
        assertTrue(mock2.doSomethingElse(6));

        new FullVerifications(dependency) {
            {
                dependency.getValue();
            }
        };
    }

    /**
     * Test something else.
     */
    @Test
    public void testSomethingElse() {
        assertEquals("mocked", dependency.getValue());
        assertFalse(tested.doSomething(41));
        assertTrue(mock2.doSomethingElse(6));

        new VerificationsInOrder() {
            {
                dependency.getValue();
                dependency.doSomething(anyInt);
            }
        };
    }
}
