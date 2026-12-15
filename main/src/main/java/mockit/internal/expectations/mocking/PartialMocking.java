/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import static mockit.internal.util.AutoBoxing.isWrapperOfPrimitiveType;
import static mockit.internal.util.GeneratedClasses.getMockedClass;
import static mockit.internal.util.GeneratedClasses.isGeneratedImplementationClass;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.internal.expectations.MockingFilters;
import mockit.internal.state.TestRun;

/**
 * The Class PartialMocking.
 */
public final class PartialMocking extends BaseTypeRedefinition {
    /** The target instances. */
    @NonNull
    public final List<Object> targetInstances;
    /** The modified classfiles. */
    @NonNull
    private final Map<Class<?>, byte[]> modifiedClassfiles;

    /**
     * Instantiates a new partial mocking.
     */
    public PartialMocking() {
        targetInstances = new ArrayList<>(2);
        modifiedClassfiles = new HashMap<>();
    }

    /**
     * Redefine types.
     *
     * @param instancesToBePartiallyMocked
     *            the instances to be partially mocked
     */
    public void redefineTypes(@NonNull Object[] instancesToBePartiallyMocked) {
        for (Object instance : instancesToBePartiallyMocked) {
            redefineClassHierarchy(instance);
        }

        if (!modifiedClassfiles.isEmpty()) {
            TestRun.mockFixture().redefineMethods(modifiedClassfiles);
            modifiedClassfiles.clear();
        }
    }

    /**
     * Redefine class hierarchy.
     *
     * @param mockInstance
     *            the mock instance
     */
    private void redefineClassHierarchy(@NonNull Object mockInstance) {
        if (mockInstance instanceof Class) {
            targetClass = (Class<?>) mockInstance;
            applyPartialMockingToGivenClass();
        } else {
            targetClass = getMockedClass(mockInstance);
            applyPartialMockingToGivenInstance(mockInstance);

            InstanceFactory instanceFactory = createInstanceFactory(targetClass);
            instanceFactory.lastInstance = mockInstance;

            TestRun.mockFixture().registerInstanceFactoryForMockedType(targetClass, instanceFactory);
            TestRun.getExecutingTest().getCascadingTypes().add(false, targetClass);
        }
    }

    /**
     * Apply partial mocking to given class.
     */
    private void applyPartialMockingToGivenClass() {
        validateTargetClassType();
        redefineMethodsAndConstructorsInTargetType();
        TestRun.mockFixture().registerMockedClass(targetClass);
        TestRun.getExecutingTest().getCascadingTypes().add(false, targetClass);
    }

    /**
     * Apply partial mocking to given instance.
     *
     * @param instance
     *            the instance
     */
    private void applyPartialMockingToGivenInstance(@NonNull Object instance) {
        validateTargetClassType();
        redefineMethodsAndConstructorsInTargetType();
        targetInstances.add(instance);
    }

    /**
     * Validate target class type.
     */
    private void validateTargetClassType() {
        if (targetClass.isInterface() || targetClass.isAnnotation() || targetClass.isArray()
                || targetClass.isPrimitive() || targetClass.isSynthetic()
                || MockingFilters.isSubclassOfUnmockable(targetClass) || isWrapperOfPrimitiveType(targetClass)
                || isGeneratedImplementationClass(targetClass)) {
            throw new IllegalArgumentException("Invalid type for partial mocking: " + targetClass);
        }
    }

    @Override
    void configureClassModifier(@NonNull MockedClassModifier modifier) {
        modifier.useDynamicMocking();
    }

    @Override
    void applyClassRedefinition(@NonNull Class<?> realClass, @NonNull byte[] modifiedClass) {
        modifiedClassfiles.put(realClass, modifiedClass);
    }
}
