/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

/** No JMockit references. Both engines must run this fixture outside the active test's session. */
public class PlainJUnitFixture {
    /**
     * Instantiates a new plain j unit fixture.
     */
    public PlainJUnitFixture() {
    }

    /**
     * Vintage.
     *
     * @throws Exception
     *             if ordinary reflection fails
     */
    @org.junit.Test(timeout = 5000)
    public void vintage() throws Exception {
        reflect();
    }

    /**
     * Jupiter.
     *
     * @throws Exception
     *             if ordinary reflection fails
     */
    @org.junit.jupiter.api.Test
    void jupiter() throws Exception {
        reflect();
    }

    /**
     * Exercise reflection while another thread owns the JMockit session.
     *
     * @throws Exception
     *             if the method cannot be invoked
     */
    @org.junit.BeforeClass
    @org.junit.jupiter.api.BeforeAll
    public static void reflect() throws Exception {
        org.junit.Assert.assertEquals(3, Class.forName("java.lang.String").getMethod("length").invoke("abc"));
    }
}
