/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.lineCoverage;

import static java.lang.Character.isWhitespace;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;

import mockit.coverage.CallPoint;
import mockit.coverage.lines.BranchCoverageData;
import mockit.coverage.lines.LineCoverageData;
import mockit.coverage.lines.LineSegmentData;
import mockit.coverage.reporting.ListOfCallPoints;
import mockit.coverage.reporting.parsing.LineElement;
import mockit.coverage.reporting.parsing.LineParser;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class LineSegmentsFormatter.
 */
final class LineSegmentsFormatter {
    /** The list of call points. */
    @Nullable
    private final ListOfCallPoints listOfCallPoints;
    /** The formatted line. */
    @NonNull
    private final StringBuilder formattedLine;

    // Helper fields:
    /** The line number. */
    private int lineNumber;
    /** The segment index. */
    @NonNegative
    private int segmentIndex;
    /** The element. */
    @Nullable
    private LineElement element;

    /**
     * Instantiates a new line segments formatter.
     *
     * @param withCallPoints
     *            the with call points
     * @param formattedLine
     *            the formatted line
     */
    LineSegmentsFormatter(boolean withCallPoints, @NonNull StringBuilder formattedLine) {
        listOfCallPoints = withCallPoints ? new ListOfCallPoints() : null;
        this.formattedLine = formattedLine;
    }

    /**
     * Format segments.
     *
     * @param lineParser
     *            the line parser
     * @param lineData
     *            the line data
     */
    void formatSegments(@NonNull LineParser lineParser, @NonNull LineCoverageData lineData) {
        lineNumber = lineParser.getNumber();

        List<BranchCoverageData> branchData = lineData.getBranches();
        int numSegments = lineData.getNumberOfSegments();

        element = lineParser.getInitialElement().appendUntilNextCodeElement(formattedLine);

        segmentIndex = 0;
        appendUntilNextBranchingPoint(lineData);

        while (element != null && segmentIndex < numSegments) {
            LineSegmentData segmentData = segmentIndex == 0 ? lineData : branchData.get(segmentIndex - 1);
            element = element.appendUntilNextCodeElement(formattedLine);
            appendUntilNextBranchingPoint(segmentData);
        }

        if (element != null) {
            element.appendAllBefore(formattedLine, null);
        }

        formattedLine.append("</pre>");

        if (listOfCallPoints != null) {
            formattedLine.append(listOfCallPoints.getContents());
        }
    }

    /**
     * Append until next branching point.
     *
     * @param segmentData
     *            the segment data
     */
    private void appendUntilNextBranchingPoint(@NonNull LineSegmentData segmentData) {
        if (element != null) {
            LineElement firstElement = element;
            element = element.findNextBranchingPoint();

            appendToFormattedLine(segmentData, firstElement);

            if (element != null && element.isBranchingElement()) {
                formattedLine.append(element.getText());
                element = element.getNext();
            }
        }
    }

    /**
     * Append to formatted line.
     *
     * @param segmentData
     *            the segment data
     * @param firstElement
     *            the first element
     */
    private void appendToFormattedLine(@NonNull LineSegmentData segmentData, @NonNull LineElement firstElement) {
        if (firstElement != element) {
            appendStartTag(segmentData);
            firstElement.appendAllBefore(formattedLine, element);
            appendEndTag(segmentData);

            segmentIndex++;
        }
    }

    /**
     * Append start tag.
     *
     * @param segmentData
     *            the segment data
     */
    private void appendStartTag(@NonNull LineSegmentData segmentData) {
        formattedLine.append("<span id='l").append(lineNumber).append('s').append(segmentIndex);
        formattedLine.append("' title='Executions: ").append(segmentData.getExecutionCount()).append("' ");

        if (segmentData.isCovered()) {
            if (segmentData.containsCallPoints()) {
                formattedLine.append("class='cvd cp' onclick='sh(this,").append(segmentIndex).append(")'>");
            } else {
                formattedLine.append("class='cvd'>");
            }
        } else {
            formattedLine.append("class='uncvd'>");
        }
    }

    /**
     * Append end tag.
     *
     * @param segmentData
     *            the segment data
     */
    private void appendEndTag(@NonNull LineSegmentData segmentData) {
        int i = formattedLine.length() - 1;

        while (isWhitespace(formattedLine.charAt(i))) {
            i--;
        }

        formattedLine.insert(i + 1, "</span>");

        if (listOfCallPoints != null) {
            List<CallPoint> callPoints = segmentData.getCallPoints();
            listOfCallPoints.insertListOfCallPoints(callPoints);
        }
    }
}
