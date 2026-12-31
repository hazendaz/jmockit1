/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.dataItems;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.internal.state.TestRun;

/**
 * The Class InstanceFieldData.
 */
public final class InstanceFieldData extends FieldData {
    /** The serial version uid. */
    private static final long serialVersionUID = 6991762113575259754L;

    /** The test ids to assignments. */
    @NonNull
    private final transient Map<Integer, List<Integer>> testIdsToAssignments = new HashMap<>();

    /**
     * Instantiates a new instance field data.
     */
    public InstanceFieldData() {
    }

    /**
     * Register assignment.
     *
     * @param instance
     *            the instance
     */
    void registerAssignment(@NonNull Object instance) {
        List<Integer> dataForRunningTest = getDataForRunningTest();
        Integer instanceId = System.identityHashCode(instance);

        if (!dataForRunningTest.contains(instanceId)) {
            dataForRunningTest.add(instanceId);
        }

        writeCount++;
    }

    /**
     * Register read.
     *
     * @param instance
     *            the instance
     */
    void registerRead(@NonNull Object instance) {
        List<Integer> dataForRunningTest = getDataForRunningTest();
        Integer instanceId = System.identityHashCode(instance);

        dataForRunningTest.remove((Object) instanceId);
        readCount++;
    }

    /**
     * Gets the data for running test.
     *
     * @return the data for running test
     */
    @NonNull
    private List<Integer> getDataForRunningTest() {
        int testId = TestRun.getTestId();
        return testIdsToAssignments.computeIfAbsent(testId, k -> new ArrayList<>());
    }

    @Override
    void markAsCoveredIfNoUnreadValuesAreLeft() {
        for (List<Integer> unreadInstances : testIdsToAssignments.values()) {
            if (unreadInstances.isEmpty()) {
                covered = true;
                break;
            }
        }
    }

    /**
     * Gets the owner instances with unread assignments.
     *
     * @return the owner instances with unread assignments
     */
    @NonNull
    public List<Integer> getOwnerInstancesWithUnreadAssignments() {
        if (isCovered()) {
            return List.of();
        }

        Collection<List<Integer>> assignments = testIdsToAssignments.values();
        return assignments.iterator().next();
    }
}
