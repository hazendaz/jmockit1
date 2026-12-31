/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.lines;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mockit.asm.controlFlow.Label;
import mockit.coverage.CallPoint;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Coverage data gathered for a single executable line of code in a source file.
 */
public final class LineCoverageData extends LineSegmentData {
    /** The serial version uid. */
    private static final long serialVersionUID = -6233980722802474992L;

    // Static data:
    /** The branches. */
    @NonNull
    private List<BranchCoverageData> branches;
    /** The segments. */
    @NonNegative
    private transient int segments;

    /**
     * Instantiates a new line coverage data.
     */
    LineCoverageData() {
        branches = List.of();
    }

    /**
     * Add branching point.
     *
     * @param jumpSource
     *            the jump source
     * @param jumpTarget
     *            the jump target
     *
     * @return the int
     */
    @NonNegative
    public synchronized int addBranchingPoint(@NonNull Label jumpSource, @NonNull Label jumpTarget) {
        int initialIndex = branches.size();

        if (initialIndex == 0) {
            branches = new ArrayList<>(4);
        }

        branches.add(new BranchCoverageData(jumpSource));
        branches.add(new BranchCoverageData(jumpTarget));
        return initialIndex;
    }

    /**
     * Mark last segment as empty.
     */
    synchronized void markLastSegmentAsEmpty() {
        BranchCoverageData lastBranch = branches.get(branches.size() - 1);
        lastBranch.markAsEmpty();
    }

    /**
     * No branches yet.
     *
     * @return true, if successful
     */
    private boolean noBranchesYet() {
        return branches.isEmpty();
    }

    /**
     * Get branch data.
     *
     * @param index
     *            the index
     *
     * @return the branch coverage data
     */
    @NonNull
    public synchronized BranchCoverageData getBranchData(@NonNegative int index) {
        return branches.get(index);
    }

    /**
     * Accepts additional call points.
     *
     * @param branchIndex
     *            the branch index
     *
     * @return true, if successful
     */
    synchronized boolean acceptsAdditionalCallPoints(@NonNegative int branchIndex) {
        BranchCoverageData data = branches.get(branchIndex);
        return data.acceptsAdditionalCallPoints();
    }

    /**
     * Register execution.
     *
     * @param branchIndex
     *            the branch index
     * @param callPoint
     *            the call point
     *
     * @return the int
     */
    @NonNegative
    synchronized int registerExecution(@NonNegative int branchIndex, @Nullable CallPoint callPoint) {
        BranchCoverageData data = branches.get(branchIndex);
        return data.registerExecution(callPoint);
    }

    /**
     * Contains branches.
     *
     * @return true, if successful
     */
    public boolean containsBranches() {
        return !noBranchesYet();
    }

    /**
     * Gets the branches.
     *
     * @return the branches
     */
    @NonNull
    public List<BranchCoverageData> getBranches() {
        return branches;
    }

    /**
     * Is valid branch.
     *
     * @param branchIndex
     *            the branch index
     *
     * @return true, if successful
     */
    synchronized boolean isValidBranch(@NonNegative int branchIndex) {
        return branches.get(branchIndex) != BranchCoverageData.INVALID;
    }

    /**
     * Gets the number of segments.
     *
     * @return the number of segments
     */
    @NonNegative
    public int getNumberOfSegments() {
        int previouslyCounted = segments;

        if (previouslyCounted > 0) {
            return previouslyCounted;
        }

        int n = branches.size();
        int count = 1;

        for (int targetBranchIndex = 1; targetBranchIndex < n; targetBranchIndex += 2) {
            BranchCoverageData targetBranch = branches.get(targetBranchIndex);
            int targetLine = targetBranch.getLine();

            if (targetLine > 0) {
                BranchCoverageData sourceBranch = branches.get(targetBranchIndex - 1);
                int sourceLine = sourceBranch.getLine();

                if (targetLine == sourceLine) {
                    count++;
                }

                if (!targetBranch.isEmpty()) {
                    count++;
                }
            }
        }

        segments = count;
        return count;
    }

    /**
     * Gets the number of covered segments.
     *
     * @return the number of covered segments
     */
    @NonNegative
    public int getNumberOfCoveredSegments() {
        int segmentsCovered = isCovered() ? 1 : 0;
        int n = branches.size();

        if (n == 0) {
            return segmentsCovered;
        }

        for (int sourceBranchIndex = 0; sourceBranchIndex < n; sourceBranchIndex += 2) {
            BranchCoverageData sourceBranch = branches.get(sourceBranchIndex);
            BranchCoverageData targetBranch = branches.get(sourceBranchIndex + 1);

            if (sourceBranch.isCovered() && !targetBranch.isEmpty()) {
                segmentsCovered++;
            }

            if (targetBranch.isCovered()) {
                int targetLine = targetBranch.getLine();

                if (targetLine == sourceBranch.getLine()) {
                    segmentsCovered++;
                }
            }
        }

        return segmentsCovered;
    }

    /**
     * Gets the number of branching sources and targets.
     *
     * @return the number of branching sources and targets
     */
    @NonNegative
    public int getNumberOfBranchingSourcesAndTargets() {
        int n = branches.size();

        if (n == 0) {
            return 0;
        }

        int count = 0;

        for (int sourceBranchIndex = 0; sourceBranchIndex < n; sourceBranchIndex += 2) {
            BranchCoverageData sourceBranch = branches.get(sourceBranchIndex);

            if (!sourceBranch.isEmpty()) {
                count++;
            }

            count++;
        }

        return count;
    }

    /**
     * Gets the number of covered branching sources and targets.
     *
     * @return the number of covered branching sources and targets
     */
    @NonNegative
    public int getNumberOfCoveredBranchingSourcesAndTargets() {
        int n = branches.size();

        if (n == 0) {
            return 0;
        }

        int sourcesAndTargetsCovered = 0;

        for (int sourceBranchIndex = 0; sourceBranchIndex < n; sourceBranchIndex += 2) {
            BranchCoverageData sourceBranch = branches.get(sourceBranchIndex);
            BranchCoverageData targetBranch = branches.get(sourceBranchIndex + 1);

            if (sourceBranch.isCovered()) {
                sourcesAndTargetsCovered++;
            }

            // A cross-line jump has no extra source segment, but still has a measurable taken edge.
            if (targetBranch.getExecutionCount() > 0
                    || (targetBranch.isCovered() && targetBranch.getLine() == sourceBranch.getLine())) {
                sourcesAndTargetsCovered++;
            }
        }

        return sourcesAndTargetsCovered;
    }

    /**
     * Add counts from previous test run.
     *
     * @param previousData
     *            the previous data
     */
    void addCountsFromPreviousTestRun(@NonNull LineCoverageData previousData) {
        addExecutionCountAndCallPointsFromPreviousTestRun(previousData);

        if (branches.isEmpty() && previousData.containsBranches()) {
            branches = new ArrayList<>(previousData.branches.size());
            for (BranchCoverageData branch : previousData.branches) {
                branches.add(new BranchCoverageData(branch));
            }
            segments = 0;
        } else if (hasSameBranchLayout(previousData)) {
            for (int i = 0; i < branches.size(); i++) {
                branches.get(i).addExecutionCountAndCallPointsFromPreviousTestRun(previousData.branches.get(i));
            }
        }
    }

    /**
     * Has same branch layout.
     *
     * @param previous
     *            the previous
     *
     * @return true, if successful
     */
    private boolean hasSameBranchLayout(LineCoverageData previous) {
        if (branches.size() != previous.branches.size()) {
            return false;
        }
        for (int i = 0; i < branches.size(); i++) {
            BranchCoverageData current = branches.get(i);
            BranchCoverageData other = previous.branches.get(i);
            if (current.getLine() != other.getLine() || current.isEmpty() != other.isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
