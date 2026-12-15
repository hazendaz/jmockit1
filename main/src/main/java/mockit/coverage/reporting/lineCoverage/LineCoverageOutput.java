/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.lineCoverage;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.PrintWriter;

import mockit.coverage.lines.PerFileLineCoverage;
import mockit.coverage.reporting.parsing.LineParser;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class LineCoverageOutput.
 */
public final class LineCoverageOutput {
    /** The output. */
    @NonNull
    private final PrintWriter output;
    /** The line coverage data. */
    @NonNull
    private final PerFileLineCoverage lineCoverageData;
    /** The line coverage formatter. */
    @NonNull
    private final LineCoverageFormatter lineCoverageFormatter;

    /**
     * Instantiates a new line coverage output.
     *
     * @param output
     *            the output
     * @param lineCoverageData
     *            the line coverage data
     * @param withCallPoints
     *            the with call points
     */
    public LineCoverageOutput(@NonNull PrintWriter output, @NonNull PerFileLineCoverage lineCoverageData,
            boolean withCallPoints) {
        this.output = output;
        this.lineCoverageData = lineCoverageData;
        lineCoverageFormatter = new LineCoverageFormatter(withCallPoints);
    }

    /**
     * Write line with coverage info.
     *
     * @param lineParser
     *            the line parser
     *
     * @return true, if successful
     */
    public boolean writeLineWithCoverageInfo(@NonNull LineParser lineParser) {
        int line = lineParser.getNumber();

        if (!lineCoverageData.hasLineData(line)) {
            return false;
        }

        int lineExecutionCount = lineCoverageData.getExecutionCount(line);

        if (lineExecutionCount < 0) {
            return false;
        }

        writeLineExecutionCount(lineExecutionCount);
        writeExecutableCode(lineParser);
        return true;
    }

    /**
     * Write line execution count.
     *
     * @param lineExecutionCount
     *            the line execution count
     */
    private void writeLineExecutionCount(@NonNegative int lineExecutionCount) {
        output.write("<td class='ct'>");
        output.print(lineExecutionCount);
        output.println("</td>");
    }

    /**
     * Write executable code.
     *
     * @param lineParser
     *            the line parser
     */
    private void writeExecutableCode(@NonNull LineParser lineParser) {
        String formattedLine = lineCoverageFormatter.format(lineParser, lineCoverageData);
        output.write("      <td>");
        output.write(formattedLine);
        output.println("</td>");
    }
}
