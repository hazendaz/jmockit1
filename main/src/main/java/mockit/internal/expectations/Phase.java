/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.Map;

/**
 * The Class Phase.
 */
abstract class Phase {
    /** The execution state. */
    @NonNull
    final PhasedExecutionState executionState;

    /**
     * Instantiates a new phase.
     *
     * @param executionState
     *            the execution state
     */
    Phase(@NonNull PhasedExecutionState executionState) {
        this.executionState = executionState;
    }

    /**
     * Gets the instance map.
     *
     * @return the instance map
     */
    @NonNull
    public final Map<Object, Object> getInstanceMap() {
        return executionState.equivalentInstances.instanceMap;
    }

    /**
     * Gets the replacement map.
     *
     * @return the replacement map
     */
    @NonNull
    final Map<Object, Object> getReplacementMap() {
        return executionState.equivalentInstances.replacementMap;
    }

    /**
     * Handle invocation.
     *
     * @param mock
     *            the mock
     * @param mockAccess
     *            the mock access
     * @param mockClassDesc
     *            the mock class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param genericSignature
     *            the generic signature
     * @param withRealImpl
     *            the with real impl
     * @param args
     *            the args
     *
     * @return the object
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    abstract Object handleInvocation(@Nullable Object mock, int mockAccess, @NonNull String mockClassDesc,
            @NonNull String mockNameAndDesc, @Nullable String genericSignature, boolean withRealImpl,
            @NonNull Object[] args) throws Throwable;
}
