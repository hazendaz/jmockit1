/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.packages;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.PrintWriter;
import java.util.Comparator;
import java.util.List;

import mockit.coverage.CoveragePercentage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ListWithFilesAndPercentages.
 */
abstract class ListWithFilesAndPercentages {
    /** The output. */
    @NonNull
    protected final PrintWriter output;
    /** The base indent. */
    @NonNull
    private final String baseIndent;
    /** The total items. */
    @NonNegative
    int totalItems;
    /** The covered items. */
    @NonNegative
    int coveredItems;

    /**
     * Instantiates a new list with files and percentages.
     *
     * @param output
     *            the output
     * @param baseIndent
     *            the base indent
     */
    ListWithFilesAndPercentages(@NonNull PrintWriter output, @NonNull String baseIndent) {
        this.output = output;
        this.baseIndent = baseIndent;
    }

    /**
     * Write metrics for each file.
     *
     * @param packageName
     *            the package name
     * @param fileNames
     *            the file names
     */
    final void writeMetricsForEachFile(@Nullable String packageName, @NonNull List<String> fileNames) {
        if (fileNames.isEmpty()) {
            return;
        }

        fileNames.sort(Comparator.naturalOrder());
        totalItems = 0;
        coveredItems = 0;

        for (String fileName : fileNames) {
            writeMetricsForFile(packageName, fileName);
        }
    }

    /**
     * Write row start.
     */
    final void writeRowStart() {
        printIndent();
        output.println("<tr>");
    }

    /**
     * Write row close.
     */
    final void writeRowClose() {
        printIndent();
        output.println("</tr>");
    }

    /**
     * Print indent.
     */
    final void printIndent() {
        output.write(baseIndent);
    }

    /**
     * Write metrics for file.
     *
     * @param packageName
     *            the package name
     * @param fileName
     *            the file name
     */
    protected abstract void writeMetricsForFile(@Nullable String packageName, @NonNull String fileName);

    /**
     * Print coverage percentage.
     *
     * @param covered
     *            the covered
     * @param total
     *            the total
     * @param percentage
     *            the percentage
     */
    final void printCoveragePercentage(@NonNegative int covered, @NonNegative int total, int percentage) {
        printIndent();
        output.write("  <td ");

        if (total > 0) {
            writeRowCellWithCoveragePercentage(covered, total, percentage);
        } else {
            output.write("class='nocode'>N/A");
        }

        output.println("</td>");
    }

    /**
     * Write row cell with coverage percentage.
     *
     * @param covered
     *            the covered
     * @param total
     *            the total
     * @param percentage
     *            the percentage
     */
    private void writeRowCellWithCoveragePercentage(@NonNegative int covered, @NonNegative int total,
            @NonNegative int percentage) {
        output.write("style='background-color:#");
        output.write(CoveragePercentage.percentageColor(covered, total));
        output.write("' title='Items: ");
        output.print(covered);
        output.write('/');
        output.print(total);
        output.write("'>");
        writePercentageValue(covered, total, percentage);
        output.print("%");
    }

    /**
     * Write percentage value.
     *
     * @param covered
     *            the covered
     * @param total
     *            the total
     * @param percentage
     *            the percentage
     */
    private void writePercentageValue(@NonNegative int covered, @NonNegative int total, @NonNegative int percentage) {
        if (percentage < 100) {
            output.print(percentage);
        } else if (covered == total) {
            output.print("100");
        } else {
            output.print(">99");
        }
    }
}
