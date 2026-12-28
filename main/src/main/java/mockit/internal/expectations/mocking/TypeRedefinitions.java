/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.List;

import mockit.internal.state.TestRun;

/**
 * The Class TypeRedefinitions.
 */
public class TypeRedefinitions {
    /**
     * Clear mock caches.
     */
    public static void clearMockCaches() {
        BaseTypeRedefinition.clearCaches();
    }

    /** The target classes. */
    @NonNull
    private final List<Class<?>> targetClasses;
    /** The capture of new instances. */
    @Nullable
    protected CaptureOfNewInstances captureOfNewInstances;

    /**
     * Instantiates a new type redefinitions.
     */
    TypeRedefinitions() {
        targetClasses = new ArrayList<>(2);
    }

    /**
     * Add target class.
     *
     * @param mockedType
     *            the mocked type
     */
    final void addTargetClass(@NonNull MockedType mockedType) {
        Class<?> targetClass = mockedType.getClassType();

        if (targetClass != TypeVariable.class) {
            targetClasses.add(targetClass);
        }
    }

    /**
     * Gets the target classes.
     *
     * @return the target classes
     */
    @NonNull
    public final List<Class<?>> getTargetClasses() {
        return targetClasses;
    }

    /**
     * Gets the capture of new instances.
     *
     * @return the capture of new instances
     */
    @Nullable
    public final CaptureOfNewInstances getCaptureOfNewInstances() {
        return captureOfNewInstances;
    }

    /**
     * Register mock.
     *
     * @param mockedType
     *            the mocked type
     * @param mock
     *            the mock
     */
    static void registerMock(@NonNull MockedType mockedType, @NonNull Object mock) {
        TestRun.getExecutingTest().registerMock(mockedType, mock);
    }

    /**
     * Clean up.
     */
    public void cleanUp() {
        if (captureOfNewInstances != null) {
            captureOfNewInstances.cleanUp();
            captureOfNewInstances = null;
        }
    }
}
