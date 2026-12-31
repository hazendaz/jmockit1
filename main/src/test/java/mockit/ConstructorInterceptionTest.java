/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.File;
import java.nio.file.Path;

import mockit.internal.state.TestRun;

import org.junit.jupiter.api.Test;

// Keep this outside the test's nest so the subclass cannot invoke the private constructor.
/**
 * The Class ConstructorBase.
 */
class ConstructorBase {
    /** The value. */
    final int value;

    /**
     * Instantiates a new constructor base.
     */
    private ConstructorBase() {
        this(0);
    }

    /**
     * Instantiates a new constructor base.
     *
     * @param value
     *            the value
     */
    protected ConstructorBase(int value) {
        this.value = value;
    }
}

/**
 * The Class ConstructorInterceptionTest.
 */
class ConstructorInterceptionTest {
    /**
     * The Class Child.
     */
    static class Child extends ConstructorBase {
        /** The completed. */
        boolean completed;

        /**
         * Instantiates a new child.
         */
        Child() {
            this(5);
            completed = true;
        }

        /**
         * Instantiates a new child.
         *
         * @param value
         *            the value
         */
        Child(int value) {
            super(value);
        }
    }

    /**
     * Instantiates a new constructor interception test.
     */
    ConstructorInterceptionTest() {
    }

    /**
     * Intercepts after delegation when no arg super constructor is private.
     */
    @Test
    void interceptsAfterDelegationWhenNoArgSuperConstructorIsPrivate() {
        new MockUp<Child>() {
            /**
             * Init.
             */
            @Mock(invocations = 1)
            void $init() {
            }
        };

        Child child = new Child();
        assertEquals(5, child.value);
        assertFalse(child.completed);
    }

    /**
     * Bridge bypasses constructor fake when mocking is suspended.
     */
    @Test
    void bridgeBypassesConstructorFakeWhenMockingIsSuspended() {
        new MockUp<File>() {
            /**
             * Init.
             *
             * @param unusedPath
             *            the unused path
             */
            @Mock
            void $init(String unusedPath) {
            }
        };

        TestRun.enterNoMockingZone();
        try {
            assertEquals("resource", Path.of("resource").toString());
        } finally {
            TestRun.exitNoMockingZone();
        }
    }
}
