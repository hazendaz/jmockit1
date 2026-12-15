/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.state;

import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import mockit.asm.types.JavaType;

/**
 * The Class CascadingTypes.
 */
public final class CascadingTypes {
    /** The mocked types to cascades. */
    @NonNull
    private final Map<Type, MockedTypeCascade> mockedTypesToCascades;

    /**
     * Instantiates a new cascading types.
     */
    CascadingTypes() {
        mockedTypesToCascades = new ConcurrentHashMap<>(4);
    }

    /**
     * Add.
     *
     * @param fromMockField
     *            the from mock field
     * @param mockedType
     *            the mocked type
     */
    public void add(boolean fromMockField, @NonNull Type mockedType) {
        Class<?> mockedClass = getClassType(mockedType);
        String mockedTypeDesc = JavaType.getInternalName(mockedClass);
        add(mockedTypeDesc, fromMockField, mockedType);
    }

    /**
     * Add.
     *
     * @param mockedTypeDesc
     *            the mocked type desc
     * @param fromMockField
     *            the from mock field
     * @param mockedType
     *            the mocked type
     *
     * @return the mocked type cascade
     */
    @NonNull
    MockedTypeCascade add(@NonNull String mockedTypeDesc, boolean fromMockField, @NonNull Type mockedType) {
        return mockedTypesToCascades.computeIfAbsent(mockedType,
                k -> new MockedTypeCascade(fromMockField, mockedType, mockedTypeDesc));
    }

    /**
     * Get cascade.
     *
     * @param mockedType
     *            the mocked type
     *
     * @return the mocked type cascade
     */
    @NonNull
    MockedTypeCascade getCascade(@NonNull Type mockedType) {
        return mockedTypesToCascades.get(mockedType);
    }

    /**
     * Get cascade.
     *
     * @param mockedTypeDesc
     *            the mocked type desc
     * @param mockInstance
     *            the mock instance
     *
     * @return the mocked type cascade
     */
    @Nullable
    MockedTypeCascade getCascade(@NonNull String mockedTypeDesc, @Nullable Object mockInstance) {
        if (mockedTypesToCascades.isEmpty()) {
            return null;
        }

        if (mockInstance != null) {
            MockedTypeCascade cascade = findCascadeForInstance(mockInstance);

            if (cascade != null) {
                return cascade;
            }
        }

        for (MockedTypeCascade cascade : mockedTypesToCascades.values()) {
            if (cascade.mockedTypeDesc.equals(mockedTypeDesc)) {
                return cascade;
            }
        }

        return null;
    }

    /**
     * Find cascade for instance.
     *
     * @param mockInstance
     *            the mock instance
     *
     * @return the mocked type cascade
     */
    @Nullable
    private MockedTypeCascade findCascadeForInstance(@NonNull Object mockInstance) {
        for (MockedTypeCascade cascade : mockedTypesToCascades.values()) {
            if (cascade.hasInstance(mockInstance)) {
                return cascade;
            }
        }

        return null;
    }

    /**
     * Clear non shared cascading types.
     */
    void clearNonSharedCascadingTypes() {
        if (!mockedTypesToCascades.isEmpty()) {
            Iterator<MockedTypeCascade> itr = mockedTypesToCascades.values().iterator();

            while (itr.hasNext()) {
                MockedTypeCascade cascade = itr.next();

                if (cascade.fromMockField) {
                    cascade.discardCascadedMocks();
                } else {
                    itr.remove();
                }
            }
        }
    }

    /**
     * Clear.
     */
    public void clear() {
        mockedTypesToCascades.clear();
    }

    /**
     * Add instance.
     *
     * @param mockedType
     *            the mocked type
     * @param cascadingInstance
     *            the cascading instance
     */
    void addInstance(@NonNull Type mockedType, @NonNull Object cascadingInstance) {
        MockedTypeCascade cascade = mockedTypesToCascades.get(mockedType);

        if (cascade != null) {
            cascade.addInstance(cascadingInstance);
        }
    }
}
