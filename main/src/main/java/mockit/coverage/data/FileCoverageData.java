/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.data;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.Serializable;

import mockit.coverage.CoveragePercentage;
import mockit.coverage.TestRun;
import mockit.coverage.dataItems.PerFileDataCoverage;
import mockit.coverage.lines.PerFileLineCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Coverage data gathered for the lines, branching points, and fields of a single source file.
 */
public final class FileCoverageData implements Serializable {
    /** The serial version uid. */
    private static final long serialVersionUID = 3508572808457541012L;

    /** The no line info. */
    @NonNull
    private static final PerFileLineCoverage NO_LINE_INFO = new PerFileLineCoverage();
    /** The no data info. */
    @NonNull
    private static final PerFileDataCoverage NO_DATA_INFO = new PerFileDataCoverage();

    /** The line coverage info. */
    @NonNull
    public PerFileLineCoverage lineCoverageInfo;
    /** The data coverage info. */
    @NonNull
    public PerFileDataCoverage dataCoverageInfo;

    // Used for fast indexed access.
    /** The index. */
    @NonNegative
    public final int index;

    // Used for output styling in the HTML report.
    /** The kind of top level type. */
    @Nullable
    public String kindOfTopLevelType;

    // Used to track the last time the ".class" file was modified, to decide if merging can be done.
    /** The last modified. */
    @NonNegative
    long lastModified;

    /** The loaded after test completion. */
    private final boolean loadedAfterTestCompletion;

    /**
     * Instantiates a new file coverage data.
     *
     * @param index
     *            the index
     * @param kindOfTopLevelType
     *            the kind of top level type
     */
    FileCoverageData(@NonNegative int index, @Nullable String kindOfTopLevelType) {
        this.index = index;
        this.kindOfTopLevelType = kindOfTopLevelType;
        lineCoverageInfo = new PerFileLineCoverage();
        dataCoverageInfo = new PerFileDataCoverage();
        loadedAfterTestCompletion = TestRun.isTerminated();
    }

    /**
     * Was loaded after test completion.
     *
     * @return true, if successful
     */
    boolean wasLoadedAfterTestCompletion() {
        return loadedAfterTestCompletion;
    }

    /**
     * Gets the line coverage data.
     *
     * @return the line coverage data
     */
    @NonNull
    public PerFileLineCoverage getLineCoverageData() {
        return lineCoverageInfo;
    }

    /**
     * Gets the total items.
     *
     * @return the total items
     */
    @NonNegative
    public int getTotalItems() {
        return lineCoverageInfo.getTotalItems() + dataCoverageInfo.getTotalItems();
    }

    /**
     * Gets the covered items.
     *
     * @return the covered items
     */
    @NonNegative
    public int getCoveredItems() {
        return lineCoverageInfo.getCoveredItems() + dataCoverageInfo.getCoveredItems();
    }

    /**
     * Gets the coverage percentage.
     *
     * @return the coverage percentage
     */
    public int getCoveragePercentage() {
        int totalItems = getTotalItems();
        int coveredItems = getCoveredItems();
        return CoveragePercentage.calculate(coveredItems, totalItems);
    }

    /**
     * Merge with data from previous test run.
     *
     * @param previousInfo
     *            the previous info
     */
    void mergeWithDataFromPreviousTestRun(@NonNull FileCoverageData previousInfo) {
        if (lineCoverageInfo == NO_LINE_INFO) {
            lineCoverageInfo = previousInfo.lineCoverageInfo;
        } else if (previousInfo.lineCoverageInfo != NO_LINE_INFO) {
            lineCoverageInfo.mergeInformation(previousInfo.lineCoverageInfo);
        }

        if (dataCoverageInfo == NO_DATA_INFO) {
            dataCoverageInfo = previousInfo.dataCoverageInfo;
        } else if (previousInfo.dataCoverageInfo != NO_DATA_INFO) {
            dataCoverageInfo.mergeInformation(previousInfo.dataCoverageInfo);
        }
    }
}
