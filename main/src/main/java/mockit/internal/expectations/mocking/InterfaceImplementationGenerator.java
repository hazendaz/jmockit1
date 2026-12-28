/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import static java.lang.reflect.Modifier.isStatic;

import static mockit.asm.jvmConstants.Access.FINAL;
import static mockit.asm.jvmConstants.Access.PUBLIC;
import static mockit.asm.jvmConstants.Access.isSynthetic;
import static mockit.asm.jvmConstants.Opcodes.ALOAD;
import static mockit.asm.jvmConstants.Opcodes.INVOKESPECIAL;
import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import mockit.asm.annotations.AnnotationVisitor;
import mockit.asm.classes.ClassInfo;
import mockit.asm.classes.ClassReader;
import mockit.asm.fields.FieldVisitor;
import mockit.asm.metadata.ClassMetadataReader;
import mockit.asm.metadata.ClassMetadataReader.Attribute;
import mockit.asm.metadata.ClassMetadataReader.MethodInfo;
import mockit.asm.methods.MethodVisitor;
import mockit.internal.BaseClassModifier;
import mockit.internal.ClassFile;
import mockit.internal.classGeneration.MockedTypeInfo;
import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.reflection.GenericTypeReflection.GenericSignature;

/**
 * The Class InterfaceImplementationGenerator.
 */
public final class InterfaceImplementationGenerator extends BaseClassModifier {
    /** The class access. */
    private static final int CLASS_ACCESS = PUBLIC + FINAL;
    /** The signature. */
    private static final EnumSet<Attribute> SIGNATURE = EnumSet.of(Attribute.Signature);

    /** The mocked type info. */
    @NonNull
    private final MockedTypeInfo mockedTypeInfo;
    /** The loader. */
    private final ClassLoader loader;
    /** The implementation class desc. */
    @NonNull
    private final String implementationClassDesc;
    /** The implemented methods. */
    @NonNull
    private final List<String> implementedMethods;
    /** The interface name. */
    private String interfaceName;
    /** The method owner. */
    private String methodOwner;
    /** The initial super interfaces. */
    @Nullable
    private String[] initialSuperInterfaces;

    /**
     * Instantiates a new interface implementation generator.
     *
     * @param cr
     *            the cr
     * @param mockedType
     *            the mocked type
     * @param implementationClassName
     *            the implementation class name
     */
    public InterfaceImplementationGenerator(@NonNull ClassReader cr, @NonNull Type mockedType,
            @NonNull String implementationClassName) {
        super(cr);
        loader = getClassType(mockedType).getClassLoader();
        mockedTypeInfo = new MockedTypeInfo(mockedType);
        implementationClassDesc = implementationClassName.replace('.', '/');
        implementedMethods = new ArrayList<>();
    }

    @Override
    public void visit(int version, int access, @NonNull String name, @NonNull ClassInfo additionalInfo) {
        interfaceName = name;
        methodOwner = name;
        initialSuperInterfaces = additionalInfo.interfaces;

        ClassInfo implementationClassInfo = new ClassInfo();
        String signature = additionalInfo.signature;
        implementationClassInfo.signature = signature == null ? null
                : signature + mockedTypeInfo.implementationSignature;
        implementationClassInfo.interfaces = new String[] { name };
        implementationClassInfo.superName = additionalInfo.superName;

        super.visit(version, CLASS_ACCESS, implementationClassDesc, implementationClassInfo);

        generateNoArgsConstructor();
    }

    /**
     * Generate no args constructor.
     */
    private void generateNoArgsConstructor() {
        mw = cw.visitMethod(PUBLIC, "<init>", "()V", null, null);
        mw.visitVarInsn(ALOAD, 0);
        mw.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        generateEmptyImplementation();
    }

    @Override
    public AnnotationVisitor visitAnnotation(@NonNull String desc) {
        return null;
    }

    @Override
    public void visitInnerClass(@NonNull String name, String outerName, String innerName, int access) {
    }

    @Nullable
    @Override
    public FieldVisitor visitField(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable Object value) {
        return null;
    }

    @Nullable
    @Override
    public MethodVisitor visitMethod(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable String[] exceptions) {
        if (!isSynthetic(access)) {
            generateMethodImplementation(access, name, desc, signature, exceptions);
        }

        return null;
    }

    /**
     * Generate method implementation.
     *
     * @param access
     *            the access
     * @param name
     *            the name
     * @param desc
     *            the desc
     * @param signature
     *            the signature
     * @param exceptions
     *            the exceptions
     */
    private void generateMethodImplementation(int access, @NonNull String name, @NonNull String desc,
            @Nullable String signature, @Nullable String[] exceptions) {
        if (!isStatic(access)) {
            String methodNameAndDesc = name + desc;

            if (!implementedMethods.contains(methodNameAndDesc)) {
                generateMethodBody(access, name, desc, signature, exceptions);
                implementedMethods.add(methodNameAndDesc);
            }
        }
    }

    /**
     * Generate method body.
     *
     * @param access
     *            the access
     * @param name
     *            the name
     * @param desc
     *            the desc
     * @param signature
     *            the signature
     * @param exceptions
     *            the exceptions
     */
    private void generateMethodBody(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable String[] exceptions) {
        mw = cw.visitMethod(PUBLIC, name, desc, signature, exceptions);

        String className = null;

        if (signature != null) {
            String subInterfaceOverride = getSubInterfaceOverride(mockedTypeInfo.genericTypeMap, name, signature);

            if (subInterfaceOverride != null) {
                className = interfaceName;
                // noinspection AssignmentToMethodParameter
                desc = subInterfaceOverride.substring(name.length());
                // noinspection AssignmentToMethodParameter
                signature = null;
            }
        }

        if (className == null) {
            className = isOverrideOfMethodFromSuperInterface(name, desc) ? interfaceName : methodOwner;
        }

        generateDirectCallToHandler(className, access, name, desc, signature);
        generateReturnWithObjectAtTopOfTheStack(desc);
        mw.visitMaxStack(1);
    }

    /**
     * Get sub interface override.
     *
     * @param genericTypeMap
     *            the generic type map
     * @param name
     *            the name
     * @param genericSignature
     *            the generic signature
     *
     * @return the string
     */
    @Nullable
    private String getSubInterfaceOverride(@NonNull GenericTypeReflection genericTypeMap, @NonNull String name,
            @NonNull String genericSignature) {
        if (!implementedMethods.isEmpty()) {
            GenericSignature parsedSignature = genericTypeMap.parseSignature(genericSignature);

            for (String implementedMethod : implementedMethods) {
                if (sameMethodName(implementedMethod, name) && parsedSignature.satisfiesSignature(implementedMethod)) {
                    return implementedMethod;
                }
            }
        }

        return null;
    }

    /**
     * Same method name.
     *
     * @param implementedMethod
     *            the implemented method
     * @param name
     *            the name
     *
     * @return true, if successful
     */
    private static boolean sameMethodName(@NonNull String implementedMethod, @NonNull String name) {
        return implementedMethod.startsWith(name) && implementedMethod.charAt(name.length()) == '(';
    }

    /**
     * Is override of method from super interface.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    private boolean isOverrideOfMethodFromSuperInterface(@NonNull String name, @NonNull String desc) {
        if (!implementedMethods.isEmpty()) {
            int p = desc.lastIndexOf(')');
            String descNoReturnType = desc.substring(0, p + 1);

            for (String implementedMethod : implementedMethods) {
                if (sameMethodName(implementedMethod, name) && implementedMethod.contains(descNoReturnType)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public void visitEnd() {
        assert initialSuperInterfaces != null;

        for (String superInterface : initialSuperInterfaces) {
            generateImplementationsForInterfaceMethodsRecurringToSuperInterfaces(superInterface);
        }
    }

    /**
     * Generate implementations for interface methods recurring to super interfaces.
     *
     * @param anInterface
     *            the an interface
     */
    private void generateImplementationsForInterfaceMethodsRecurringToSuperInterfaces(@NonNull String anInterface) {
        methodOwner = anInterface;

        byte[] interfaceBytecode = ClassFile.getClassFile(loader, anInterface);
        ClassMetadataReader cmr = new ClassMetadataReader(interfaceBytecode, SIGNATURE);
        String[] superInterfaces = cmr.getInterfaces();

        for (MethodInfo method : cmr.getMethods()) {
            generateMethodImplementation(method.accessFlags, method.name, method.desc, method.signature, null);
        }

        if (superInterfaces != null) {
            for (String superInterface : superInterfaces) {
                generateImplementationsForInterfaceMethodsRecurringToSuperInterfaces(superInterface);
            }
        }
    }
}
