/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.Test;

/**
 * The Class UseDependencyTest.
 */
public final class UseDependencyTest {
    /**
     * Use mocked dependency.
     */
    @Test
    public void useMockedDependency() {
        if (AnotherDependency.mockedAtSuiteLevel) {
            assertFalse(AnotherDependency.alwaysTrue());
        } else {
            assertTrue(AnotherDependency.alwaysTrue());
        }
    }

    /** The static field. */
    private static final boolean STATIC_FIELD = Dependency.alwaysTrue();
    /** The instance field. */
    private final boolean instanceField = Dependency.alwaysTrue();

    /**
     * Instantiates a new use dependency test.
     */
    public UseDependencyTest() {
    }

    /**
     * Use field set through direct instance initialization rather than before method.
     */
    @Test
    public void useFieldSetThroughDirectInstanceInitializationRatherThanBeforeMethod() {
        assertTrue(instanceField, "Dependency still mocked");
    }

    /**
     * Use field set through direct class initialization rather than before class method.
     */
    @Test
    public void useFieldSetThroughDirectClassInitializationRatherThanBeforeClassMethod() {
        assertTrue(STATIC_FIELD, "Dependency still mocked");
    }
}
