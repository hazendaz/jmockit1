/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import mockit.AgentProcess;
import mockit.coverage.data.CoverageData;
import mockit.coverage.lines.PerFileLineCoverage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class StandaloneCoverageTest.
 */
class StandaloneCoverageTest {
    /** The dir. */
    @TempDir
    Path dir;

    /**
     * Instantiates a new standalone coverage test.
     */
    StandaloneCoverageTest() {
    }

    /**
     * Run.
     *
     * @param format
     *            the format
     * @param properties
     *            the properties
     *
     * @return the string
     *
     * @throws Exception
     *             the exception
     */
    private String run(String format, String... properties) throws Exception {
        String program = "otherTests.coverage.StandaloneProgram";
        List<String> settings = new ArrayList<>(
                List.of("-Dcoverage-classes=" + program, "-Dcoverage-output=" + format));
        settings.addAll(List.of(properties));
        return AgentProcess.run(dir, program, "=coverage", settings);
    }

    /**
     * Standalone reports and append.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void invalidAndEmptyChecksLeaveAFailureMarker() throws Exception {
        Path marker = dir.resolve("coverage.check.failed");
        for (String invalid : List.of("abc", "-1", "101", "pkg:", "0;", "missing:50", "a:2:3")) {
            String output = run("xml", "-Dcoverage-check=" + invalid);
            assertTrue(Files.exists(marker), output);
            Files.delete(marker);
        }
        String output = run("xml", "-Dcoverage-check=missing:50", "-Dcoverage-allowEmpty=true");
        assertFalse(Files.exists(marker), output);
        output = run("xml", "-Dcoverage-excludes=otherTests.coverage.*", "-Dcoverage-check=perFile:50");
        assertTrue(Files.exists(marker), output);
    }

    /**
     * Standalone reports and append.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void standaloneReportsAndAppend() throws Exception {
        String output = run("xml,serial", "-Dcoverage-check=100");
        Path marker = dir.resolve("coverage.check.failed");
        assertTrue(Files.exists(marker), output);
        assertTrue(Files.readString(dir.resolve("coverage.xml")).contains("StandaloneProgram.java"));
        assertEquals(1, runs());
        output = run("serial-append", "-Dcoverage-check=0");
        assertFalse(Files.exists(marker), output);
        assertEquals(2, runs());
    }

    /**
     * Runs.
     *
     * @return the int
     *
     * @throws Exception
     *             the exception
     */
    private int runs() throws Exception {
        CoverageData data = CoverageData.readDataFromFile(dir.resolve("coverage.ser").toFile());
        PerFileLineCoverage lines = data.getFileToFileData()
                .get("otherTests/coverage/StandaloneProgram.java").lineCoverageInfo;
        return IntStream.rangeClosed(1, lines.getLineCount()).map(lines::getExecutionCount).max().orElseThrow();
    }

    /**
     * Report failure cannot bypass the build check.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void reportFailureCannotBypassTheBuildCheck() throws Exception {
        Files.createFile(dir.resolve("blocked"));
        String output = run("xml", "-Dcoverage-outputDir=blocked", "-Dcoverage-check=100");
        assertTrue(output.contains("failed to generate coverage output"), output);
        assertTrue(output.contains("minimum coverage percentages not reached"), output);
        assertTrue(Files.exists(dir.resolve("coverage.check.failed")), output);
        Files.delete(dir.resolve("blocked"));
        output = run("xml", "-Dcoverage-outputDir=blocked", "-Dcoverage-check=0");
        assertTrue(Files.exists(dir.resolve("blocked/coverage.xml")), output);
        assertFalse(Files.exists(dir.resolve("coverage.check.failed")), output);
    }

    /**
     * Maven marker remains independent of explicit reports.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void mavenMarkerRemainsIndependentOfExplicitReports() throws Exception {
        String output = run("xml", "-Dbasedir=.", "-Dcoverage-outputDir=reports/sub", "-Dcoverage-check=100");
        assertTrue(Files.exists(dir.resolve("target/coverage.check.failed")), output);
        assertTrue(Files.exists(dir.resolve("reports/sub/coverage.xml")), output);
    }

    /**
     * Call points identify both callers and repeated coverage is redundant.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void callPointsIdentifyBothCallersAndRepeatedCoverageIsRedundant() throws Exception {
        String program = "otherTests.coverage.CallPointProgram";
        String output = AgentProcess.run(dir, program, "=coverage",
                List.of("-Dcoverage-classes=" + program + "\\$Counter", "-Dcoverage-redundancy=true",
                        "-Dcoverage-output=html-cp", "-Dcoverage-outputDir=report",
                        "-Dcoverage-srcDirs=" + Path.of("src/test/java").toAbsolutePath()));
        assertTrue(output.contains("redundancy verified"), output);
        String html = Files.readString(dir.resolve("report/otherTests/coverage/CallPointProgram.html"));
        assertTrue(html.contains("firstCaller"), html);
        assertTrue(html.contains("secondCaller"), html);
    }

    /**
     * Discovers nested source roots without using build output.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void discoversNestedSourceRootsWithoutUsingBuildOutput() throws Exception {
        Path source = Path.of("otherTests/coverage/StandaloneProgram.java");
        for (String root : List.of("module/src/main/java", "build/src")) {
            Path destination = dir.resolve(root).resolve(source);
            Files.createDirectories(destination.getParent());
            Files.copy(Path.of("src/test/java").resolve(source), destination);
        }
        Files.writeString(dir.resolve("module/src/main/notes.txt"), "metadata");
        String output = run("html", "-Dcoverage-outputDir=report");
        Path page = dir.resolve("report/otherTests/coverage/StandaloneProgram.html");
        assertTrue(Files.exists(page), output);
        String html = Files.readString(page);
        assertTrue(html.contains("StandaloneProgram"), html);
        assertTrue(html.contains("module"), html);
    }
}
