/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.coverage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import mockit.asm.controlFlow.Label;
import mockit.coverage.CallPoint;
import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.dataItems.PerFileDataCoverage;
import mockit.coverage.lines.PerFileLineCoverage;
import mockit.coverage.reporting.CoverageReport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class CoverageReportTest.
 */
final class CoverageReportTest {
    /** The directory. */
    @TempDir
    Path directory;

    /** The data. */
    private final CoverageData data = new CoverageData();

    /**
     * Instantiates a new coverage report test.
     */
    CoverageReportTest() {
    }

    /**
     * Annotates branches fields and calling tests.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void annotatesBranchesFieldsAndCallingTests() throws IOException {
        Path source = Files.createDirectories(directory.resolve("src/example/shop"));
        Files.writeString(source.resolve("Order.java"),
                String.join("\n", "package example.shop;", "import java.util.List;", "import java.util.Map;", "",
                        "/* Order", " * details */", "public class Order {", "    static int count;",
                        "    private int price;", "    boolean valid(int limit) {", "        // Compare the price",
                        "        return price > 0 && price < limit;", "    }", "    String label() {",
                        "        return \"<order>&\"; // display name", "    }", "}"));
        FileCoverageData order = data.getOrAddFile("example/shop/Order.java", "class");
        PerFileDataCoverage fields = order.dataCoverageInfo;
        fields.addField("Order", "count", true);
        fields.addField("Order", "price", false);
        fields.registerAssignmentToStaticField("Order.count");
        fields.registerReadOfStaticField("Order.count");
        fields.registerAssignmentToInstanceField(this, "Order.price");

        PerFileLineCoverage lines = order.lineCoverageInfo;
        lines.addLine(12);
        lines.addLine(15);
        Label sourceLabel = new Label();
        Label target = new Label();
        sourceLabel.line = target.line = 12;
        int branch = lines.getOrCreateLineData(12).addBranchingPoint(sourceLabel, target);
        CallPoint point = CallPointTest.captureCallPoint();
        lines.registerExecution(12, point);
        lines.registerExecution(12, branch, point);

        Path output = directory.resolve("report");
        String[] roots = { directory.resolve("src").toString() };
        new CoverageReport(output.toString(), false, roots, data, true).generate();

        String index = Files.readString(output.resolve("index.html"));
        assertTrue(index.contains("example/shop/Order.html"), index);
        String page = Files.readString(output.resolve("example/shop/Order.html"));
        assertTrue(page.contains("../../source.css"), page);
        assertTrue(page.contains("static cvd"), page);
        assertTrue(page.contains("instance uncvd"), page);
        assertTrue(page.contains("l12s0"), page);
        assertTrue(page.contains("annotatesBranchesFieldsAndCallingTests"), page);
        assertFalse(page.contains("<order>"));
        assertTrue(Files.exists(output.resolve("coverage.js")));
    }

    /**
     * Removes stale pages when source disappears.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void removesStalePagesWhenSourceDisappears() throws IOException {
        Path source = Files.createDirectory(directory.resolve("src"));
        Path output = directory.resolve("report");
        Path file = source.resolve("Example.java");
        Files.writeString(file, "class Example {}");
        data.getOrAddFile("Example.java", "class").lineCoverageInfo.addLine(1);
        data.getOrAddFile("missing/Other.java", "interface");
        String[] roots = { source.toString() };
        new CoverageReport(output.toString(), false, roots, data, false).generate();
        assertTrue(Files.exists(output.resolve("Example.html")));
        Files.delete(file);
        new CoverageReport(output.toString(), false, roots, data, false).generate();
        assertFalse(Files.exists(output.resolve("Example.html")));
        assertTrue(Files.readString(output.resolve("index.html")).contains("Example.java"));
    }

    /**
     * Summary only shows covered and missed files without source pages.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void summaryOnlyShowsCoveredAndMissedFilesWithoutSourcePages() throws IOException {
        PerFileLineCoverage hit = data.getOrAddFile("app/Hit.java", "class").lineCoverageInfo;
        hit.addLine(1);
        hit.registerExecution(1, null);
        data.getOrAddFile("app/Miss.java", "class").lineCoverageInfo.addLine(1);
        new CoverageReport(directory.toString(), false, null, data, false).generate();
        String index = Files.readString(directory.resolve("index.html"));
        assertTrue(index.contains("50%"), index);
        assertTrue(index.contains("Hit.java"));
        assertTrue(index.contains("Miss.java"));
        assertFalse(Files.exists(directory.resolve("app/Hit.html")));
    }
}
