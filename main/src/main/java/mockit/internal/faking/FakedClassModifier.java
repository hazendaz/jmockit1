/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import static java.lang.reflect.Modifier.isAbstract;
import static java.lang.reflect.Modifier.isNative;
import static java.lang.reflect.Modifier.isPrivate;
import static java.lang.reflect.Modifier.isProtected;
import static java.lang.reflect.Modifier.isPublic;
import static java.lang.reflect.Modifier.isStatic;

import static mockit.asm.jvmConstants.Opcodes.ACONST_NULL;
import static mockit.asm.jvmConstants.Opcodes.ALOAD;
import static mockit.asm.jvmConstants.Opcodes.CHECKCAST;
import static mockit.asm.jvmConstants.Opcodes.DUP;
import static mockit.asm.jvmConstants.Opcodes.DUP_X1;
import static mockit.asm.jvmConstants.Opcodes.IFEQ;
import static mockit.asm.jvmConstants.Opcodes.IFNE;
import static mockit.asm.jvmConstants.Opcodes.IF_ACMPEQ;
import static mockit.asm.jvmConstants.Opcodes.ILOAD;
import static mockit.asm.jvmConstants.Opcodes.INSTANCEOF;
import static mockit.asm.jvmConstants.Opcodes.INVOKESPECIAL;
import static mockit.asm.jvmConstants.Opcodes.INVOKESTATIC;
import static mockit.asm.jvmConstants.Opcodes.INVOKEVIRTUAL;
import static mockit.asm.jvmConstants.Opcodes.IRETURN;
import static mockit.asm.jvmConstants.Opcodes.POP;
import static mockit.asm.jvmConstants.Opcodes.RETURN;
import static mockit.asm.jvmConstants.Opcodes.SIPUSH;
import static mockit.internal.util.Utilities.sameInstance;

import mockit.MockUp;
import mockit.asm.classes.ClassReader;
import mockit.asm.controlFlow.Label;
import mockit.asm.jvmConstants.Access;
import mockit.asm.methods.MethodVisitor;
import mockit.asm.types.JavaType;
import mockit.asm.types.ReferenceType;
import mockit.internal.BaseClassModifier;
import mockit.internal.faking.FakeMethods.FakeMethod;
import mockit.internal.state.TestRun;
import mockit.internal.util.ClassLoad;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Responsible for generating all necessary bytecode in the redefined (real) class. Such code will redirect calls made
 * on "real" methods to equivalent calls on the corresponding "fake" methods. The original code won't be executed by the
 * running JVM until the class redefinition is undone.
 * <p>
 * Methods in the real class with no corresponding fake methods are unaffected.
 * <p>
 * Any fields (static or not) in the real class remain untouched.
 */
final class FakedClassModifier extends BaseClassModifier {
    /** The abstract or synthetic. */
    private static final int ABSTRACT_OR_SYNTHETIC = Access.ABSTRACT + Access.SYNTHETIC;

    /** The fake methods. */
    @NonNull
    private final FakeMethods fakeMethods;
    /** The use class loading bridge for updating fake state. */
    private final boolean useClassLoadingBridgeForUpdatingFakeState;
    /** The faked class. */
    @NonNull
    private final Class<?> fakedClass;
    /** The fake method. */
    private FakeMethod fakeMethod;
    /** The is constructor. */
    private boolean isConstructor;

    /**
     * Initializes the modifier for a given real/fake class pair.
     * <p>
     * The fake instance provided will receive calls for any instance methods defined in the fake class. Therefore, it
     * needs to be later recovered by the modified bytecode inside the real method. To enable this, the fake instance is
     * added to a global data structure made available through the {@link TestRun#getFake(String, Object)} method.
     *
     * @param cr
     *            the class file reader for the real class
     * @param realClass
     *            the class to be faked, or a base type of an implementation class to be faked
     * @param fake
     *            an instance of the fake class
     * @param fakeMethods
     *            contains the set of fake methods collected from the fake class; each fake method is identified by a
     *            pair composed of "name" and "desc", where "name" is the method name, and "desc" is the JVM internal
     *            description of the parameters; once the real class modification is complete this set will be empty,
     *            unless no corresponding real method was found for any of its method identifiers
     */
    FakedClassModifier(@NonNull ClassReader cr, @NonNull Class<?> realClass, @NonNull MockUp<?> fake,
            @NonNull FakeMethods fakeMethods) {
        super(cr);
        fakedClass = realClass;
        this.fakeMethods = fakeMethods;

        ClassLoader classLoaderOfRealClass = realClass.getClassLoader();
        useClassLoadingBridgeForUpdatingFakeState = ClassLoad.isClassLoaderWithNoDirectAccess(classLoaderOfRealClass);
        inferUseOfClassLoadingBridge(classLoaderOfRealClass, fake);
    }

    /**
     * Infer use of class loading bridge.
     *
     * @param classLoaderOfRealClass
     *            the class loader of real class
     * @param fake
     *            the fake
     */
    private void inferUseOfClassLoadingBridge(@Nullable ClassLoader classLoaderOfRealClass, @NonNull Object fake) {
        setUseClassLoadingBridge(classLoaderOfRealClass);

        if (!useClassLoadingBridge && !isPublic(fake.getClass().getModifiers())) {
            useClassLoadingBridge = true;
        }
    }

    @Override
    public MethodVisitor visitMethod(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            String @Nullable [] exceptions) {
        if ((access & ABSTRACT_OR_SYNTHETIC) != 0) {
            if (isAbstract(access)) {
                // Marks a matching fake method (if any) as having the corresponding faked method.
                fakeMethods.findMethod(access, name, desc, signature);
            }

            return cw.visitMethod(access, name, desc, signature, exceptions);
        }

        isConstructor = "<init>".equals(name);

        if ((isConstructor && isFakedSuperclass()) || !hasFake(access, name, desc, signature)) {
            return cw.visitMethod(access, name, desc, signature, exceptions);
        }

        startModifiedMethodVersion(access, name, desc, signature, exceptions);

        if (isNative(methodAccess)) {
            generateCodeForInterceptedNativeMethod();
            return methodAnnotationsVisitor;
        }

        return copyOriginalImplementationWithInjectedInterceptionCode();
    }

    /**
     * Has fake.
     *
     * @param access
     *            the access
     * @param name
     *            the name
     * @param desc
     *            the desc
     * @param signature
     *            the signature
     *
     * @return true, if successful
     */
    private boolean hasFake(int access, @NonNull String name, @NonNull String desc, @Nullable String signature) {
        String fakeName = getCorrespondingFakeName(name);
        fakeMethod = fakeMethods.findMethod(access, fakeName, desc, signature);
        return fakeMethod != null;
    }

    /**
     * Get corresponding fake name.
     *
     * @param name
     *            the name
     *
     * @return the string
     */
    @NonNull
    private static String getCorrespondingFakeName(@NonNull String name) {
        if ("<init>".equals(name)) {
            return "$init";
        }

        if ("<clinit>".equals(name)) {
            return "$clinit";
        }

        return name;
    }

    /**
     * Checks if is faked superclass.
     *
     * @return true, if successful
     */
    private boolean isFakedSuperclass() {
        return fakedClass != fakeMethods.getRealClass();
    }

    /**
     * Generate code for intercepted native method.
     */
    private void generateCodeForInterceptedNativeMethod() {
        generateCallToUpdateFakeState();
        generateCallToFakeMethod();
        generateMethodReturn();
        mw.visitMaxStack(1); // dummy value, real one is calculated by ASM
    }

    @Override
    protected void generateInterceptionCode() {
        Label startOfRealImplementation = null;

        if (!isStatic(methodAccess) && !isConstructor && isFakedSuperclass()) {
            Class<?> targetClass = fakeMethods.getRealClass();

            if (sameInstance(fakedClass.getClassLoader(), targetClass.getClassLoader())) {
                startOfRealImplementation = new Label();
                mw.visitVarInsn(ALOAD, 0);
                mw.visitTypeInsn(INSTANCEOF, JavaType.getInternalName(targetClass));
                mw.visitJumpInsn(IFEQ, startOfRealImplementation);
            }
        }

        generateCallToUpdateFakeState();

        if (isConstructor) {
            generateConditionalCallForFakedConstructor();
        } else {
            generateConditionalCallForFakedMethod(startOfRealImplementation);
        }
    }

    /**
     * Generate call to update fake state.
     */
    private void generateCallToUpdateFakeState() {
        if (useClassLoadingBridgeForUpdatingFakeState) {
            generateCallToControlMethodThroughClassLoadingBridge();
            mw.visitTypeInsn(CHECKCAST, "java/lang/Boolean");
            mw.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
        } else {
            mw.visitLdcInsn(fakeMethods.getFakeClassInternalName());
            generateCodeToPassThisOrNullIfStaticMethod();
            mw.visitIntInsn(SIPUSH, fakeMethod.getIndexForFakeState());
            mw.visitMethodInsn(INVOKESTATIC, "mockit/internal/state/TestRun", "updateFakeState",
                    "(Ljava/lang/String;Ljava/lang/Object;I)Z", false);
        }
    }

    /**
     * Generate call to control method through class loading bridge.
     */
    private void generateCallToControlMethodThroughClassLoadingBridge() {
        generateCodeToObtainInstanceOfClassLoadingBridge(FakeBridge.MB);

        // First and second "invoke" arguments:
        generateCodeToPassThisOrNullIfStaticMethod();
        mw.visitInsn(ACONST_NULL);

        // Create array for call arguments (third "invoke" argument):
        generateCodeToCreateArrayOfObject(2);

        int i = 0;
        generateCodeToFillArrayElement(i, fakeMethods.getFakeClassInternalName());
        i++;
        generateCodeToFillArrayElement(i, fakeMethod.getIndexForFakeState());

        generateCallToInvocationHandler();
    }

    /**
     * Generate conditional call for faked method.
     *
     * @param startOfRealImplementation
     *            the start of real implementation
     */
    private void generateConditionalCallForFakedMethod(@Nullable Label startOfRealImplementation) {
        if (startOfRealImplementation == null) {
            // noinspection AssignmentToMethodParameter
            startOfRealImplementation = new Label();
        }

        mw.visitJumpInsn(IFEQ, startOfRealImplementation);
        generateCallToFakeMethod();
        generateMethodReturn();
        mw.visitLabel(startOfRealImplementation);
    }

    /**
     * Generate conditional call for faked constructor.
     */
    private void generateConditionalCallForFakedConstructor() {
        Label startOfRealImplementation = new Label();
        // Consume the state check before calling the fake, just as for ordinary methods.
        mw.visitJumpInsn(IFEQ, startOfRealImplementation);
        generateCallToFakeMethod();

        if (shouldUseClassLoadingBridge()) {
            mw.visitLdcInsn(VOID_TYPE);
            mw.visitJumpInsn(IF_ACMPEQ, startOfRealImplementation);
        } else if (fakeMethod.hasInvocationParameter()) {
            mw.visitJumpInsn(IFNE, startOfRealImplementation);
        }

        mw.visitInsn(RETURN);
        mw.visitLabel(startOfRealImplementation);
    }

    /**
     * Generates an early fake interception check for constructors that use {@code this()} delegation. The check runs
     * before any of the original argument-creation bytecode so that exceptions thrown while building the arguments to
     * {@code this()} cannot escape when the fake is active.
     * <p>
     * When the fake is active the method:
     * <ol>
     * <li>Initialises {@code this} via the direct superclass's no-argument constructor (which must exist).</li>
     * <li>Calls the fake {@code $init} method with the original constructor's parameters.</li>
     * <li>Returns immediately, skipping the {@code this()} delegation entirely.</li>
     * </ol>
     * When the fake is not active (or the superclass has no no-argument constructor) execution falls through to
     * {@code originalCodeLabel} and the original constructor body runs normally.
     */
    @Override
    protected void generateEarlyInterceptionCodeForThisDelegationConstructor(@NonNull Label originalCodeLabel) {
        if (!canInvokeNoArgSuperConstructor()) {
            // Cannot safely initialise 'this' – fall back to post-this() interception only
            mw.visitLabel(originalCodeLabel);
            return;
        }

        // Check whether the fake is active, passing null for 'this' (which is still uninitialized here)
        generateCallToUpdateFakeStateWithNullInstance(); // leaves Z on stack

        // If not active, jump to the original constructor body
        mw.visitJumpInsn(IFEQ, originalCodeLabel);

        // --- Fake-active path ---
        // Initialise 'this' via the direct superclass's no-argument constructor so that RETURN is legal
        mw.visitVarInsn(ALOAD, 0);
        mw.visitMethodInsn(INVOKESPECIAL, superClassName, "<init>", "()V", false);

        // Call the fake $init method (ALOAD_0 is now a properly-initialised reference)
        generateCallToFakeMethod();

        // If the fake has an Invocation parameter, shouldProceedIntoConstructor() left a Z on the stack.
        // Calling the fake with Invocation IS supported (e.g., inv.getInvokedInstance(), inv.getInvocationCount()),
        // but inv.proceed() is not: this path has already initialised 'this' via the superclass no-arg constructor
        // rather than via the original this() chain, so proceeding would require re-running the original
        // argument-creation code. We therefore discard the shouldProceedIntoConstructor() result and always return.
        if (fakeMethod.hasInvocationParameter()) {
            mw.visitInsn(POP);
        }

        mw.visitInsn(RETURN);

        // --- Original-code path ---
        mw.visitLabel(originalCodeLabel);
    }

    /**
     * Checks access from the subclass that will execute the generated invokespecial instruction.
     *
     * @return true, if successful
     */
    private boolean canInvokeNoArgSuperConstructor() {
        Class<?> superClass = fakedClass.getSuperclass();

        // superClass is null only for java.lang.Object itself, which cannot realistically be faked
        // with a constructor mock; treat it as "no no-arg constructor" to fall back safely.
        if (superClass == null) {
            return false;
        }

        try {
            int modifiers = superClass.getDeclaredConstructor().getModifiers();
            if (isPublic(modifiers) || isProtected(modifiers)) {
                return true;
            }
            if (isPrivate(modifiers)) {
                return fakedClass.isNestmateOf(superClass);
            }
            return sameInstance(fakedClass.getClassLoader(), superClass.getClassLoader())
                    && fakedClass.getPackageName().equals(superClass.getPackageName());
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /**
     * Like {@link #generateCallToUpdateFakeState()}, but always passes {@code null} as the mocked-instance argument.
     * This is used at the very start of a constructor (before {@code super()}/{@code this()} has been called) when
     * {@code this} is still an {@code uninitializedThis} reference and cannot legally be passed to a static method.
     */
    private void generateCallToUpdateFakeStateWithNullInstance() {
        if (useClassLoadingBridgeForUpdatingFakeState) {
            generateCodeToObtainInstanceOfClassLoadingBridge(FakeBridge.MB);
            mw.visitInsn(ACONST_NULL); // null for 'this' (uninitialized)
            mw.visitInsn(ACONST_NULL);
            generateCodeToCreateArrayOfObject(2);
            int i = 0;
            generateCodeToFillArrayElement(i, fakeMethods.getFakeClassInternalName());
            i++;
            generateCodeToFillArrayElement(i, fakeMethod.getIndexForFakeState());
            generateCallToInvocationHandler();
            mw.visitTypeInsn(CHECKCAST, "java/lang/Boolean");
            mw.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
        } else {
            mw.visitLdcInsn(fakeMethods.getFakeClassInternalName());
            mw.visitInsn(ACONST_NULL); // null for 'this' (uninitialized)
            mw.visitIntInsn(SIPUSH, fakeMethod.getIndexForFakeState());
            mw.visitMethodInsn(INVOKESTATIC, "mockit/internal/state/TestRun", "updateFakeState",
                    "(Ljava/lang/String;Ljava/lang/Object;I)Z", false);
        }
    }

    /**
     * Generate call to fake method.
     */
    private void generateCallToFakeMethod() {
        if (shouldUseClassLoadingBridge()) {
            generateCallToFakeMethodThroughClassLoadingBridge();
        } else {
            generateDirectCallToFakeMethod();
        }
    }

    /**
     * Should use class loading bridge.
     *
     * @return true, if successful
     */
    private boolean shouldUseClassLoadingBridge() {
        return useClassLoadingBridge || !fakeMethod.isPublic();
    }

    /**
     * Generate call to fake method through class loading bridge.
     */
    private void generateCallToFakeMethodThroughClassLoadingBridge() {
        generateCodeToObtainInstanceOfClassLoadingBridge(FakeMethodBridge.MB);

        // First and second "invoke" arguments:
        boolean isStatic = generateCodeToPassThisOrNullIfStaticMethod();
        mw.visitInsn(ACONST_NULL);

        // Create array for call arguments (third "invoke" argument):
        JavaType[] argTypes = JavaType.getArgumentTypes(methodDesc);
        generateCodeToCreateArrayOfObject(6 + argTypes.length);

        int i = 0;
        generateCodeToFillArrayElement(i, fakeMethods.getFakeClassInternalName());
        i++;
        generateCodeToFillArrayElement(i, classDesc);
        i++;
        generateCodeToFillArrayElement(i, methodAccess);
        i++;

        if (fakeMethod.hasInvocationParameterOnly()) {
            generateCodeToFillArrayElement(i, methodName);
            i++;
            generateCodeToFillArrayElement(i, methodDesc);
        } else {
            generateCodeToFillArrayElement(i, fakeMethod.name);
            i++;
            generateCodeToFillArrayElement(i, fakeMethod.desc);
        }
        i++;

        generateCodeToFillArrayElement(i, fakeMethod.getIndexForFakeState());
        i++;

        generateCodeToFillArrayWithParameterValues(argTypes, i, isStatic ? 0 : 1);
        generateCallToInvocationHandler();
    }

    /**
     * Generate direct call to fake method.
     */
    private void generateDirectCallToFakeMethod() {
        String fakeClassDesc = fakeMethods.getFakeClassInternalName();
        int invokeOpcode;

        if (fakeMethod.isStatic()) {
            invokeOpcode = INVOKESTATIC;
        } else {
            generateCodeToObtainFakeInstance(fakeClassDesc);
            invokeOpcode = INVOKEVIRTUAL;
        }

        boolean canProceedIntoConstructor = generateArgumentsForFakeMethodInvocation();
        mw.visitMethodInsn(invokeOpcode, fakeClassDesc, fakeMethod.name, fakeMethod.desc, false);

        if (canProceedIntoConstructor) {
            mw.visitMethodInsn(INVOKEVIRTUAL, "mockit/internal/faking/FakeInvocation", "shouldProceedIntoConstructor",
                    "()Z", false);
        }
    }

    /**
     * Generate code to obtain fake instance.
     *
     * @param fakeClassDesc
     *            the fake class desc
     */
    private void generateCodeToObtainFakeInstance(@NonNull String fakeClassDesc) {
        mw.visitLdcInsn(fakeClassDesc);
        generateCodeToPassThisOrNullIfStaticMethod();
        mw.visitMethodInsn(INVOKESTATIC, "mockit/internal/state/TestRun", "getFake",
                "(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;", false);
        mw.visitTypeInsn(CHECKCAST, fakeClassDesc);
    }

    /**
     * Generate arguments for fake method invocation.
     *
     * @return true, if successful
     */
    private boolean generateArgumentsForFakeMethodInvocation() {
        String fakedDesc = fakeMethod.hasInvocationParameterOnly() ? methodDesc
                : fakeMethod.fakeDescWithoutInvocationParameter;
        JavaType[] argTypes = JavaType.getArgumentTypes(fakedDesc);
        int varIndex = isStatic(methodAccess) ? 0 : 1;
        boolean canProceedIntoConstructor = false;

        if (fakeMethod.hasInvocationParameter()) {
            generateCallToCreateNewFakeInvocation(argTypes, varIndex);

            // When invoking a constructor, the invocation object will need to be consulted for proceeding:
            if (isConstructor) {
                mw.visitInsn(fakeMethod.isStatic() ? DUP : DUP_X1);
                canProceedIntoConstructor = true;
            }
        }

        if (!fakeMethod.hasInvocationParameterOnly()) {
            passArgumentsForFakeMethodCall(argTypes, varIndex);
        }

        return canProceedIntoConstructor;
    }

    /**
     * Generate call to create new fake invocation.
     *
     * @param argTypes
     *            the arg types
     * @param initialParameterIndex
     *            the initial parameter index
     */
    private void generateCallToCreateNewFakeInvocation(JavaType @NonNull [] argTypes,
            @NonNegative int initialParameterIndex) {
        generateCodeToPassThisOrNullIfStaticMethod();

        int argCount = argTypes.length;

        if (argCount == 0) {
            mw.visitInsn(ACONST_NULL);
        } else {
            generateCodeToCreateArrayOfObject(argCount);
            generateCodeToFillArrayWithParameterValues(argTypes, 0, initialParameterIndex);
        }

        mw.visitLdcInsn(fakeMethods.getFakeClassInternalName());
        mw.visitIntInsn(SIPUSH, fakeMethod.getIndexForFakeState());
        mw.visitLdcInsn(classDesc);
        mw.visitLdcInsn(methodName);
        mw.visitLdcInsn(methodDesc);

        mw.visitMethodInsn(INVOKESTATIC, "mockit/internal/faking/FakeInvocation", "create",
                "(Ljava/lang/Object;[Ljava/lang/Object;Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)"
                        + "Lmockit/internal/faking/FakeInvocation;",
                false);
    }

    /**
     * Pass arguments for fake method call.
     *
     * @param argTypes
     *            the arg types
     * @param varIndex
     *            the var index
     */
    private void passArgumentsForFakeMethodCall(JavaType @NonNull [] argTypes, @NonNegative int varIndex) {
        boolean forGenericMethod = fakeMethod.isForGenericMethod();

        for (JavaType argType : argTypes) {
            int opcode = argType.getOpcode(ILOAD);
            mw.visitVarInsn(opcode, varIndex);

            if (forGenericMethod && argType instanceof ReferenceType) {
                String typeDesc = ((ReferenceType) argType).getInternalName();
                mw.visitTypeInsn(CHECKCAST, typeDesc);
            }

            varIndex += argType.getSize();
        }
    }

    /**
     * Generate method return.
     */
    private void generateMethodReturn() {
        if (shouldUseClassLoadingBridge() || fakeMethod.isAdvice) {
            generateReturnWithObjectAtTopOfTheStack(methodDesc);
        } else {
            JavaType returnType = JavaType.getReturnType(methodDesc);
            mw.visitInsn(returnType.getOpcode(IRETURN));
        }
    }
}
