/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static java.lang.reflect.Modifier.isNative;
import static java.lang.reflect.Modifier.isStatic;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.state.TestRun;

/**
 * The Enum ExecutionMode.
 */
public enum ExecutionMode {
    /** The regular. */
    Regular {
        @Override
        boolean isNativeMethodToBeIgnored(int access) {
            return false;
        }

        @Override
        boolean isToExecuteRealImplementation(@Nullable Object instance) {
            return instance != null && !TestRun.mockFixture().isInstanceOfMockedClass(instance);
        }
    },

    /** The partial. */
    Partial {
        @Override
        boolean isToExecuteRealImplementation(@Nullable Object instance) {
            return instance != null && !TestRun.mockFixture().isInstanceOfMockedClass(instance);
        }

        @Override
        boolean isWithRealImplementation(@Nullable Object instance) {
            return instance == null || !TestRun.getExecutingTest().isInjectableMock(instance);
        }

        @Override
        boolean isToExecuteRealObjectOverride(@NonNull Object instance) {
            return true;
        }
    },

    /** The per instance. */
    PerInstance {
        @Override
        boolean isStaticMethodToBeIgnored(int access) {
            return isStatic(access);
        }

        @Override
        boolean isToExecuteRealImplementation(@Nullable Object instance) {
            return instance == null || TestRun.getExecutingTest().isUnmockedInstance(instance);
        }

        @Override
        boolean isToExecuteRealObjectOverride(@NonNull Object instance) {
            return TestRun.getExecutingTest().isUnmockedInstance(instance);
        }
    };

    /**
     * Is method to be ignored.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    public final boolean isMethodToBeIgnored(int access) {
        return isStaticMethodToBeIgnored(access) || isNativeMethodToBeIgnored(access);
    }

    /**
     * Is static method to be ignored.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    boolean isStaticMethodToBeIgnored(int access) {
        return false;
    }

    /**
     * Is native method to be ignored.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    boolean isNativeMethodToBeIgnored(int access) {
        return isNative(access);
    }

    /**
     * Is to execute real implementation.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    boolean isToExecuteRealImplementation(@Nullable Object instance) {
        return false;
    }

    /**
     * Is with real implementation.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    boolean isWithRealImplementation(@Nullable Object instance) {
        return false;
    }

    /**
     * Is to execute real object override.
     *
     * @param instance
     *            the instance
     *
     * @return true, if successful
     */
    boolean isToExecuteRealObjectOverride(@NonNull Object instance) {
        return false;
    }
}
