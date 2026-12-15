/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.util.Utilities.containsReference;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.LinkedList;
import java.util.List;

import mockit.internal.util.GeneratedClasses;

/**
 * The Class InstanceBasedMatching.
 */
final class InstanceBasedMatching {
    /** The mocked types to match on instances. */
    @NonNull
    private final List<Class<?>> mockedTypesToMatchOnInstances;

    /**
     * Instantiates a new instance based matching.
     */
    InstanceBasedMatching() {
        mockedTypesToMatchOnInstances = new LinkedList<>();
    }

    /**
     * Discover mocked types to match on instances.
     *
     * @param targetClasses
     *            the target classes
     */
    void discoverMockedTypesToMatchOnInstances(@NonNull List<Class<?>> targetClasses) {
        int numClasses = targetClasses.size();

        if (numClasses > 1) {
            for (int i = 0; i < numClasses; i++) {
                Class<?> targetClass = targetClasses.get(i);

                if (targetClasses.lastIndexOf(targetClass) > i) {
                    addMockedTypeToMatchOnInstance(targetClass);
                }
            }
        }
    }

    /**
     * Add mocked type to match on instance.
     *
     * @param mockedType
     *            the mocked type
     */
    private void addMockedTypeToMatchOnInstance(@NonNull Class<?> mockedType) {
        if (!containsReference(mockedTypesToMatchOnInstances, mockedType)) {
            mockedTypesToMatchOnInstances.add(mockedType);
        }
    }

    /**
     * Is to be matched on instance.
     *
     * @param mock
     *            the mock
     *
     * @return true, if successful
     */
    boolean isToBeMatchedOnInstance(@NonNull Object mock) {
        Class<?> mockedClass = GeneratedClasses.getMockedClass(mock);
        return containsReference(mockedTypesToMatchOnInstances, mockedClass);
    }
}
