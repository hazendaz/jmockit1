/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.lines;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import mockit.coverage.CallPoint;
import mockit.coverage.Configuration;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class LineSegmentData.
 */
public class LineSegmentData implements Serializable {
    /** The serial version uid. */
    private static final long serialVersionUID = -6233980722802474992L;
    /** The max call points. */
    private static final int MAX_CALL_POINTS = Integer.parseInt(Configuration.getProperty("maxCallPoints", "10"));

    // Constant data:
    /** The unreachable. */
    private boolean unreachable;
    /** The empty. */
    protected boolean empty;

    // Runtime data:
    /** The execution count. */
    @NonNegative
    int executionCount;
    /** The call points. */
    @Nullable
    private List<CallPoint> callPoints;

    /**
     * Instantiates a new line segment data.
     */
    public LineSegmentData() {
    }

    /**
     * Mark as unreachable.
     */
    public final void markAsUnreachable() {
        unreachable = true;
    }

    /**
     * Mark as reachable.
     */
    final void markAsReachable() {
        unreachable = false;
    }

    /**
     * Checks if is empty.
     *
     * @return true, if successful
     */
    public boolean isEmpty() {
        return empty;
    }

    /**
     * Mark as empty.
     */
    final void markAsEmpty() {
        empty = true;
    }

    /**
     * Accepts additional call points.
     *
     * @return true, if successful
     */
    final boolean acceptsAdditionalCallPoints() {
        return callPoints == null || callPoints.size() < MAX_CALL_POINTS;
    }

    /**
     * Register execution.
     *
     * @param callPoint
     *            the call point
     *
     * @return the int
     */
    @NonNegative
    final int registerExecution(@Nullable CallPoint callPoint) {
        int previousExecutionCount = executionCount++;

        if (callPoint != null) {
            addCallPoint(callPoint);
        }

        return previousExecutionCount;
    }

    /**
     * Add call point.
     *
     * @param callPoint
     *            the call point
     */
    private void addCallPoint(@NonNull CallPoint callPoint) {
        if (callPoints == null) {
            callPoints = new ArrayList<>(MAX_CALL_POINTS);
        }

        for (int i = callPoints.size() - 1; i >= 0; i--) {
            CallPoint previousCallPoint = callPoints.get(i);

            if (callPoint.isSameLineInTestCode(previousCallPoint)) {
                previousCallPoint.incrementRepetitionCount();
                return;
            }
        }

        callPoints.add(callPoint);
    }

    /**
     * Contains call points.
     *
     * @return true, if successful
     */
    public final boolean containsCallPoints() {
        return callPoints != null;
    }

    /**
     * Gets the call points.
     *
     * @return the call points
     */
    @Nullable
    public final List<CallPoint> getCallPoints() {
        return callPoints;
    }

    /**
     * Gets the execution count.
     *
     * @return the execution count
     */
    @NonNegative
    public final int getExecutionCount() {
        return executionCount;
    }

    /**
     * Sets the execution count.
     *
     * @param executionCount
     *            the execution count
     */
    final void setExecutionCount(@NonNegative int executionCount) {
        this.executionCount = executionCount;
    }

    /**
     * Checks if is covered.
     *
     * @return true, if successful
     */
    public final boolean isCovered() {
        return unreachable || (!empty && executionCount > 0);
    }

    /**
     * Add execution count and call points from previous test run.
     *
     * @param previousData
     *            the previous data
     */
    final void addExecutionCountAndCallPointsFromPreviousTestRun(@NonNull LineSegmentData previousData) {
        unreachable |= previousData.unreachable;
        executionCount += previousData.executionCount;

        if (previousData.callPoints != null) {
            if (callPoints != null) {
                callPoints.addAll(0, previousData.callPoints);
            } else {
                callPoints = new ArrayList<>(previousData.callPoints);
            }
        }
    }
}
