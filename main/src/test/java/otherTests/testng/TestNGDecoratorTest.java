/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;

import javax.naming.Reference;

import mockit.Mock;
import mockit.MockUp;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * The Class TestNGDecoratorTest.
 */
public final class TestNGDecoratorTest extends BaseTestNGDecoratorTest {
    /**
     * The Class FakeClass2.
     */
    public static class FakeClass2 extends MockUp<Reference> {
        /**
         * Instantiates a new fake class2.
         */
        public FakeClass2() {
        }

        /**
         * Gets the class name.
         *
         * @return the class name
         */
        @Mock
        public String getClassName() {
            return "TEST2";
        }
    }

    /**
     * Apply and use some fakes.
     */
    @Test
    public void applyAndUseSomeFakes() {
        assertEquals(new SimpleComponent().getInfo(), "TEST1");
        assertEquals(new Reference("REAL2").getClassName(), "REAL2");

        new FakeClass2();

        assertEquals(new Reference("").getClassName(), "TEST2");
        assertEquals(new SimpleComponent().getInfo(), "TEST1");
    }

    /**
     * Apply and use fakes again.
     */
    @Test
    public void applyAndUseFakesAgain() {
        assertEquals(new SimpleComponent().getInfo(), "TEST1");
        assertEquals(new Reference("REAL2").getClassName(), "REAL2");

        new FakeClass2();

        assertEquals(new Reference("").getClassName(), "TEST2");
        assertEquals(new SimpleComponent().getInfo(), "TEST1");
    }

    /**
     * After test.
     */
    @AfterMethod
    public void afterTest() {
        assertEquals(new Reference("REAL2").getClassName(), "REAL2");
    }

    /**
     * The Class Temp.
     */
    public static class Temp {

        /**
         * Instantiates a new temp.
         */
        public Temp() {
        }
    }

    /** The temp. */
    private static final Temp temp = new Temp();

    /**
     * Instantiates a new test ng decorator test.
     */
    public TestNGDecoratorTest() {
    }

    /**
     * Create data1.
     *
     * @return the object[][]
     */
    @DataProvider(name = "data")
    public Object[][] createData1() {
        return new Object[][] { { temp } };
    }

    /**
     * Check no mocking of parameters when using data provider.
     *
     * @param t
     *            the t
     */
    @Test(dataProvider = "data")
    public void checkNoMockingOfParametersWhenUsingDataProvider(Temp t) {
        // noinspection MisorderedAssertEqualsArgumentsTestNG
        assertSame(t, temp);
    }
}
