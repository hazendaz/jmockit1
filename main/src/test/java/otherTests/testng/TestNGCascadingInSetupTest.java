/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import mockit.Expectations;
import mockit.Mocked;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The Class TestNGCascadingInSetupTest.
 */
public final class TestNGCascadingInSetupTest {
    /**
     * The Class Foo.
     */
    static class Foo {
        /**
         * Instantiates a new foo.
         */
        Foo() {
        }

        /**
         * Gets the bar.
         *
         * @return the bar
         */
        Bar getBar() {
            return null;
        }
    }

    /**
     * The Class Bar.
     */
    static class Bar {
        /**
         * Instantiates a new bar.
         */
        Bar() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        String getValue() {
            return null;
        }
    }

    /** The foo. */
    @Mocked
    Foo foo;

    /**
     * Instantiates a new test ng cascading in setup test.
     */
    public TestNGCascadingInSetupTest() {
    }

    /**
     * Record value for cascaded instance.
     */
    @BeforeMethod
    public void recordValueForCascadedInstance() {
        new Expectations() {
            {
                foo.getBar().getValue();
                result = "test";
            }
        };
    }

    /**
     * Use expectation result recorded on cascaded instance from setup method.
     */
    @Test
    public void useExpectationResultRecordedOnCascadedInstanceFromSetupMethod() {
        String value = foo.getBar().getValue();

        assertNotNull(value);
    }
}
