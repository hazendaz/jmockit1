/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertThrows;

import mockit.integration.junit5.JMockitExtension;
import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.invocation.UnexpectedInvocation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * This class tests the invocation constraints for mocked methods using JMockit. It verifies that the @Mock annotation's
 * invocations, minInvocations, and maxInvocations parameters work correctly by expecting specific exceptions or
 * allowing calls within limits.
 */
@ExtendWith(JMockitExtension.class)
class InvocationConstraintsTest {

    /**
     * A simple class under test that depends on a Collaborator.
     */
    static class CodeUnderTest {
        /** The dependency. */
        private final Collaborator dependency = new Collaborator();

        /**
         * Instantiates a new code under test.
         */
        CodeUnderTest() {
        }

        /**
         * Do something.
         */
        void doSomething() {
            dependency.provideSomeService();
        }
    }

    /**
     * A collaborator class that provides a service, throwing an exception in the real implementation.
     */
    static class Collaborator {
        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }

        /**
         * Provide some service.
         */
        void provideSomeService() {
            throw new RuntimeException("Real provideSomeService() called");
        }
    }

    /** The code under test. */
    final CodeUnderTest codeUnderTest = new CodeUnderTest();

    /**
     * Instantiates a new invocation constraints test.
     */
    InvocationConstraintsTest() {
    }

    // Tests for @Mock(invocations = N) with different call counts

    /**
     * Test invocations with0 calls.
     */
    @Test
    void testInvocationsWith0Calls() {
        assertThrows(MissingInvocation.class, () -> {
            new MockUp<Collaborator>() {
                /**
                 * Provide some service.
                 */
                @Mock(invocations = 1)
                void provideSomeService() {
                }
            };
        });
    }

    /**
     * Test invocations with1 call.
     */
    @Test
    void testInvocationsWith1Call() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(invocations = 1)
            void provideSomeService() {
            }
        };

        // Call 1 time
        codeUnderTest.doSomething();
    }

    /**
     * Test invocations with2 calls.
     */
    @Test
    void testInvocationsWith2Calls() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(invocations = 1)
            void provideSomeService() {
            }
        };

        // Call 1 time - OK
        codeUnderTest.doSomething();

        // Call 2nd time - UnexpectedInvocation will be thrown immediately
        assertThrows(UnexpectedInvocation.class, () -> {
            codeUnderTest.doSomething();
        });
    }

    // Tests for @Mock(minInvocations = N) with different call counts

    /**
     * Test min invocations with0 calls.
     */
    @Test
    void testMinInvocationsWith0Calls() {
        assertThrows(MissingInvocation.class, () -> {
            new MockUp<Collaborator>() {
                /**
                 * Provide some service.
                 */
                @Mock(minInvocations = 1)
                void provideSomeService() {
                }
            };
        });
    }

    /**
     * Test min invocations with1 call.
     */
    @Test
    void testMinInvocationsWith1Call() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(minInvocations = 1)
            void provideSomeService() {
            }
        };

        // Call 1 time
        codeUnderTest.doSomething();
    }

    /**
     * Test min invocations with2 calls.
     */
    @Test
    void testMinInvocationsWith2Calls() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(minInvocations = 1)
            void provideSomeService() {
            }
        };

        // Call 2 times
        codeUnderTest.doSomething();
        codeUnderTest.doSomething();
    }

    // Tests for @Mock(maxInvocations = N) with different call counts

    /**
     * Test max invocations with0 calls.
     */
    @Test
    void testMaxInvocationsWith0Calls() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(maxInvocations = 1)
            void provideSomeService() {
            }
        };

        // Call 0 times
    }

    /**
     * Test max invocations with1 call.
     */
    @Test
    void testMaxInvocationsWith1Call() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(maxInvocations = 1)
            void provideSomeService() {
            }
        };

        codeUnderTest.doSomething(); // Call 1 time
    }

    /**
     * Test max invocations with2 calls.
     */
    @Test
    void testMaxInvocationsWith2Calls() {
        new MockUp<Collaborator>() {
            /**
             * Provide some service.
             */
            @Mock(maxInvocations = 1)
            void provideSomeService() {
            }
        };

        // Call 1 time - OK
        codeUnderTest.doSomething();

        // Call 2nd time - UnexpectedInvocation will be thrown immediately
        assertThrows(UnexpectedInvocation.class, () -> {
            codeUnderTest.doSomething();
        });
    }

}
