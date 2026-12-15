/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.dataItems;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;

import mockit.internal.state.TestRun;

/**
 * The Class StaticFieldData.
 */
public final class StaticFieldData extends FieldData {
    /** The serial version uid. */
    private static final long serialVersionUID = -6596622341651601060L;

    /** The test ids to assignments. */
    @NonNull
    private final transient Map<Integer, Boolean> testIdsToAssignments = new HashMap<>();

    /**
     * Instantiates a new static field data.
     */
    public StaticFieldData() {
    }

    /**
     * Register assignment.
     */
    void registerAssignment() {
        int testId = TestRun.getTestId();
        testIdsToAssignments.put(testId, Boolean.TRUE);
        writeCount++;
    }

    /**
     * Register read.
     */
    void registerRead() {
        int testId = TestRun.getTestId();
        testIdsToAssignments.put(testId, null);
        readCount++;
    }

    @Override
    void markAsCoveredIfNoUnreadValuesAreLeft() {
        for (Boolean withUnreadValue : testIdsToAssignments.values()) {
            if (withUnreadValue == null) {
                covered = true;
                break;
            }
        }
    }
}
