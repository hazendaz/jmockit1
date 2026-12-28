/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import mockit.coverage.data.CoverageData;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class AccretionFile.
 */
final class AccretionFile {

    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(AccretionFile.class);

    /** The output file. */
    @NonNull
    private final File outputFile;
    /** The new data. */
    @NonNull
    private final CoverageData newData;

    /**
     * Instantiates a new accretion file.
     *
     * @param outputDir
     *            the output dir
     * @param newData
     *            the new data
     */
    AccretionFile(@NonNull String outputDir, @NonNull CoverageData newData) {
        String parentDir = Configuration.getOrChooseOutputDirectory(outputDir);
        outputFile = CoveragePaths.resolve(Path.of(parentDir), "coverage.ser").toFile();

        newData.fillLastModifiedTimesForAllClassFiles();
        this.newData = newData;
    }

    /**
     * Merge data from existing file if any.
     *
     * @throws IOException
     *             the io exception
     */
    void mergeDataFromExistingFileIfAny() throws IOException {
        if (outputFile.exists()) {
            CoverageData previousData = CoverageData.readDataFromFile(outputFile);
            newData.merge(previousData);
        }
    }

    /**
     * Generate.
     *
     * @throws IOException
     *             the io exception
     */
    void generate() throws IOException {
        Files.createDirectories(outputFile.toPath().getParent());
        newData.writeDataToFile(outputFile);
        logger.info("JMockit: Coverage data written to {}", outputFile.getCanonicalPath());
    }
}
