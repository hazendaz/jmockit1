/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Map.Entry;

import mockit.MockUp;
import mockit.internal.util.ClassLoad;
import mockit.internal.util.Utilities;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class FakeClasses.
 */
public final class FakeClasses {
    /** The invoked instance field. */
    private static final Field INVOKED_INSTANCE_FIELD;
    /** The on tear down method. */
    private static final Method ON_TEAR_DOWN_METHOD;

    static {
        try {
            INVOKED_INSTANCE_FIELD = MockUp.class.getDeclaredField("invokedInstance");
            Utilities.ensureThatMemberIsAccessible(INVOKED_INSTANCE_FIELD);

            ON_TEAR_DOWN_METHOD = MockUp.class.getDeclaredMethod("onTearDown");
            Utilities.ensureThatMemberIsAccessible(ON_TEAR_DOWN_METHOD);
        } catch (NoSuchFieldException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Notify of tear down.
     *
     * @param mockUp
     *            the mock up
     */
    @SuppressWarnings("CatchAndPrintStackTrace")
    private static void notifyOfTearDown(@NonNull MockUp<?> mockUp) {
        try {
            ON_TEAR_DOWN_METHOD.invoke(mockUp);
        } catch (IllegalAccessException ignore) {
            // Skip the teardown callback if access is denied.
        } catch (InvocationTargetException e) {
            e.getCause().printStackTrace();
        }
    }

    /**
     * The Class MockUpInstances.
     */
    public static final class MockUpInstances {
        /** The initial mock up. */
        @NonNull
        public final MockUp<?> initialMockUp;
        /** The has mockups for single instances. */
        boolean hasMockupsForSingleInstances;

        /**
         * Instantiates a new mock up instances.
         *
         * @param initialMockUp
         *            the initial mock up
         */
        MockUpInstances(@NonNull MockUp<?> initialMockUp) {
            this.initialMockUp = initialMockUp;
            hasMockupsForSingleInstances = false;
        }

        /**
         * Has mock ups for single instances.
         *
         * @return true, if successful
         */
        public boolean hasMockUpsForSingleInstances() {
            return hasMockupsForSingleInstances;
        }

        /**
         * Notify mock up of tear down.
         */
        void notifyMockUpOfTearDown() {
            notifyOfTearDown(initialMockUp);
        }
    }

    /** The startup mocks. */
    @NonNull
    private final IdentityHashMap<String, MockUp<?>> startupMocks;
    /** The mockup classes to mockup instances. */
    @NonNull
    private final IdentityHashMap<Class<?>, MockUpInstances> mockupClassesToMockupInstances;
    /** The mocked to mockup instances. */
    @NonNull
    private final IdentityHashMap<Object, MockUp<?>> mockedToMockupInstances;
    /** The fake states. */
    @NonNull
    public final FakeStates fakeStates;

    /**
     * Instantiates a new fake classes.
     */
    public FakeClasses() {
        startupMocks = new IdentityHashMap<>(8);
        mockupClassesToMockupInstances = new IdentityHashMap<>();
        mockedToMockupInstances = new IdentityHashMap<>();
        fakeStates = new FakeStates();
    }

    /**
     * Add fake.
     *
     * @param mockClassDesc
     *            the mock class desc
     * @param mockUp
     *            the mock up
     */
    public void addFake(@NonNull String mockClassDesc, @NonNull MockUp<?> mockUp) {
        startupMocks.put(mockClassDesc, mockUp);
    }

    /**
     * Add fake.
     *
     * @param mockUp
     *            the mock up
     */
    public void addFake(@NonNull MockUp<?> mockUp) {
        Class<?> mockUpClass = mockUp.getClass();
        MockUpInstances newData = new MockUpInstances(mockUp);
        mockupClassesToMockupInstances.put(mockUpClass, newData);
    }

    /**
     * Add fake.
     *
     * @param mockUp
     *            the mock up
     * @param mockedInstance
     *            the mocked instance
     */
    public void addFake(@NonNull MockUp<?> mockUp, @NonNull Object mockedInstance) {
        MockUp<?> previousMockup = mockedToMockupInstances.put(mockedInstance, mockUp);
        assert previousMockup == null;

        MockUpInstances mockUpInstances = mockupClassesToMockupInstances.get(mockUp.getClass());
        mockUpInstances.hasMockupsForSingleInstances = true;
    }

    /**
     * Get fake.
     *
     * @param mockUpClassDesc
     *            the mock up class desc
     * @param mockedInstance
     *            the mocked instance
     *
     * @return the mock up
     */
    @Nullable
    public MockUp<?> getFake(@NonNull String mockUpClassDesc, @Nullable Object mockedInstance) {
        if (mockedInstance != null) {
            MockUp<?> mockUpForSingleInstance = mockedToMockupInstances.get(mockedInstance);

            if (mockUpForSingleInstance != null) {
                return mockUpForSingleInstance;
            }
        }

        MockUp<?> startupMock = startupMocks.get(mockUpClassDesc);

        if (startupMock != null) {
            return startupMock;
        }

        Class<?> mockUpClass = ClassLoad.loadByInternalName(mockUpClassDesc);
        MockUpInstances mockUpInstances = mockupClassesToMockupInstances.get(mockUpClass);
        Object invokedInstance = mockedInstance;

        if (mockedInstance == null) {
            invokedInstance = Void.class;
        } else if (mockUpInstances.hasMockUpsForSingleInstances()) {
            return null;
        }

        try {
            INVOKED_INSTANCE_FIELD.set(mockUpInstances.initialMockUp, invokedInstance);
        } catch (IllegalAccessException ignore) {
            // Keep the initial mock-up when the instance field is inaccessible.
        }

        return mockUpInstances.initialMockUp;
    }

    /**
     * Find previously applied mock ups.
     *
     * @param newMockUp
     *            the new mock up
     *
     * @return the mock up instances
     */
    @Nullable
    public MockUpInstances findPreviouslyAppliedMockUps(@NonNull MockUp<?> newMockUp) {
        Class<?> mockUpClass = newMockUp.getClass();
        MockUpInstances mockUpInstances = mockupClassesToMockupInstances.get(mockUpClass);

        if (mockUpInstances != null && mockUpInstances.hasMockupsForSingleInstances) {
            fakeStates.copyFakeStates(mockUpInstances.initialMockUp, newMockUp);
        }

        return mockUpInstances;
    }

    /**
     * Discard mockup instances.
     *
     * @param previousMockInstances
     *            the previous mock instances
     */
    private void discardMockupInstances(@NonNull Map<Object, MockUp<?>> previousMockInstances) {
        if (!previousMockInstances.isEmpty()) {
            mockedToMockupInstances.entrySet().retainAll(previousMockInstances.entrySet());
        } else if (!mockedToMockupInstances.isEmpty()) {
            mockedToMockupInstances.clear();
        }
    }

    /**
     * Discard mockup instances except previous ones.
     *
     * @param previousMockupClasses
     *            the previous mockup classes
     */
    private void discardMockupInstancesExceptPreviousOnes(@NonNull Map<Class<?>, Boolean> previousMockupClasses) {
        updatePreviousMockups(previousMockupClasses);

        for (Entry<Class<?>, MockUpInstances> mockupClassAndInstances : mockupClassesToMockupInstances.entrySet()) {
            Class<?> mockupClass = mockupClassAndInstances.getKey();

            if (!previousMockupClasses.containsKey(mockupClass)) {
                MockUpInstances mockUpInstances = mockupClassAndInstances.getValue();
                mockUpInstances.notifyMockUpOfTearDown();
            }
        }

        mockupClassesToMockupInstances.keySet().retainAll(previousMockupClasses.keySet());
    }

    /**
     * Update previous mockups.
     *
     * @param previousMockupClasses
     *            the previous mockup classes
     */
    private void updatePreviousMockups(@NonNull Map<Class<?>, Boolean> previousMockupClasses) {
        for (Entry<Class<?>, Boolean> mockupClassAndData : previousMockupClasses.entrySet()) {
            Class<?> mockupClass = mockupClassAndData.getKey();
            MockUpInstances mockUpData = mockupClassesToMockupInstances.get(mockupClass);
            mockUpData.hasMockupsForSingleInstances = mockupClassAndData.getValue();
        }
    }

    /**
     * Discard all mockup instances.
     */
    private void discardAllMockupInstances() {
        if (!mockupClassesToMockupInstances.isEmpty()) {
            for (MockUpInstances mockUpInstances : mockupClassesToMockupInstances.values()) {
                mockUpInstances.notifyMockUpOfTearDown();
            }

            mockupClassesToMockupInstances.clear();
        }
    }

    /**
     * Discard startup fakes.
     */
    public void discardStartupFakes() {
        for (MockUp<?> startupMockup : startupMocks.values()) {
            notifyOfTearDown(startupMockup);
        }
    }

    /**
     * The Class SavePoint.
     */
    public final class SavePoint {
        /** The previous mock instances. */
        @NonNull
        private final IdentityHashMap<Object, MockUp<?>> previousMockInstances;
        /** The previous mockup classes. */
        @NonNull
        private final IdentityHashMap<Class<?>, Boolean> previousMockupClasses;

        /**
         * Instantiates a new save point.
         */
        public SavePoint() {
            previousMockInstances = new IdentityHashMap<>(mockedToMockupInstances);
            previousMockupClasses = new IdentityHashMap<>();

            for (Entry<Class<?>, MockUpInstances> mockUpClassAndData : mockupClassesToMockupInstances.entrySet()) {
                Class<?> mockUpClass = mockUpClassAndData.getKey();
                MockUpInstances mockUpData = mockUpClassAndData.getValue();
                previousMockupClasses.put(mockUpClass, mockUpData.hasMockupsForSingleInstances);
            }
        }

        /**
         * Rollback.
         */
        public void rollback() {
            discardMockupInstances(previousMockInstances);

            if (!previousMockupClasses.isEmpty()) {
                discardMockupInstancesExceptPreviousOnes(previousMockupClasses);
            } else {
                discardAllMockupInstances();
            }
        }
    }
}
