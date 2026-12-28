/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.concurrent.locks.ReentrantLock;

import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.lines.PerFileLineCoverage;
import mockit.coverage.testRedundancy.TestCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TestRun.
 */
@SuppressWarnings("unused")
public final class TestRun {
    /** The lock. */
    private static final ReentrantLock LOCK = new ReentrantLock();
    /** The terminated. */
    private static volatile boolean terminated;

    /**
     * Instantiates a new test run.
     */
    private TestRun() {
    }

    /**
     * Line executed.
     *
     * @param fileIndex
     *            the file index
     * @param line
     *            the line
     */
    public static void lineExecuted(@NonNegative int fileIndex, @NonNegative int line) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            PerFileLineCoverage fileData = coverageData.getFileData(fileIndex).lineCoverageInfo;
            CallPoint callPoint = null;

            if (coverageData.isWithCallPoints() && fileData.acceptsAdditionalCallPoints(line)) {
                callPoint = CallPoint.create(new Throwable());
            }

            int previousExecutionCount = fileData.registerExecution(line, callPoint);
            recordNewLineOrSegmentAsCoveredIfApplicable(previousExecutionCount);
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Record new line or segment as covered if applicable.
     *
     * @param previousExecutionCount
     *            the previous execution count
     */
    private static void recordNewLineOrSegmentAsCoveredIfApplicable(@NonNegative int previousExecutionCount) {
        TestCoverage testCoverage = TestCoverage.INSTANCE;

        if (testCoverage != null) {
            testCoverage.recordNewItemCoveredByTestIfApplicable(previousExecutionCount);
        }
    }

    /**
     * Branch executed.
     *
     * @param fileIndex
     *            the file index
     * @param line
     *            the line
     * @param branchIndex
     *            the branch index
     */
    public static void branchExecuted(@NonNegative int fileIndex, @NonNegative int line, @NonNegative int branchIndex) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            PerFileLineCoverage fileData = coverageData.getFileData(fileIndex).lineCoverageInfo;

            if (fileData.hasValidBranch(line, branchIndex)) {
                CallPoint callPoint = null;

                if (coverageData.isWithCallPoints() && fileData.acceptsAdditionalCallPoints(line, branchIndex)) {
                    callPoint = CallPoint.create(new Throwable());
                }

                int previousExecutionCount = fileData.registerExecution(line, branchIndex, callPoint);
                recordNewLineOrSegmentAsCoveredIfApplicable(previousExecutionCount);
            }
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Field assigned.
     *
     * @param file
     *            the file
     * @param classAndFieldNames
     *            the class and field names
     */
    public static void fieldAssigned(@NonNull String file, @NonNull String classAndFieldNames) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            FileCoverageData fileData = coverageData.getFileData(file);
            fileData.dataCoverageInfo.registerAssignmentToStaticField(classAndFieldNames);
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Field read.
     *
     * @param file
     *            the file
     * @param classAndFieldNames
     *            the class and field names
     */
    public static void fieldRead(@NonNull String file, @NonNull String classAndFieldNames) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            FileCoverageData fileData = coverageData.getFileData(file);
            fileData.dataCoverageInfo.registerReadOfStaticField(classAndFieldNames);
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Field assigned.
     *
     * @param instance
     *            the instance
     * @param file
     *            the file
     * @param classAndFieldNames
     *            the class and field names
     */
    public static void fieldAssigned(@NonNull Object instance, @NonNull String file,
            @NonNull String classAndFieldNames) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            FileCoverageData fileData = coverageData.getFileData(file);
            fileData.dataCoverageInfo.registerAssignmentToInstanceField(instance, classAndFieldNames);
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Field read.
     *
     * @param instance
     *            the instance
     * @param file
     *            the file
     * @param classAndFieldNames
     *            the class and field names
     */
    public static void fieldRead(@NonNull Object instance, @NonNull String file, @NonNull String classAndFieldNames) {
        if (terminated) {
            return;
        }

        LOCK.lock();
        try {
            if (terminated) {
                return;
            }
            CoverageData coverageData = CoverageData.instance();
            FileCoverageData fileData = coverageData.getFileData(file);
            fileData.dataCoverageInfo.registerReadOfInstanceField(instance, classAndFieldNames);
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Terminate.
     */
    static void terminate() {
        LOCK.lock();
        try {
            terminated = true;
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Checks if is terminated.
     *
     * @return true, if successful
     */
    public static boolean isTerminated() {
        return terminated;
    }
}
