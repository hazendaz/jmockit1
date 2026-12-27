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
class ConstructorBase {
    final int value;

    private ConstructorBase() {
        this(0);
    }

    protected ConstructorBase(int value) {
        this.value = value;
    }
}

class ConstructorInterceptionTest {
    static class Child extends ConstructorBase {
        boolean completed;

        Child() {
            this(5);
            completed = true;
        }

        Child(int value) {
            super(value);
        }
    }

    @Test
    void interceptsAfterDelegationWhenNoArgSuperConstructorIsPrivate() {
        new MockUp<Child>() {
            @Mock(invocations = 1)
            void $init() {
            }
        };

        Child child = new Child();
        assertEquals(5, child.value);
        assertFalse(child.completed);
    }

    @Test
    void bridgeBypassesConstructorFakeWhenMockingIsSuspended() {
        new MockUp<File>() {
            @Mock
            void $init(String path) {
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
