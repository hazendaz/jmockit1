/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.lines;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

import mockit.coverage.CallPoint;
import mockit.coverage.CoveragePercentage;
import mockit.coverage.data.PerFileCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class PerFileLineCoverage.
 */
public final class PerFileLineCoverage implements PerFileCoverage {
    /** The serial version uid. */
    private static final long serialVersionUID = 6318915843739466316L;
    /** The no executions yet. */
    private static final int[] NO_EXECUTIONS_YET = {};

    /** The line to line data. */
    @NonNull
    private final Map<Integer, LineCoverageData> lineToLineData = new HashMap<>(128);

    /** The execution counts. */
    @NonNull
    private int[] executionCounts = NO_EXECUTIONS_YET;

    /** The shared line data. */
    @NonNull
    private transient LineCoverageData sharedLineData;

    // Computed on demand:
    /** The last line. */
    @NonNegative
    private int lastLine;
    /** The total segments. */
    private transient int totalSegments;
    /** The covered segments. */
    private transient int coveredSegments;

    /**
     * Instantiates a new per file line coverage.
     */
    public PerFileLineCoverage() {
        sharedLineData = new LineCoverageData();
        initializeCache();
    }

    /**
     * Initialize cache.
     */
    private void initializeCache() {
        totalSegments = coveredSegments = -1;
    }

    /**
     * Read object.
     *
     * @param in
     *            the in
     *
     * @throws IOException
     *             the io exception
     * @throws ClassNotFoundException
     *             the class not found exception
     */
    private void readObject(@NonNull ObjectInputStream in) throws IOException, ClassNotFoundException {
        sharedLineData = new LineCoverageData();
        initializeCache();
        in.defaultReadObject();

        if (executionCounts.length == 0) {
            executionCounts = NO_EXECUTIONS_YET;
        }
    }

    /**
     * Add line.
     *
     * @param line
     *            the line
     */
    public void addLine(@NonNegative int line) {
        if (!lineToLineData.containsKey(line)) {
            lineToLineData.put(line, null);
        }

        if (line > lastLine) {
            // Happens for source files with multiple types, where one is only loaded
            // after another has already executed some code.
            int[] initialExecutionCounts = executionCounts;

            if (initialExecutionCounts != NO_EXECUTIONS_YET && line >= initialExecutionCounts.length) {
                int[] newCounts = new int[line + 30];
                System.arraycopy(initialExecutionCounts, 0, newCounts, 0, initialExecutionCounts.length);
                executionCounts = newCounts;
            }

            lastLine = line;
        }
    }

    /**
     * Get or create line data.
     *
     * @param line
     *            the line
     *
     * @return the line coverage data
     */
    @NonNull
    public LineCoverageData getOrCreateLineData(@NonNegative int line) {
        LineCoverageData lineData = lineToLineData.get(line);

        if (lineData == null) {
            lineData = new LineCoverageData();
            lineToLineData.put(line, lineData);
        }

        return lineData;
    }

    /**
     * Get branch data.
     *
     * @param line
     *            the line
     * @param index
     *            the index
     *
     * @return the branch coverage data
     */
    @NonNull
    public BranchCoverageData getBranchData(@NonNegative int line, @NonNegative int index) {
        LineCoverageData lineData = lineToLineData.get(line);
        return lineData.getBranchData(index);
    }

    /**
     * Mark last line segment as empty.
     *
     * @param line
     *            the line
     */
    public void markLastLineSegmentAsEmpty(@NonNegative int line) {
        LineCoverageData lineData = lineToLineData.get(line);
        lineData.markLastSegmentAsEmpty();
    }

    /**
     * Accepts additional call points.
     *
     * @param line
     *            the line
     *
     * @return true, if successful
     */
    public boolean acceptsAdditionalCallPoints(@NonNegative int line) {
        LineCoverageData lineData = getOrCreateLineData(line);
        return lineData.acceptsAdditionalCallPoints();
    }

    /**
     * Register execution.
     *
     * @param line
     *            the line
     * @param callPoint
     *            the call point
     *
     * @return the int
     */
    @NonNegative
    public int registerExecution(@NonNegative int line, @Nullable CallPoint callPoint) {
        if (executionCounts == NO_EXECUTIONS_YET) {
            executionCounts = new int[lastLine + 1];
        }

        int previousExecutionCount = executionCounts[line]++;

        if (callPoint != null) {
            LineCoverageData lineData = lineToLineData.get(line);
            lineData.registerExecution(callPoint);
        }

        return previousExecutionCount;
    }

    /**
     * Has valid branch.
     *
     * @param line
     *            the line
     * @param branchIndex
     *            the branch index
     *
     * @return true, if successful
     */
    public boolean hasValidBranch(@NonNegative int line, @NonNegative int branchIndex) {
        LineCoverageData lineData = lineToLineData.get(line);
        return lineData.isValidBranch(branchIndex);
    }

    /**
     * Accepts additional call points.
     *
     * @param line
     *            the line
     * @param branchIndex
     *            the branch index
     *
     * @return true, if successful
     */
    public boolean acceptsAdditionalCallPoints(@NonNegative int line, @NonNegative int branchIndex) {
        LineCoverageData lineData = lineToLineData.get(line);
        return lineData.acceptsAdditionalCallPoints(branchIndex);
    }

    /**
     * Register execution.
     *
     * @param line
     *            the line
     * @param branchIndex
     *            the branch index
     * @param callPoint
     *            the call point
     *
     * @return the int
     */
    @NonNegative
    public int registerExecution(@NonNegative int line, @NonNegative int branchIndex, @Nullable CallPoint callPoint) {
        LineCoverageData lineData = lineToLineData.get(line);
        return lineData.registerExecution(branchIndex, callPoint);
    }

    /**
     * Gets the line count.
     *
     * @return the line count
     */
    @NonNegative
    public int getLineCount() {
        return lastLine;
    }

    /**
     * Gets the executable line count.
     *
     * @return the executable line count
     */
    @NonNegative
    public int getExecutableLineCount() {
        return lineToLineData.size();
    }

    /**
     * Has line data.
     *
     * @param line
     *            the line
     *
     * @return true, if successful
     */
    public boolean hasLineData(@NonNegative int line) {
        return executionCounts != NO_EXECUTIONS_YET && lineToLineData.containsKey(line);
    }

    /**
     * Get line data.
     *
     * @param line
     *            the line
     *
     * @return the line coverage data
     */
    @NonNull
    public LineCoverageData getLineData(@NonNegative int line) {
        LineCoverageData data = lineToLineData.get(line);

        if (data == null) {
            data = sharedLineData;
        }

        data.setExecutionCount(executionCounts[line]);
        return data;
    }

    /**
     * Mark line as reachable.
     *
     * @param line
     *            the line
     */
    public void markLineAsReachable(@NonNegative int line) {
        LineCoverageData data = lineToLineData.get(line);

        if (data != null) {
            data.markAsReachable();
        }
    }

    /**
     * Get execution count.
     *
     * @param line
     *            the line
     *
     * @return the int
     */
    public int getExecutionCount(@NonNegative int line) {
        return line < executionCounts.length ? executionCounts[line] : -1;
    }

    @Override
    @NonNegative
    public int getTotalItems() {
        computeValuesIfNeeded();
        return totalSegments;
    }

    @Override
    @NonNegative
    public int getCoveredItems() {
        computeValuesIfNeeded();
        return coveredSegments;
    }

    @Override
    public int getCoveragePercentage() {
        computeValuesIfNeeded();
        return CoveragePercentage.calculate(coveredSegments, totalSegments);
    }

    /**
     * Compute values if needed.
     */
    private void computeValuesIfNeeded() {
        if (totalSegments >= 0) {
            return;
        }
        totalSegments = coveredSegments = 0;

        for (int line = 1, n = lastLine; line <= n; line++) {
            if (lineToLineData.containsKey(line)) {
                LineCoverageData lineData = lineToLineData.get(line);
                int executionCount = executionCounts == NO_EXECUTIONS_YET ? 0 : executionCounts[line];

                if (lineData == null) {
                    totalSegments++;

                    if (executionCount > 0) {
                        coveredSegments++;
                    }
                } else {
                    lineData.setExecutionCount(executionCount);
                    totalSegments += lineData.getNumberOfSegments();
                    coveredSegments += lineData.getNumberOfCoveredSegments();
                }
            }
        }
    }

    /**
     * Get number of segments.
     *
     * @param line
     *            the line
     *
     * @return the int
     */
    @NonNegative
    public int getNumberOfSegments(@NonNegative int line) {
        if (!lineToLineData.containsKey(line)) {
            return 0;
        }

        LineCoverageData lineData = lineToLineData.get(line);
        return lineData == null ? 1 : lineData.getNumberOfSegments();
    }

    /**
     * Get number of branching sources and targets.
     *
     * @param line
     *            the line
     *
     * @return the int
     */
    @NonNegative
    public int getNumberOfBranchingSourcesAndTargets(@NonNegative int line) {
        LineCoverageData lineData = lineToLineData.get(line);

        if (lineData == null) {
            return 0;
        }

        return lineData.getNumberOfBranchingSourcesAndTargets();
    }

    /**
     * Merge information.
     *
     * @param previousCoverage
     *            the previous coverage
     */
    public void mergeInformation(@NonNull PerFileLineCoverage previousCoverage) {
        Map<Integer, LineCoverageData> previousInfo = previousCoverage.lineToLineData;
        boolean previousRunHadLinesExecuted = previousCoverage.executionCounts.length > 0;

        for (Entry<Integer, LineCoverageData> lineAndInfo : lineToLineData.entrySet()) {
            Integer line = lineAndInfo.getKey();
            LineCoverageData previousLineInfo = previousInfo.get(line);

            if (previousLineInfo != null) {
                LineCoverageData lineInfo = lineAndInfo.getValue();

                if (lineInfo == null) {
                    lineInfo = new LineCoverageData();
                    lineAndInfo.setValue(lineInfo);
                }

                lineInfo.addCountsFromPreviousTestRun(previousLineInfo);

                if (previousRunHadLinesExecuted) {
                    createExecutionCountsArrayIfNeeded(previousCoverage);
                    executionCounts[line] += previousCoverage.executionCounts[line];
                }
            }
        }

        for (Entry<Integer, LineCoverageData> lineAndInfo : previousInfo.entrySet()) {
            Integer line = lineAndInfo.getKey();

            if (!lineToLineData.containsKey(line)) {
                LineCoverageData previousLineInfo = lineAndInfo.getValue();
                lineToLineData.put(line, previousLineInfo);

                if (previousRunHadLinesExecuted) {
                    createExecutionCountsArrayIfNeeded(previousCoverage);
                    executionCounts[line] = previousCoverage.executionCounts[line];
                }
            }
        }
    }

    /**
     * Create execution counts array if needed.
     *
     * @param previousCoverage
     *            the previous coverage
     */
    private void createExecutionCountsArrayIfNeeded(@NonNull PerFileLineCoverage previousCoverage) {
        if (executionCounts == NO_EXECUTIONS_YET) {
            executionCounts = new int[previousCoverage.executionCounts.length];
        }
    }
}
