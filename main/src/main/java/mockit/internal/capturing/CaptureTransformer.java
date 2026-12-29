/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.capturing;

import static mockit.internal.capturing.CapturedType.isNotToBeCaptured;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.Map;

import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.asm.metadata.ClassMetadataReader;
import mockit.asm.types.JavaType;
import mockit.internal.ClassFile;
import mockit.internal.ClassIdentification;
import mockit.internal.startup.Startup;
import mockit.internal.state.TestRun;

/**
 * The Class CaptureTransformer.
 *
 * @param <M>
 *            the m
 */
public final class CaptureTransformer<M> implements ClassFileTransformer {
    /** The empty transformed classes. */
    @NonNull
    private static final Map<ClassIdentification, byte[]> EMPTY_TRANSFORMED_CLASSES = Map.of();

    /** The captured type. */
    @NonNull
    private final CapturedType capturedType;
    /** The captured type desc. */
    @NonNull
    private final String capturedTypeDesc;
    /** The capture of implementations. */
    @NonNull
    private final CaptureOfImplementations<M> captureOfImplementations;
    /** The transformed classes. */
    @NonNull
    private final Map<ClassIdentification, byte[]> transformedClasses;
    /** The super types searched. */
    @NonNull
    private final Map<String, Boolean> superTypesSearched;
    /** The type metadata. */
    @Nullable
    private final M typeMetadata;
    /** The inactive. */
    private boolean inactive;

    /**
     * Instantiates a new capture transformer.
     *
     * @param capturedType
     *            the captured type
     * @param captureOfImplementations
     *            the capture of implementations
     * @param registerTransformedClasses
     *            the register transformed classes
     * @param typeMetadata
     *            the type metadata
     */
    CaptureTransformer(@NonNull CapturedType capturedType,
            @NonNull CaptureOfImplementations<M> captureOfImplementations, boolean registerTransformedClasses,
            @Nullable M typeMetadata) {
        this.capturedType = capturedType;
        capturedTypeDesc = JavaType.getInternalName(capturedType.baseType);
        this.captureOfImplementations = captureOfImplementations;
        transformedClasses = registerTransformedClasses ? new HashMap<>(2) : EMPTY_TRANSFORMED_CLASSES;
        superTypesSearched = new HashMap<>();
        this.typeMetadata = typeMetadata;
    }

    /**
     * Deactivate.
     */
    public void deactivate() {
        inactive = true;

        if (!transformedClasses.isEmpty()) {
            for (Map.Entry<ClassIdentification, byte[]> classNameAndOriginalBytecode : transformedClasses.entrySet()) {
                ClassIdentification classId = classNameAndOriginalBytecode.getKey();
                byte[] originalBytecode = classNameAndOriginalBytecode.getValue();

                Startup.redefineMethods(classId, originalBytecode);
            }

            transformedClasses.clear();
        }
    }

    @Nullable
    @Override
    public byte[] transform(@Nullable ClassLoader loader, @Nullable String classDesc,
            @Nullable Class<?> classBeingRedefined, @Nullable ProtectionDomain protectionDomain,
            @NonNull byte[] classfileBuffer) {
        if (classBeingRedefined != null || inactive) {
            return null;
        }

        String name = classDesc;
        ClassMetadataReader metadata = null;
        if (name == null) {
            metadata = new ClassMetadataReader(classfileBuffer);
            name = metadata.getThisClass();
        }

        if (isNotToBeCaptured(protectionDomain, name)) {
            return null;
        }

        if (metadata == null) {
            metadata = new ClassMetadataReader(classfileBuffer);
        }
        if (isClassToBeCaptured(loader, metadata)) {
            String className = name.replace('/', '.');
            ClassReader cr = new ClassReader(classfileBuffer);
            return modifyAndRegisterClass(loader, className, cr);
        }

        return null;
    }

    /**
     * Is class to be captured.
     *
     * @param loader
     *            the loader
     * @param cmr
     *            the class metadata
     *
     * @return true, if successful
     */
    private boolean isClassToBeCaptured(@Nullable ClassLoader loader, @NonNull ClassMetadataReader cmr) {
        String superName = cmr.getSuperClass();

        if (capturedTypeDesc.equals(superName)) {
            return true;
        }

        String[] interfaces = cmr.getInterfaces();

        if (interfaces != null && isClassWhichImplementsACapturingInterface(interfaces)) {
            return true;
        }

        return superName != null && searchSuperTypes(loader, superName, interfaces);
    }

    /**
     * Is class which implements a capturing interface.
     *
     * @param interfaces
     *            the interfaces
     *
     * @return true, if successful
     */
    private boolean isClassWhichImplementsACapturingInterface(@NonNull String[] interfaces) {
        for (String implementedInterface : interfaces) {
            if (capturedTypeDesc.equals(implementedInterface)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Search super types.
     *
     * @param loader
     *            the loader
     * @param superName
     *            the super name
     * @param interfaces
     *            the interfaces
     *
     * @return true, if successful
     */
    private boolean searchSuperTypes(@Nullable ClassLoader loader, @NonNull String superName,
            @Nullable String[] interfaces) {
        if (!"java/lang/Object".equals(superName) && !superName.startsWith("mockit/")
                && searchSuperType(loader, superName)) {
            return true;
        }

        if (interfaces != null && interfaces.length > 0) {
            for (String itf : interfaces) {
                if (!itf.startsWith("java/") && !itf.startsWith("javax/") && !itf.startsWith("jakarta/")
                        && searchSuperType(loader, itf)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Search super type.
     *
     * @param loader
     *            the loader
     * @param superName
     *            the super name
     *
     * @return true, if successful
     */
    private boolean searchSuperType(@Nullable ClassLoader loader, @NonNull String superName) {
        return superTypesSearched.computeIfAbsent(superName, name -> {
            byte[] classfileBytes = ClassFile.getClassFile(loader, name);
            return isClassToBeCaptured(loader, new ClassMetadataReader(classfileBytes));
        });
    }

    /**
     * Modify and register class.
     *
     * @param loader
     *            the loader
     * @param className
     *            the class name
     * @param cr
     *            the cr
     *
     * @return the byte[]
     */
    @NonNull
    private byte[] modifyAndRegisterClass(@Nullable ClassLoader loader, @NonNull String className,
            @NonNull ClassReader cr) {
        ClassVisitor modifier = captureOfImplementations.createModifier(loader, cr, capturedType.baseType,
                typeMetadata);
        cr.accept(modifier);

        ClassIdentification classId = new ClassIdentification(loader, className);
        byte[] originalBytecode = cr.getBytecode();

        if (transformedClasses == EMPTY_TRANSFORMED_CLASSES) {
            TestRun.mockFixture().addTransformedClass(classId, originalBytecode);
        } else {
            transformedClasses.put(classId, originalBytecode);
        }

        TestRun.mockFixture().registerMockedClass(capturedType.baseType);
        return modifier.toByteArray();
    }

    /**
     * Get capture of implementations if applicable.
     *
     * @param <C>
     *            the c
     * @param aType
     *            the a type
     *
     * @return the c
     */
    @Nullable
    public <C extends CaptureOfImplementations<?>> C getCaptureOfImplementationsIfApplicable(@NonNull Class<?> aType) {
        if (typeMetadata != null && capturedType.baseType.isAssignableFrom(aType)) {
            // noinspection unchecked
            return (C) captureOfImplementations;
        }

        return null;
    }

    /**
     * Are captured classes.
     *
     * @param mockedClass1
     *            the mocked class1
     * @param mockedClass2
     *            the mocked class2
     *
     * @return true, if successful
     */
    public boolean areCapturedClasses(@NonNull Class<?> mockedClass1, @NonNull Class<?> mockedClass2) {
        Class<?> baseType = capturedType.baseType;
        return baseType.isAssignableFrom(mockedClass1) && baseType.isAssignableFrom(mockedClass2);
    }
}
