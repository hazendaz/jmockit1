/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import static mockit.internal.reflection.FieldReflection.getFieldValue;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassDefinition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.asm.classes.ClassReader;
import mockit.asm.types.JavaType;
import mockit.internal.BaseClassModifier;
import mockit.internal.capturing.CaptureOfImplementations;
import mockit.internal.startup.Startup;
import mockit.internal.state.MockFixture;
import mockit.internal.state.TestRun;
import mockit.internal.util.Utilities;

/**
 * The Class CaptureOfNewInstances.
 */
public class CaptureOfNewInstances extends CaptureOfImplementations<MockedType> {
    /**
     * The Class Capture.
     */
    protected static final class Capture {
        /** The type metadata. */
        @NonNull
        final MockedType typeMetadata;
        /** The original mock instance. */
        @Nullable
        private Object originalMockInstance;
        /** The instances captured. */
        @NonNull
        private final List<Object> instancesCaptured;

        /**
         * Instantiates a new capture.
         *
         * @param typeMetadata
         *            the type metadata
         * @param originalMockInstance
         *            the original mock instance
         */
        private Capture(@NonNull MockedType typeMetadata, @Nullable Object originalMockInstance) {
            this.typeMetadata = typeMetadata;
            this.originalMockInstance = originalMockInstance;
            instancesCaptured = new ArrayList<>(4);
        }

        /**
         * Is instance already captured.
         *
         * @param mock
         *            the mock
         *
         * @return true, if successful
         */
        private boolean isInstanceAlreadyCaptured(@NonNull Object mock) {
            return Utilities.containsReference(instancesCaptured, mock);
        }

        /**
         * Capture instance.
         *
         * @param fieldOwner
         *            the field owner
         * @param instance
         *            the instance
         *
         * @return true, if successful
         */
        private boolean captureInstance(@Nullable Object fieldOwner, @NonNull Object instance) {
            if (instancesCaptured.size() < typeMetadata.getMaxInstancesToCapture()) {
                if (fieldOwner != null && typeMetadata.field != null && originalMockInstance == null) {
                    originalMockInstance = getFieldValue(typeMetadata.field, fieldOwner);
                }

                instancesCaptured.add(instance);
                return true;
            }

            return false;
        }

        /**
         * Reset.
         */
        void reset() {
            originalMockInstance = null;
            instancesCaptured.clear();
        }
    }

    /** The base type to captures. */
    @NonNull
    private final Map<Class<?>, List<Capture>> baseTypeToCaptures;

    /**
     * Instantiates a new capture of new instances.
     */
    CaptureOfNewInstances() {
        baseTypeToCaptures = new HashMap<>();
    }

    /**
     * Gets the captures for all base types.
     *
     * @return the captures for all base types
     */
    @NonNull
    protected final Collection<List<Capture>> getCapturesForAllBaseTypes() {
        return baseTypeToCaptures.values();
    }

    @NonNull
    @Override
    protected BaseClassModifier createModifier(@Nullable ClassLoader cl, @NonNull ClassReader cr,
            @NonNull Class<?> baseType, @Nullable MockedType typeMetadata) {
        MockedClassModifier modifier = new MockedClassModifier(cl, cr, typeMetadata);
        String baseTypeDesc = JavaType.getInternalName(baseType);
        modifier.setClassNameForCapturedInstanceMethods(baseTypeDesc);
        return modifier;
    }

    @Override
    protected void redefineClass(@NonNull Class<?> realClass, @NonNull byte[] modifiedClass) {
        ClassDefinition newClassDefinition = new ClassDefinition(realClass, modifiedClass);
        Startup.redefineMethods(newClassDefinition);

        MockFixture mockFixture = TestRun.mockFixture();
        mockFixture.addRedefinedClass(newClassDefinition);
        mockFixture.registerMockedClass(realClass);
    }

    /**
     * Register capture of new instances.
     *
     * @param typeMetadata
     *            the type metadata
     * @param mockInstance
     *            the mock instance
     */
    void registerCaptureOfNewInstances(@NonNull MockedType typeMetadata, @Nullable Object mockInstance) {
        Class<?> baseType = typeMetadata.getClassType();

        if (!typeMetadata.isFinalFieldOrParameter()) {
            makeSureAllSubtypesAreModified(typeMetadata);
        }

        List<Capture> captures = baseTypeToCaptures.computeIfAbsent(baseType, k -> new ArrayList<>());
        captures.add(new Capture(typeMetadata, mockInstance));
    }

    /**
     * Make sure all subtypes are modified.
     *
     * @param typeMetadata
     *            the type metadata
     */
    void makeSureAllSubtypesAreModified(@NonNull MockedType typeMetadata) {
        Class<?> baseType = typeMetadata.getClassType();
        makeSureAllSubtypesAreModified(baseType, typeMetadata.fieldFromTestClass, typeMetadata);
    }

    /**
     * Capture new instance.
     *
     * @param fieldOwner
     *            the field owner
     * @param mock
     *            the mock
     *
     * @return true, if successful
     */
    public boolean captureNewInstance(@Nullable Object fieldOwner, @NonNull Object mock) {
        Class<?> mockedClass = mock.getClass();
        List<Capture> captures = baseTypeToCaptures.get(mockedClass);
        boolean constructorModifiedForCaptureOnly = captures == null;

        if (constructorModifiedForCaptureOnly) {
            captures = findCaptures(mockedClass);

            if (captures == null) {
                return false;
            }
        }

        Capture captureFound = findCapture(fieldOwner, mock, captures);

        if (captureFound != null) {
            if (captureFound.typeMetadata.injectable) {
                TestRun.getExecutingTest().addCapturedInstanceForInjectableMock(captureFound.originalMockInstance,
                        mock);
                constructorModifiedForCaptureOnly = true;
            } else {
                TestRun.getExecutingTest().addCapturedInstance(captureFound.originalMockInstance, mock);
            }
        }

        return constructorModifiedForCaptureOnly;
    }

    /**
     * Find captures.
     *
     * @param mockedClass
     *            the mocked class
     *
     * @return the list
     */
    @Nullable
    private List<Capture> findCaptures(@NonNull Class<?> mockedClass) {
        Class<?>[] interfaces = mockedClass.getInterfaces();

        for (Class<?> anInterface : interfaces) {
            List<Capture> found = baseTypeToCaptures.get(anInterface);

            if (found != null) {
                return found;
            }
        }

        Class<?> superclass = mockedClass.getSuperclass();

        if (superclass == Object.class) {
            return null;
        }

        List<Capture> found = baseTypeToCaptures.get(superclass);

        return found != null ? found : findCaptures(superclass);
    }

    /**
     * Find capture.
     *
     * @param fieldOwner
     *            the field owner
     * @param mock
     *            the mock
     * @param captures
     *            the captures
     *
     * @return the capture
     */
    @Nullable
    private static Capture findCapture(@Nullable Object fieldOwner, @NonNull Object mock,
            @NonNull List<Capture> captures) {
        for (Capture capture : captures) {
            if (capture.isInstanceAlreadyCaptured(mock)) {
                break;
            } else if (capture.captureInstance(fieldOwner, mock)) {
                return capture;
            }
        }

        return null;
    }

    /**
     * Clean up.
     */
    public void cleanUp() {
        baseTypeToCaptures.clear();
    }
}
