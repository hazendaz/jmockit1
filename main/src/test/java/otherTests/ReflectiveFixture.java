/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests;

/** The launcher supplies the helper at runtime. */
public class ReflectiveFixture {
    /** Creates a fixture for either engine. */
    public ReflectiveFixture() {
    }

    /**
     * First use occurs on a timeout worker.
     *
     * @throws Exception
     *             if the helper fails
     */
    @org.junit.Test(timeout = 5000)
    public void vintage() throws Exception {
        invokeHelper();
    }

    /**
     * First use occurs on the Jupiter test thread.
     *
     * @throws Exception
     *             if the helper fails
     */
    @org.junit.jupiter.api.Test
    void jupiter() throws Exception {
        invokeHelper();
    }

    /**
     * Invokes the configured operation without a static reference to its owner.
     *
     * @throws Exception
     *             if reflection fails
     */
    private static void invokeHelper() throws Exception {
        Class.forName(System.getProperty("fixture.helper")).getMethod(System.getProperty("fixture.operation"))
                .invoke(null);
    }
}
