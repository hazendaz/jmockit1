/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The Class Configuration.
 */
public final class Configuration {
    /** The coverage prefix. */
    private static final String COVERAGE_PREFIX = "coverage-";

    /**
     * Instantiates a new configuration.
     */
    private Configuration() {
    }

    /**
     * Get property.
     *
     * @param nameSuffix
     *            the name suffix
     *
     * @return the string
     */
    @Nullable
    public static String getProperty(@NonNull String nameSuffix) {
        return getProperty(nameSuffix, null);
    }

    /**
     * Get property.
     *
     * @param nameSuffix
     *            the name suffix
     * @param defaultValue
     *            the default value
     *
     * @return the string
     */
    public static String getProperty(@NonNull String nameSuffix, @Nullable String defaultValue) {
        return System.getProperty(COVERAGE_PREFIX + nameSuffix, defaultValue);
    }

    /**
     * Get or choose output directory.
     *
     * @param outputDir
     *            the output dir
     *
     * @return the string
     */
    @Nullable
    public static String getOrChooseOutputDirectory(@NonNull String outputDir) {
        if (!outputDir.isEmpty()) {
            return outputDir;
        }

        return isTargetSubDirectoryAvailable() ? "target" : null;
    }

    /**
     * Checks if is target sub directory available.
     *
     * @return true, if successful
     */
    private static boolean isTargetSubDirectoryAvailable() {
        return System.getProperty("basedir") != null || Files.exists(Path.of("target"));
    }

    /**
     * Get or choose output directory.
     *
     * @param outputDir
     *            the output dir
     * @param defaultDir
     *            the default dir
     *
     * @return the string
     */
    @NonNull
    public static String getOrChooseOutputDirectory(@NonNull String outputDir, @NonNull String defaultDir) {
        if (!outputDir.isEmpty()) {
            return outputDir;
        }

        return isTargetSubDirectoryAvailable() ? "target/" + defaultDir : defaultDir;
    }
}
