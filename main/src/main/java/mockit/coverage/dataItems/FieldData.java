/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.dataItems;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class FieldData.
 */
public abstract class FieldData implements Serializable {
    /** The serial version uid. */
    private static final long serialVersionUID = 8565599590976858508L;

    /** The read count. */
    @NonNegative
    int readCount;
    /** The write count. */
    @NonNegative
    int writeCount;
    /** The covered. */
    @Nullable
    Boolean covered;

    /**
     * Instantiates a new field data.
     */
    public FieldData() {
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
        isCovered();
        out.defaultWriteObject();
    }

    /**
     * Gets the read count.
     *
     * @return the read count
     */
    @NonNegative
    public final int getReadCount() {
        return readCount;
    }

    /**
     * Gets the write count.
     *
     * @return the write count
     */
    @NonNegative
    public final int getWriteCount() {
        return writeCount;
    }

    /**
     * Checks if is covered.
     *
     * @return true, if successful
     */
    public final boolean isCovered() {
        if (covered == null) {
            covered = false;
            markAsCoveredIfNoUnreadValuesAreLeft();
        }

        return covered;
    }

    /**
     * Mark as covered if no unread values are left.
     */
    abstract void markAsCoveredIfNoUnreadValuesAreLeft();

    /**
     * Add counts from previous test run.
     *
     * @param previousInfo
     *            the previous info
     */
    final void addCountsFromPreviousTestRun(@NonNull FieldData previousInfo) {
        readCount += previousInfo.readCount;
        writeCount += previousInfo.writeCount;
        covered = isCovered() || previousInfo.isCovered();
    }
}
