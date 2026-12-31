/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map.Entry;

import mockit.internal.expectations.invocation.ExpectedInvocation;

/**
 * The Class EquivalentInstances.
 */
final class EquivalentInstances {
    /** The instance map. */
    @NonNull
    final IdentityHashMap<Object, Object> instanceMap;
    /** The replacement map. */
    @NonNull
    final IdentityHashMap<Object, Object> replacementMap;

    /**
     * Instantiates a new equivalent instances.
     */
    EquivalentInstances() {
        instanceMap = new IdentityHashMap<>();
        replacementMap = new IdentityHashMap<>();
    }

    /**
     * Register replacement instance if applicable.
     *
     * @param mock
     *            the mock
     * @param invocation
     *            the invocation
     */
    void registerReplacementInstanceIfApplicable(@Nullable Object mock, @NonNull ExpectedInvocation invocation) {
        Object replacementInstance = invocation.replacementInstance;

        if (replacementInstance != null && !sameInstance(replacementInstance, invocation.instance)) {
            replacementMap.put(mock, replacementInstance);
        }
    }

    /**
     * Is equivalent instance.
     *
     * @param invocationInstance
     *            the invocation instance
     * @param invokedInstance
     *            the invoked instance
     *
     * @return true, if successful
     */
    boolean isEquivalentInstance(@NonNull Object invocationInstance, @NonNull Object invokedInstance) {
        return sameInstance(invocationInstance, invokedInstance)
                || sameInstance(invocationInstance, replacementMap.get(invokedInstance))
                || sameInstance(invocationInstance, instanceMap.get(invokedInstance))
                || sameInstance(invokedInstance, instanceMap.get(invocationInstance));
    }

    /**
     * Are non equivalent instances.
     *
     * @param invocationInstance
     *            the invocation instance
     * @param invokedInstance
     *            the invoked instance
     *
     * @return true, if successful
     */
    boolean areNonEquivalentInstances(@NonNull Object invocationInstance, @NonNull Object invokedInstance) {
        boolean recordedInstanceMatchingAnyInstance = !isMatchingInstance(invocationInstance);
        boolean invokedInstanceMatchingSpecificInstance = isMatchingInstance(invokedInstance);
        return recordedInstanceMatchingAnyInstance && invokedInstanceMatchingSpecificInstance;
    }

    /**
     * Is matching instance.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    private boolean isMatchingInstance(@NonNull Object instance) {
        return instanceMap.containsKey(instance) || instanceMap.containsValue(instance)
                || replacementMap.containsKey(instance) || replacementMap.containsValue(instance);
    }

    /**
     * Are matching instances.
     *
     * @param matchInstance
     *            the match instance
     * @param mock1
     *            the mock1
     * @param mock2
     *            the mock2
     *
     * @return true, if successful
     */
    boolean areMatchingInstances(boolean matchInstance, @NonNull Object mock1, @NonNull Object mock2) {
        if (matchInstance) {
            return isEquivalentInstance(mock1, mock2);
        }

        return !areInDifferentEquivalenceSets(mock1, mock2);
    }

    /**
     * Are in different equivalence sets.
     *
     * @param mock1
     *            the mock1
     * @param mock2
     *            the mock2
     *
     * @return true, if successful
     */
    private boolean areInDifferentEquivalenceSets(@NonNull Object mock1, @NonNull Object mock2) {
        if (sameInstance(mock1, mock2) || instanceMap.isEmpty()) {
            return false;
        }

        Object mock1Equivalent = instanceMap.get(mock1);
        Object mock2Equivalent = instanceMap.get(mock2);

        if (sameInstance(mock1Equivalent, mock2) || sameInstance(mock2Equivalent, mock1)) {
            return false;
        }

        // noinspection SimplifiableIfStatement
        if (mock1Equivalent != null && mock2Equivalent != null) {
            return true;
        }

        return instanceMapHasMocksInSeparateEntries(mock1, mock2);
    }

    /**
     * Instance map has mocks in separate entries.
     *
     * @param mock1
     *            the mock1
     * @param mock2
     *            the mock2
     *
     * @return true, if successful
     */
    private boolean instanceMapHasMocksInSeparateEntries(@NonNull Object mock1, @NonNull Object mock2) {
        boolean found1 = false;
        boolean found2 = false;

        for (Entry<Object, Object> entry : instanceMap.entrySet()) {
            if (!found1 && isInMapEntry(entry, mock1)) {
                found1 = true;
            }

            if (!found2 && isInMapEntry(entry, mock2)) {
                found2 = true;
            }

            if (found1 && found2) {
                return true;
            }
        }

        return false;
    }

    /**
     * Is in map entry.
     *
     * @param mapEntry
     *            the map entry
     * @param mock
     *            the mock
     *
     * @return true, if successful
     */
    private static boolean isInMapEntry(@NonNull Entry<Object, Object> mapEntry, @NonNull Object mock) {
        return sameInstance(mapEntry.getKey(), mock) || sameInstance(mapEntry.getValue(), mock);
    }

    /**
     * Get replacement instance for method invocation.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param methodNameAndDesc
     *            the method name and desc
     *
     * @return the object
     */
    @Nullable
    Object getReplacementInstanceForMethodInvocation(@NonNull Object invokedInstance,
            @NonNull String methodNameAndDesc) {
        return methodNameAndDesc.charAt(0) == '<' ? null : replacementMap.get(invokedInstance);
    }

    /**
     * Is replacement instance.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param methodNameAndDesc
     *            the method name and desc
     *
     * @return true, if successful
     */
    boolean isReplacementInstance(@NonNull Object invokedInstance, @NonNull String methodNameAndDesc) {
        return methodNameAndDesc.charAt(0) != '<'
                && (replacementMap.containsKey(invokedInstance) || replacementMap.containsValue(invokedInstance));
    }
}
