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
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.IntStream;

import mockit.coverage.data.CoverageData;
import mockit.coverage.lines.PerFileLineCoverage;
import mockit.internal.startup.Startup;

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
        // The current build's classes are on the child class path even before Maven packages the agent.
        Manifest manifest = new Manifest();
        Attributes attributes = manifest.getMainAttributes();
        attributes.putValue("Manifest-Version", "1.0");
        attributes.putValue("Premain-Class", Startup.class.getName());
        attributes.putValue("Can-Redefine-Classes", "true");
        attributes.putValue("Can-Retransform-Classes", "true");
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(dir.resolve("agent.jar")), manifest)) {
            jar.finish();
        }
        String program = "otherTests.coverage.StandaloneProgram";
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-javaagent:agent.jar=coverage",
                "-Dcoverage-classes=" + program, "-Dcoverage-output=" + format));
        command.addAll(List.of(properties));
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), program));
        Path log = dir.resolve("child.log");
        Process child = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        try {
            assertTrue(child.waitFor(45, TimeUnit.SECONDS), "Coverage JVM timed out");
            String output = Files.readString(log);
            assertEquals(0, child.exitValue(), output);
            return output;
        } finally {
            child.destroyForcibly();
        }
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
}
