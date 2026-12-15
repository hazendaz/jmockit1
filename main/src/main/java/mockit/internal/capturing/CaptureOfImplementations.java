/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.capturing;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.asm.classes.ClassReader;
import mockit.internal.BaseClassModifier;
import mockit.internal.ClassFile;
import mockit.internal.startup.Startup;
import mockit.internal.state.TestRun;

/**
 * The Class CaptureOfImplementations.
 *
 * @param <M>
 *            the m
 */
public abstract class CaptureOfImplementations<M> {
    /**
     * Instantiates a new capture of implementations.
     */
    protected CaptureOfImplementations() {
    }

    /**
     * Make sure all subtypes are modified.
     *
     * @param baseType
     *            the base type
     * @param registerCapturedClasses
     *            the register captured classes
     * @param typeMetadata
     *            the type metadata
     */
    protected final void makeSureAllSubtypesAreModified(@NonNull Class<?> baseType, boolean registerCapturedClasses,
            @Nullable M typeMetadata) {
        CapturedType captureMetadata = new CapturedType(baseType);
        redefineClassesAlreadyLoaded(captureMetadata, baseType, typeMetadata);
        createCaptureTransformer(captureMetadata, registerCapturedClasses, typeMetadata);
    }

    /**
     * Redefine classes already loaded.
     *
     * @param captureMetadata
     *            the capture metadata
     * @param baseType
     *            the base type
     * @param typeMetadata
     *            the type metadata
     */
    private void redefineClassesAlreadyLoaded(@NonNull CapturedType captureMetadata, @NonNull Class<?> baseType,
            @Nullable M typeMetadata) {
        Class<?>[] classesLoaded = Startup.instrumentation().getAllLoadedClasses();

        for (Class<?> aClass : classesLoaded) {
            if (captureMetadata.isToBeCaptured(aClass)) {
                redefineClass(aClass, baseType, typeMetadata);
            }
        }
    }

    /**
     * Redefine class.
     *
     * @param realClass
     *            the real class
     * @param baseType
     *            the base type
     * @param typeMetadata
     *            the type metadata
     */
    protected final void redefineClass(@NonNull Class<?> realClass, @NonNull Class<?> baseType,
            @Nullable M typeMetadata) {
        if (!TestRun.mockFixture().containsRedefinedClass(realClass)) {
            ClassReader classReader;

            try {
                classReader = ClassFile.createReaderOrGetFromCache(realClass);
            } catch (ClassFile.NotFoundException ignore) {
                return;
            }

            TestRun.ensureThatClassIsInitialized(realClass);

            BaseClassModifier modifier = createModifier(realClass.getClassLoader(), classReader, baseType,
                    typeMetadata);
            classReader.accept(modifier);

            if (modifier.wasModified()) {
                byte[] modifiedClass = modifier.toByteArray();
                redefineClass(realClass, modifiedClass);
            }
        }
    }

    /**
     * Create modifier.
     *
     * @param cl
     *            the cl
     * @param cr
     *            the cr
     * @param baseType
     *            the base type
     * @param typeMetadata
     *            the type metadata
     *
     * @return the base class modifier
     */
    @NonNull
    protected abstract BaseClassModifier createModifier(@Nullable ClassLoader cl, @NonNull ClassReader cr,
            @NonNull Class<?> baseType, @Nullable M typeMetadata);

    /**
     * Redefine class.
     *
     * @param realClass
     *            the real class
     * @param modifiedClass
     *            the modified class
     */
    protected abstract void redefineClass(@NonNull Class<?> realClass, @NonNull byte[] modifiedClass);

    /**
     * Create capture transformer.
     *
     * @param captureMetadata
     *            the capture metadata
     * @param registerCapturedClasses
     *            the register captured classes
     * @param typeMetadata
     *            the type metadata
     */
    private void createCaptureTransformer(@NonNull CapturedType captureMetadata, boolean registerCapturedClasses,
            @Nullable M typeMetadata) {
        CaptureTransformer<M> transformer = new CaptureTransformer<>(captureMetadata, this, registerCapturedClasses,
                typeMetadata);
        Startup.instrumentation().addTransformer(transformer, true);
        TestRun.mockFixture().addCaptureTransformer(transformer);
    }
}
