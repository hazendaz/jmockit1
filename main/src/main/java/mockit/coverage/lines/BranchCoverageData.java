/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.lines;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import mockit.asm.controlFlow.Label;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Coverage data gathered for a branch inside a line of source code.
 */
public final class BranchCoverageData extends LineSegmentData {
    /** The serial version uid. */
    private static final long serialVersionUID = 1003335601845442606L;
    /** The invalid. */
    static final BranchCoverageData INVALID = new BranchCoverageData(new Label());

    /** The label. */
    @NonNull
    private transient Label label;

    /**
     * Instantiates a new branch coverage data.
     *
     * @param label
     *            the label
     */
    BranchCoverageData(@NonNull Label label) {
        this.label = label;
    }

    /**
     * Instantiates a new branch coverage data.
     *
     * @param previous
     *            the previous
     */
    BranchCoverageData(@NonNull BranchCoverageData previous) {
        label = new Label();
        label.line = previous.getLine();
        empty = previous.empty;
        addExecutionCountAndCallPointsFromPreviousTestRun(previous);
    }

    @Override
    public boolean isEmpty() {
        return empty || (label.line == 0 && label.jumpTargetLine == 0);
    }

    /**
     * Gets the line.
     *
     * @return the line
     */
    @NonNegative
    int getLine() {
        return label.jumpTargetLine == 0 ? label.line : label.jumpTargetLine;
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
        label = new Label();
        label.line = in.readInt();
        in.defaultReadObject();
    }

    /**
     * Write object.
     *
     * @param out
     *            the out
     *
     * @throws IOException
     *             the io exception
     */
    private void writeObject(@NonNull ObjectOutputStream out) throws IOException {
        int line = getLine();
        out.writeInt(line);
        out.defaultWriteObject();
    }
}
