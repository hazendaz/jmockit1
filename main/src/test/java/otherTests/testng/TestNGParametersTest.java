/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterTest;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeTest;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;

/**
 * The Class TestNGParametersTest.
 */
public final class TestNGParametersTest {
    /** The p1. */
    String p1;
    /** The p2. */
    String p2;

    /**
     * Instantiates a new test ng parameters test.
     *
     * @param p1
     *            the p1
     * @param p2
     *            the p2
     */
    @Parameters({ "p1", "p2" })
    public TestNGParametersTest(@Optional("Abc") String p1, @Optional("XPTO") String p2) {
        this.p1 = p1;
        this.p2 = p2;
    }

    /**
     * Sets the up class.
     *
     * @param param
     *            the param
     */
    @BeforeClass
    @Parameters("p1")
    void setUpClass(@Optional("Abc") String param) {
        assertEquals(param, "Abc");
        assertEquals(param, p1);
    }

    /**
     * Sets the up test.
     *
     * @param param
     *            the param
     */
    @BeforeTest
    @Parameters("param1")
    void setUpTest(@Optional String param) {
        assertNull(param);
    }

    /**
     * Sets the up.
     *
     * @param param
     *            the param
     */
    @BeforeMethod
    @Parameters("param2")
    void setUp(@Optional("XYZ5") String param) {
        assertEquals(param, "XYZ5");
    }

    /**
     * Test something.
     *
     * @param a
     *            the a
     * @param b
     *            the b
     */
    @Test
    @Parameters({ "first", "second" })
    public void testSomething(@Optional("abc") String a, @Optional("123") String b) {
        assertEquals(a, "abc");
        assertEquals(b, "123");
        assertEquals(p1, "Abc");
        assertEquals(p2, "XPTO");
    }

    /**
     * Test without parameters.
     */
    @Test
    public void testWithoutParameters() {
        assertEquals(p1, "Abc");
        assertEquals(p2, "XPTO");
    }

    /**
     * Tear down.
     *
     * @param param
     *            the param
     */
    @AfterMethod
    @Parameters("param3")
    void tearDown(@Optional String param) {
        assertNull(param);
    }

    /**
     * Tear down test.
     *
     * @param param
     *            the param
     */
    @AfterTest
    @Parameters("param1")
    void tearDownTest(@Optional("value") String param) {
        assertEquals(param, "value");
    }

    /**
     * Tear down class.
     *
     * @param param
     *            the param
     */
    @AfterClass
    @Parameters("p2")
    void tearDownClass(@Optional("XPTO") String param) {
        assertEquals(param, "XPTO");
        assertEquals(param, p2);
    }

    /**
     * Data.
     *
     * @return the object[][]
     */
    @DataProvider
    public Object[][] data() {
        return new Object[][] { { 1, "A" }, { 2, "B" }, { 3, "C" } };
    }

    /**
     * Using data provider.
     *
     * @param i
     *            the i
     * @param s
     *            the s
     */
    @Test(dataProvider = "data")
    public void usingDataProvider(int i, String s) {
        assertTrue(i > 0);
        assertFalse(s.isEmpty());
    }
}
