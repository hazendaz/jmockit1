/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.List;

import javax.tools.ToolProvider;
import javax.xml.parsers.DocumentBuilderFactory;

import mockit.AgentProcess;
import mockit.coverage.data.CoverageData;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Element;

/**
 * The Class StandaloneMergeTest.
 */
class StandaloneMergeTest {
    /** The dir. */
    @TempDir
    Path dir;
    /** The condition. */
    private int condition;

    /**
     * Instantiates a new standalone merge test.
     */
    StandaloneMergeTest() {
    }

    /**
     * Append counts distinct edges to the same destination.
     *
     * @param classes
     *            the classes
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void appendCountsDistinctEdgesToTheSameDestination(@TempDir Path classes) throws Exception {
        Path source = Files.createDirectories(dir.resolve("src/fixture")).resolve("BranchProgram.java");
        try (var in = getClass().getResourceAsStream("/fixtures/BranchProgram.java")) {
            Files.copy(in, source);
        }
        var lines = Files.readAllLines(source);
        condition = (int) lines.stream().takeWhile(line -> !line.contains("if (")).count() + 1;
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-g", "-proc:none", "-d",
                classes.toString(), source.toString()));

        // The explicit constructor contributes two executable lines that main never calls.
        run(classes, "serial", true, true);
        checkReport(1, 0, 2, 6);
        run(classes, "serial-append", true, false);
        checkReport(1, 1, 3, 9);
        run(classes, "serial-append", false, false);
        checkReport(1, 2, 4, 9);

        // A changed build must not inherit hits. Losing the source must also retire the old HTML page.
        Path bytecode = classes.resolve("fixture/BranchProgram.class");
        Files.setLastModifiedTime(bytecode,
                FileTime.fromMillis(Files.getLastModifiedTime(bytecode).toMillis() - 10000));
        Files.delete(source);
        run(classes, "serial-append", false, false);
        checkReport(0, 1, 1, 5);
        assertFalse(Files.exists(dir.resolve("report/fixture/BranchProgram.html")));
    }

    /**
     * Run.
     *
     * @param classes
     *            the classes
     * @param format
     *            the format
     * @param enabled
     *            the enabled
     * @param left
     *            the left
     *
     * @throws Exception
     *             the exception
     */
    private void run(Path classes, String format, boolean enabled, boolean left) throws Exception {
        String output = AgentProcess.run(dir, "fixture.BranchProgram", "=coverage",
                List.of("-Dcoverage-output=" + format + ",xml,html", "-Dcoverage-srcDirs=src",
                        "-Dcoverage-outputDir=report", "-Dcoverage-classes=fixture.BranchProgram",
                        "-Denabled=" + enabled, "-Dleft=" + left),
                classes + File.pathSeparator + System.getProperty("java.class.path"));
        assertFalse(output.contains("failed to generate coverage output"), output);
    }

    /**
     * Check report.
     *
     * @param left
     *            the left
     * @param right
     *            the right
     * @param edges
     *            the edges
     * @param covered
     *            the covered
     *
     * @throws Exception
     *             the exception
     */
    private void checkReport(int left, int right, int edges, int covered) throws Exception {
        Path report = dir.resolve("report");
        var data = CoverageData.readDataFromFile(report.resolve("coverage.ser").toFile()).getFileToFileData()
                .get("fixture/BranchProgram.java");
        var lines = data.lineCoverageInfo;
        assertEquals(left + right, lines.getExecutionCount(condition));
        assertEquals(left, lines.getExecutionCount(condition + 1));
        assertEquals(right, lines.getExecutionCount(condition + 4));
        assertEquals(4, lines.getNumberOfBranchingSourcesAndTargets(condition));
        assertEquals(edges, lines.getLineData(condition).getNumberOfCoveredBranchingSourcesAndTargets());
        assertEquals(2, data.dataCoverageInfo.getTotalItems());
        assertEquals(left > 0 && right > 0 ? 2 : 1, data.dataCoverageInfo.getCoveredItems());
        assertEquals(covered, data.getCoveredItems());
        assertEquals(11, data.getTotalItems());

        var xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(report.resolve("coverage.xml").toFile());
        var entries = xml.getElementsByTagName("lineToCover");
        var byLine = new HashMap<Integer, Element>();
        for (int i = 0; i < entries.getLength(); i++) {
            Element entry = (Element) entries.item(i);
            byLine.put(Integer.valueOf(entry.getAttribute("lineNumber")), entry);
        }
        assertEquals(lines.getExecutableLineCount(), byLine.size());
        assertEquals("4", byLine.get(condition).getAttribute("branchesToCover"));
        assertEquals(Integer.toString(edges), byLine.get(condition).getAttribute("coveredBranches"));
        assertEquals(Boolean.toString(left > 0), byLine.get(condition + 1).getAttribute("covered"));
        assertEquals(Boolean.toString(right > 0), byLine.get(condition + 4).getAttribute("covered"));

        String index = Files.readString(report.resolve("index.html"));
        assertTrue(index.contains("Items: " + covered + "/11"));
        boolean hasSource = Files.exists(dir.resolve("src/fixture/BranchProgram.java"));
        assertEquals(hasSource, index.contains("href='fixture/BranchProgram.html'"));
        for (String name : List.of("left", "right")) {
            int hits = name.equals("left") ? left : right;
            var field = data.dataCoverageInfo.getStaticFieldData("BranchProgram." + name);
            assertEquals(hits, field.getReadCount());
            assertEquals(hits, field.getWriteCount());
            if (hasSource) {
                String html = Files.readString(report.resolve("fixture/BranchProgram.html"));
                assertTrue(html.contains("Reads: " + hits + " Writes: " + hits + "'>" + name + "</span>"));
            }
        }
    }
}
