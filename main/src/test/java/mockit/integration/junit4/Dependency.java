/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

/**
 * The Class Dependency.
 */
public final class Dependency {
    /**
     * Instantiates a new dependency.
     */
    private Dependency() {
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
