/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import mockit.Mock;
import mockit.MockUp;

import org.testng.IHookCallBack;
import org.testng.IHookable;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/**
 * The Class BaseTestNGDecoratorTest.
 */
public class BaseTestNGDecoratorTest implements IHookable {
    /**
     * Instantiates a new base test ng decorator test.
     */
    public BaseTestNGDecoratorTest() {
    }

    // Makes sure TestNG integration works with test classes which implement IHookable.
    @Override
    public void run(IHookCallBack callBack, ITestResult testResult) {
        callBack.runTestMethod(testResult);
    }

    // Lightweight test-only class to be mocked.
    /**
     * The Class SimpleComponent.
     */
    public static class SimpleComponent {
        /**
         * Instantiates a new simple component.
         */
        public SimpleComponent() {
        }

        /**
         * Gets the info.
         *
         * @return the info
         */
        public String getInfo() {
            return null;
        }
    }

    /**
     * The Class FakeClass1.
     */
    public static class FakeClass1 extends MockUp<SimpleComponent> {
        /**
         * Instantiates a new fake class1.
         */
        public FakeClass1() {
        }

        /**
         * Gets the info.
         *
         * @return the info
         */
        @Mock
        public String getInfo() {
            return "TEST1";
        }
    }

    /**
     * Before base.
     */
    @BeforeMethod
    public final void beforeBase() {
        assertNull(new SimpleComponent().getInfo());
        new FakeClass1();
        assertEquals("TEST1", new SimpleComponent().getInfo());
    }

    /**
     * After base.
     */
    @AfterMethod
    public final void afterBase() {
        assertEquals("TEST1", new SimpleComponent().getInfo());
    }
}
