/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The Class ConfigurationTest.
 */
final class ConfigurationTest {
    /** The suffix. */
    private static final String SUFFIX = "unitTestProperty";
    /** The full name. */
    private static final String FULL_NAME = "coverage-" + SUFFIX;

    /**
     * Instantiates a new configuration test.
     */
    ConfigurationTest() {
    }

    /**
     * Clear test property.
     */
    @AfterEach
    void clearTestProperty() {
        System.clearProperty(FULL_NAME);
    }

    /**
     * Gets the property returns null when not set.
     */
    @Test
    void getPropertyReturnsNullWhenNotSet() {
        assertNull(Configuration.getProperty(SUFFIX));
    }

    /**
     * Gets the property with default returns default when not set.
     */
    @Test
    void getPropertyWithDefaultReturnsDefaultWhenNotSet() {
        assertEquals("theDefault", Configuration.getProperty(SUFFIX, "theDefault"));
    }

    /**
     * Gets the property returns configured value.
     */
    @Test
    void getPropertyReturnsConfiguredValue() {
        System.setProperty(FULL_NAME, "theValue");

        assertEquals("theValue", Configuration.getProperty(SUFFIX));
        assertEquals("theValue", Configuration.getProperty(SUFFIX, "theDefault"));
    }

    /**
     * Gets the or choose output directory returns given directory when not empty.
     */
    @Test
    void getOrChooseOutputDirectoryReturnsGivenDirectoryWhenNotEmpty() {
        assertEquals("myOutputDir", Configuration.getOrChooseOutputDirectory("myOutputDir"));
    }

    /**
     * Gets the or choose output directory with default returns given directory when not empty.
     */
    @Test
    void getOrChooseOutputDirectoryWithDefaultReturnsGivenDirectoryWhenNotEmpty() {
        assertEquals("myOutputDir", Configuration.getOrChooseOutputDirectory("myOutputDir", "reports"));
    }

    /**
     * Gets the or choose output directory falls back based on target directory availability.
     */
    @Test
    void getOrChooseOutputDirectoryFallsBackBasedOnTargetDirectoryAvailability() {
        boolean targetAvailable = System.getProperty("basedir") != null || Files.exists(Path.of("target"));

        assertEquals(targetAvailable ? "target" : null, Configuration.getOrChooseOutputDirectory(""));
    }

    /**
     * Gets the or choose output directory with default falls back based on target directory availability.
     */
    @Test
    void getOrChooseOutputDirectoryWithDefaultFallsBackBasedOnTargetDirectoryAvailability() {
        boolean targetAvailable = System.getProperty("basedir") != null || Files.exists(Path.of("target"));

        assertEquals(targetAvailable ? "target/reports" : "reports",
                Configuration.getOrChooseOutputDirectory("", "reports"));
    }
}
