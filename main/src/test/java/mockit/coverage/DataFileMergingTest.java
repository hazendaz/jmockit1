/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;

import mockit.coverage.data.CoverageData;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class DataFileMergingTest.
 */
final class DataFileMergingTest {
    /** The source file 1. */
    private static final String SOURCE_FILE_1 = "mockit/coverage/DataFileMergingTest.java";
    /** The source file 2. */
    private static final String SOURCE_FILE_2 = "mockit/coverage/AccretionFileTest.java";

    /** The temp dir. */
    @TempDir
    File tempDir;

    /**
     * Instantiates a new data file merging test.
     */
    DataFileMergingTest() {
    }

    /**
     * Merge combines data from multiple input files.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void mergeCombinesDataFromMultipleInputFiles() throws IOException {
        File firstFile = tempDir.toPath().resolve("first.ser").toFile();
        File secondFile = tempDir.toPath().resolve("second.ser").toFile();

        CoverageData firstData = new CoverageData();
        firstData.getOrAddFile(SOURCE_FILE_1, "class");
        firstData.writeDataToFile(firstFile);

        CoverageData secondData = new CoverageData();
        secondData.getOrAddFile(SOURCE_FILE_2, "class");
        secondData.writeDataToFile(secondFile);

        DataFileMerging merging = new DataFileMerging(new String[] { firstFile.getPath(), secondFile.getPath() });
        CoverageData merged = merging.merge();

        assertEquals(2, merged.getFileToFileData().size());
    }

    /**
     * Merge resolves a directory argument to its coverage ser file.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void mergeResolvesADirectoryArgumentToItsCoverageSerFile() throws IOException {
        CoverageData data = new CoverageData();
        data.getOrAddFile(SOURCE_FILE_1, "class");
        data.writeDataToFile(tempDir.toPath().resolve("coverage.ser").toFile());

        DataFileMerging merging = new DataFileMerging(new String[] { tempDir.getPath() });
        CoverageData merged = merging.merge();

        assertTrue(merged.getFileToFileData().containsKey(SOURCE_FILE_1));
    }

    /**
     * Merge ignores blank input paths.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void mergeIgnoresBlankInputPaths() throws IOException {
        File firstFile = tempDir.toPath().resolve("first.ser").toFile();
        CoverageData data = new CoverageData();
        data.getOrAddFile(SOURCE_FILE_1, "class");
        data.writeDataToFile(firstFile);

        DataFileMerging merging = new DataFileMerging(new String[] { "", "   ", firstFile.getPath() });
        CoverageData merged = merging.merge();

        assertEquals(1, merged.getFileToFileData().size());
    }

    /**
     * Merge throws when no input files are found.
     */
    @Test
    void mergeThrowsWhenNoInputFilesAreFound() {
        DataFileMerging merging = new DataFileMerging(
                new String[] { tempDir.toPath().resolve("missing.ser").toString() });

        assertThrows(IllegalArgumentException.class, merging::merge);
    }
}
