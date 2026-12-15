/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.Mocked;

import org.junit.Test;

/**
 * The Class MockDependencyTest.
 */
public final class MockDependencyTest {
    /** The mock. */
    @Mocked
    Dependency mock;

    /**
     * Instantiates a new mock dependency test.
     */
    public MockDependencyTest() {
    }

    /**
     * Use mocked dependencies.
     */
    @Test
    public void useMockedDependencies() {
        assertFalse(Dependency.alwaysTrue());

        if (AnotherDependency.mockedAtSuiteLevel) {
            assertFalse(AnotherDependency.alwaysTrue());
        } else {
            assertTrue(AnotherDependency.alwaysTrue());
        }
    }
}
