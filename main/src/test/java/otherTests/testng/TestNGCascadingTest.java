/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import mockit.Expectations;
import mockit.Mocked;

import org.testng.ITestContext;
import org.testng.annotations.Test;

/**
 * The Class TestNGCascadingTest.
 */
public final class TestNGCascadingTest {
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
     * Instantiates a new test ng cascading test.
     */
    public TestNGCascadingTest() {
    }

    /**
     * Use expectation result recorded on cascaded instance.
     *
     * @param ctx
     *            the ctx
     */
    @Test
    public void useExpectationResultRecordedOnCascadedInstance(ITestContext ctx) {
        new Expectations() {
            {
                foo.getBar().getValue();
                result = "test";
            }
        };

        String value = foo.getBar().getValue();

        assertNotNull(value);
    }

    /**
     * Gets the unrecorded result from cascaded instance.
     */
    @Test
    public void getUnrecordedResultFromCascadedInstance() {
        String value = foo.getBar().getValue();

        assertNull(value);
    }
}
