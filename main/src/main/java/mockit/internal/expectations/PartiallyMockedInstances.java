/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.util.Utilities.containsReference;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.List;

/**
 * The Class PartiallyMockedInstances.
 */
final class PartiallyMockedInstances {
    /** The dynamic mock instances to match. */
    @NonNull
    private final List<?> dynamicMockInstancesToMatch;

    /**
     * Instantiates a new partially mocked instances.
     *
     * @param dynamicMockInstancesToMatch
     *            the dynamic mock instances to match
     */
    PartiallyMockedInstances(@NonNull List<?> dynamicMockInstancesToMatch) {
        this.dynamicMockInstancesToMatch = dynamicMockInstancesToMatch;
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
        return containsReference(dynamicMockInstancesToMatch, mock);
    }

    /**
     * Is dynamic mock instance or class.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param invocationInstance
     *            the invocation instance
     *
     * @return true, if successful
     */
    boolean isDynamicMockInstanceOrClass(@NonNull Object invokedInstance, @NonNull Object invocationInstance) {
        if (containsReference(dynamicMockInstancesToMatch, invokedInstance)) {
            return true;
        }

        Class<?> invokedClass = invocationInstance.getClass();

        for (Object dynamicMock : dynamicMockInstancesToMatch) {
            if (dynamicMock.getClass() == invokedClass) {
                return true;
            }
        }

        return false;
    }
}
