/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import mockit.coverage.data.CoverageData;

import org.checkerframework.checker.index.qual.NonNegative;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class CoverageCheck.
 */
final class CoverageCheck {

    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(CoverageCheck.class);

    /** The configuration. */
    private static final String configuration = Configuration.getProperty("check", "");

    /**
     * Create if applicable.
     *
     * @return the coverage check
     */
    @Nullable
    static CoverageCheck createIfApplicable() {
        return configuration.isEmpty() ? null : new CoverageCheck();
    }

    /**
     * The Class Threshold.
     */
    private static final class Threshold {
        /** The parameter separators. */
        private static final Pattern PARAMETER_SEPARATORS = Pattern.compile(":|=");

        /** The source file prefix. */
        @Nullable
        private final String sourceFilePrefix;
        /** The scope description. */
        @NonNull
        private final String scopeDescription;
        /** The min percentage. */
        @NonNegative
        private final int minPercentage;

        /**
         * Instantiates a new threshold.
         *
         * @param configurationParameter
         *            the configuration parameter
         */
        Threshold(@NonNull String configurationParameter) {
            String[] sourceFilePrefixAndMinPercentage = PARAMETER_SEPARATORS.split(configurationParameter, -1);
            if (sourceFilePrefixAndMinPercentage.length > 2 || sourceFilePrefixAndMinPercentage[0].trim().isEmpty()) {
                throw new IllegalArgumentException("Invalid coverage-check scope: " + configurationParameter);
            }
            String textualPercentage;

            if (sourceFilePrefixAndMinPercentage.length == 1) {
                sourceFilePrefix = null;
                scopeDescription = "";
                textualPercentage = sourceFilePrefixAndMinPercentage[0];
            } else {
                String scope = sourceFilePrefixAndMinPercentage[0].trim();

                if (isPerFile(scope)) {
                    sourceFilePrefix = scope;
                    scopeDescription = " for some source files";
                } else {
                    sourceFilePrefix = scope.replace('.', '/');
                    scopeDescription = " for " + scope;
                }

                textualPercentage = sourceFilePrefixAndMinPercentage[1];
            }

            String value = textualPercentage.trim();
            if (!value.matches("[0-9]{1,3}") || Integer.parseInt(value) > 100) {
                throw new IllegalArgumentException(
                        "Expected coverage-check percentage 0-100: " + configurationParameter);
            }
            minPercentage = Integer.parseInt(value);
        }

        /**
         * Is per file.
         *
         * @param scope
         *            the scope
         *
         * @return true, if successful
         */
        private static boolean isPerFile(@Nullable String scope) {
            return "perFile".equalsIgnoreCase(scope);
        }

        /**
         * Verify minimum.
         *
         * @return true, if successful
         */
        boolean verifyMinimum() {
            CoverageData coverageData = CoverageData.instance();
            int percentage;

            if (isPerFile(sourceFilePrefix)) {
                percentage = coverageData.getSmallestPerFilePercentage();
            } else {
                percentage = coverageData.getPercentage(sourceFilePrefix);
            }

            if (percentage < 0 || percentage == Integer.MAX_VALUE) {
                logger.warn("JMockit: no measurable coverage{}", scopeDescription);
                return Boolean.parseBoolean(Configuration.getProperty("allowEmpty", "false"));
            }
            return verifyMinimum(percentage);
        }

        /**
         * Verify minimum.
         *
         * @param percentage
         *            the percentage
         *
         * @return true, if successful
         */
        private boolean verifyMinimum(@NonNegative int percentage) {
            if (percentage < minPercentage) {
                logger.info("JMockit: coverage too low {}: {}% < {}%", scopeDescription, percentage, minPercentage);
                return false;
            }

            return true;
        }
    }

    /** The thresholds. */
    @NonNull
    private final List<Threshold> thresholds;
    /** The invalid configuration. */
    private boolean invalidConfiguration;
    // Build integrations check this location independently of the report directory.
    /** The indicator file. */
    private final Path indicatorFile = CoveragePaths.resolve(Path.of(Configuration.getOrChooseOutputDirectory("")),
            "coverage.check.failed");

    /**
     * Instantiates a new coverage check.
     */
    private CoverageCheck() {
        String[] configurationParameters = configuration.split(";", -1);
        int n = configurationParameters.length;
        thresholds = new ArrayList<>(n);

        for (String configurationParameter : configurationParameters) {
            try {
                thresholds.add(new Threshold(configurationParameter));
            } catch (IllegalArgumentException e) {
                logger.error("JMockit: {}", e.getMessage());
                invalidConfiguration = true;
            }
        }
    }

    /**
     * Verify thresholds.
     *
     * @param reportFailed
     *            the report failed
     */
    void verifyThresholds(boolean reportFailed) {
        boolean passed = !invalidConfiguration;
        for (Threshold threshold : thresholds) {
            passed &= threshold.verifyMinimum();
        }

        try {
            if (passed && !reportFailed) {
                Files.deleteIfExists(indicatorFile);
            } else {
                Files.createDirectories(indicatorFile.getParent());
                if (Files.exists(indicatorFile)) {
                    Files.setLastModifiedTime(indicatorFile, FileTime.fromMillis(System.currentTimeMillis()));
                } else {
                    Files.createFile(indicatorFile);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("JMockit: cannot update " + indicatorFile, e);
        }

        if (!passed) {
            throw new AssertionError("JMockit: minimum coverage percentages not reached; see previous messages.");
        }
    }
}
