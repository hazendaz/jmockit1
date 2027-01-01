/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import mockit.coverage.data.CoverageData;
import mockit.coverage.lines.PerFileLineCoverage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

/**
 * The Class OutputFileGeneratorTest.
 */
@ResourceLock(Resources.SYSTEM_PROPERTIES)
final class OutputFileGeneratorTest {
    /** The directory. */
    @TempDir
    Path directory;

    /** The previous. */
    private final Map<String, String> previous = new HashMap<>();

    /**
     * Instantiates a new output file generator test.
     */
    OutputFileGeneratorTest() {
    }

    /**
     * Configure.
     *
     * @param property
     *            the property
     * @param value
     *            the value
     */
    private void configure(String property, String value) {
        String key = "coverage-" + property;
        if (!previous.containsKey(key)) {
            previous.put(key, System.getProperty(key));
        }
        System.setProperty(key, value);
    }

    /**
     * Restore configuration.
     */
    @AfterEach
    void restoreConfiguration() {
        previous.forEach((key, value) -> {
            if (value == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, value);
            }
        });
    }

    /**
     * Recognizes formats and separators.
     */
    @Test
    void recognizesFormatsAndSeparators() {
        for (String format : new String[] { "", "html", "html-nocp", "serial", "serial-append", "xml" }) {
            configure("output", format);
            OutputFileGenerator generator = new OutputFileGenerator();
            assertTrue(generator.isOutputToBeGenerated(), format);
            assertFalse(generator.isWithCallPoints(), format);
        }
        configure("output", "serial, xml html-cp");
        assertTrue(new OutputFileGenerator().isWithCallPoints());
        configure("output", "unknown");
        assertFalse(new OutputFileGenerator().isOutputToBeGenerated());
    }

    /**
     * Aggregate can omit source pages or search multiple directories.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void aggregateCanOmitSourcePagesOrSearchMultipleDirectories() throws IOException {
        Path output = directory.resolve("report");
        Path source = Files.createDirectory(directory.resolve("source"));
        Files.writeString(source.resolve("Sample.java"), "class Sample {}");
        Path input = directory.resolve("coverage.ser");
        CoverageData data = new CoverageData();
        PerFileLineCoverage lines = data.getOrAddFile("Sample.java", "cls").lineCoverageInfo;
        lines.addLine(1);
        lines.registerExecution(1, null);
        data.writeDataToFile(input.toFile());
        String[] inputs = { input.toString() };
        configure("outputDir", output.toString());
        configure("output", "html");
        configure("srcDirs", "");
        new OutputFileGenerator().generateAggregateReportFromInputFiles(inputs);
        assertTrue(Files.readString(output.resolve("index.html")).contains("100%"));
        assertFalse(Files.exists(output.resolve("Sample.html")));

        configure("output", "html-cp");
        configure("srcDirs", output + ", " + source);
        new OutputFileGenerator().generateAggregateReportFromInputFiles(inputs);
        assertTrue(Files.readString(output.resolve("Sample.html")).contains("Sample"));
        configure("srcDirs", directory.resolve("missing").toString());
        assertThrows(IllegalStateException.class,
                () -> new OutputFileGenerator().generateAggregateReportFromInputFiles(inputs));
    }

    /**
     * Either setting can activate coverage and either can disable it.
     */
    @Test
    void eitherSettingCanActivateCoverageAndEitherCanDisableIt() {
        configure("output", "xml");
        assertTrue(CodeCoverage.active());
        configure("classes", "none");
        assertFalse(CodeCoverage.active());
        configure("classes", "shop.*");
        configure("output", "none");
        assertFalse(CodeCoverage.active());
        System.clearProperty("coverage-output");
        assertTrue(CodeCoverage.active());
        System.clearProperty("coverage-classes");
        assertFalse(CodeCoverage.active());
    }
}
