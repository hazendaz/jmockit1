/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

/**
 * The Class AnotherDependency.
 */
public final class AnotherDependency {
    /** The mocked at suite level. */
    static boolean mockedAtSuiteLevel;

    /**
     * Instantiates a new another dependency.
     */
    private AnotherDependency() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Always true.
     *
     * @return true, if successful
     */
    public static boolean alwaysTrue() {
        return true;
    }
}
