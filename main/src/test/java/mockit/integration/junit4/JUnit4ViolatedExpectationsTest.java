/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import java.util.IllegalFormatCodePointException;

import mockit.Expectations;
import mockit.Mocked;
import mockit.integration.Collaborator;

import org.junit.Ignore;
import org.junit.Test;

// These tests are expected to fail, so they are kept inactive.
/**
 * The Class JUnit4ViolatedExpectationsTest.
 */
@Ignore
public final class JUnit4ViolatedExpectationsTest {
    /**
     * Instantiates a new j unit4 violated expectations test.
     */
    public JUnit4ViolatedExpectationsTest() {
    }

    /**
     * Expect invocation which does not occur in tested code that throws an exception 1.
     *
     * @param mock
     *            the mock
     */
    @Test // fails with a "missing invocation" error
    public void expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_1(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.doSomething();
            }
        };
    }

    /**
     * Expect invocation which does not occur in tested code that throws an exception 2.
     *
     * @param mock
     *            the mock
     */
    @Test // fails with a "missing invocation" error
    public void expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_2(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.doSomething();
                result = new IllegalFormatCodePointException('x');
            }
        };

        mock.doSomething();
    }

    // fails with a "missing invocation" error after the exception thrown by tested code
    /**
     * Expect invocation which does not occur in tested code that throws an exception 4.
     *
     * @param mock
     *            the mock
     */
    @Test(expected = IllegalFormatCodePointException.class)
    public void expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_4(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.doSomething();
                result = new IllegalFormatCodePointException('x');
                minTimes = 2;
            }
        };

        mock.doSomething();
    }

    /**
     * Expect invocation which does not occur in tested code that throws an exception 5.
     *
     * @param mock
     *            the mock
     */
    @Test(expected = AssertionError.class) // fails with a different exception than expected
    public void expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_5(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.doSomething();
                result = new IllegalFormatCodePointException('x');
            }
        };

        mock.doSomething();
    }

    /**
     * Expect invocation which does not occur in tested code that throws an exception 6.
     *
     * @param mock
     *            the mock
     */
    @Test(expected = AssertionError.class) // fails without the expected exception being thrown
    public void expectInvocationWhichDoesNotOccurInTestedCodeThatThrowsAnException_6(@Mocked final Collaborator mock) {
        new Expectations() {
            {
                mock.doSomething();
                result = new IllegalFormatCodePointException('x');
            }
        };
    }
}
