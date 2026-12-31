/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.BufferedWriter;
import java.io.IOException;

import mockit.Capturing;
import mockit.Expectations;
import mockit.Injectable;
import mockit.Mocked;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The Class TestNGSharedMockFieldTest.
 */
public final class TestNGSharedMockFieldTest {
    /**
     * The Interface Dependency.
     */
    public interface Dependency {
        /**
         * Do something.
         *
         * @return true, if successful
         */
        boolean doSomething();

        /**
         * Do something else.
         */
        void doSomethingElse();
    }

    /** The mock1. */
    @Mocked
    Dependency mock1;
    /** The mock2. */
    @Capturing
    Runnable mock2;
    /** The writer. */
    @Injectable
    BufferedWriter writer;

    /**
     * Record and replay expectations on shared mocks.
     */
    @Test
    public void recordAndReplayExpectationsOnSharedMocks() {
        new Expectations() {
            {
                mock1.doSomething();
                result = true;
                mock2.run();
            }
        };

        assertTrue(mock1.doSomething());
        mock2.run();
    }

    /**
     * Record and replay expectations on shared mocks again.
     */
    @Test
    public void recordAndReplayExpectationsOnSharedMocksAgain() {
        new Expectations() {
            {
                mock1.doSomething();
                result = true;
            }
        };

        assertTrue(mock1.doSomething());
        mock2.run();
    }

    /**
     * Prevent all writes to mocked buffered writers from sut.
     *
     * @throws Exception
     *             the exception
     */
    @BeforeMethod
    public void preventAllWritesToMockedBufferedWritersFromSUT() throws Exception {
        new Expectations() {
            {
                writer.write(anyString, anyInt, anyInt);
                result = new IOException();
                minTimes = 0;
            }
        };
    }

    /**
     * Use mocked buffered writer.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void useMockedBufferedWriter() throws Exception {
        writer.newLine();

        try {
            writer.write("test", 0, 4);
            fail();
        } catch (IOException ignore) {
        }
    }

    /**
     * The Class Collaborator.
     */
    public static class Collaborator {

        /**
         * Instantiates a new collaborator.
         */
        public Collaborator() {
        }
    }

    /**
     * The Interface BaseType.
     */
    public interface BaseType {
        /**
         * Do something.
         *
         * @return the collaborator
         */
        Collaborator doSomething();
    }

    /**
     * The Interface SubType.
     */
    public interface SubType extends BaseType {
    }

    /** The mock. */
    @Mocked
    SubType mock;

    /**
     * Instantiates a new test ng shared mock field test.
     */
    public TestNGSharedMockFieldTest() {
    }

    /**
     * Cascade fist time.
     */
    @Test
    public void cascadeFistTime() {
        Collaborator cascaded = mock.doSomething();
        assertNotNull(cascaded);
    }

    /**
     * Cascade second time.
     */
    @Test
    public void cascadeSecondTime() {
        Collaborator cascaded = mock.doSomething();
        assertNotNull(cascaded);
    }
}
