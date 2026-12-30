/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import static java.lang.reflect.Modifier.isNative;

import static mockit.internal.util.ObjectMethods.isMethodFromObject;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import mockit.internal.ClassLoadingBridge;
import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.reflection.GenericTypeReflection.GenericSignature;
import mockit.internal.state.TestRun;
import mockit.internal.util.MethodFormatter;
import mockit.internal.util.TypeDescriptor;
import mockit.internal.util.Utilities;

/**
 * A container for the fake methods "collected" from a fake class.
 */
final class FakeMethods {
    /** The real class. */
    @NonNull
    private final Class<?> realClass;
    /** The target type is a class. */
    private final boolean targetTypeIsAClass;
    /** The reentrant real class. */
    private final boolean reentrantRealClass;
    /** The methods. */
    @NonNull
    private final List<FakeMethod> methods;
    /** The advice method. */
    @Nullable
    private FakeMethod adviceMethod;
    /** The type parameters to type arguments. */
    @NonNull
    private final GenericTypeReflection typeParametersToTypeArguments;
    /** The fake class internal name. */
    @NonNull
    private String fakeClassInternalName;
    /** The fake states. */
    @Nullable
    private List<FakeState> fakeStates;

    /**
     * The Class FakeMethod.
     */
    final class FakeMethod {
        /** The access. */
        private final int access;
        /** The name. */
        @NonNull
        final String name;
        /** The desc. */
        @NonNull
        final String desc;
        /** The is by name only. */
        private final boolean isByNameOnly;
        /** The is advice. */
        final boolean isAdvice;
        /** The fake desc without invocation parameter. */
        @NonNull
        final String fakeDescWithoutInvocationParameter;
        /** The has matching real method. */
        private boolean hasMatchingRealMethod;
        /** The fake signature. */
        @Nullable
        private GenericSignature fakeSignature;
        /** The index for fake state. */
        private int indexForFakeState;
        /** The native real method. */
        private boolean nativeRealMethod;

        /**
         * Instantiates a new fake method.
         *
         * @param access
         *            the access
         * @param name
         *            the name
         * @param desc
         *            the desc
         */
        private FakeMethod(int access, @NonNull String name, @NonNull String desc) {
            this.access = access;
            this.name = name;
            this.desc = desc;

            if (desc.contains("Lmockit/Invocation;")) {
                fakeDescWithoutInvocationParameter = '(' + desc.substring(20);
                isByNameOnly = name.charAt(0) != '$' && fakeDescWithoutInvocationParameter.startsWith("()");
                isAdvice = "$advice".equals(name) && "()Ljava/lang/Object;".equals(fakeDescWithoutInvocationParameter);
            } else {
                fakeDescWithoutInvocationParameter = desc;
                isByNameOnly = false;
                isAdvice = false;
            }

            hasMatchingRealMethod = false;
            indexForFakeState = -1;
        }

        /**
         * Has invocation parameter.
         *
         * @return true, if successful
         */
        @SuppressWarnings("StringEquality")
        boolean hasInvocationParameter() {
            return desc != fakeDescWithoutInvocationParameter;
        }

        /**
         * Has invocation parameter only.
         *
         * @return true, if successful
         */
        boolean hasInvocationParameterOnly() {
            return isByNameOnly || isAdvice;
        }

        /**
         * Is match.
         *
         * @param realAccess
         *            the real access
         * @param realName
         *            the real name
         * @param realDesc
         *            the real desc
         * @param signature
         *            the signature
         *
         * @return true, if successful
         */
        boolean isMatch(int realAccess, @NonNull String realName, @NonNull String realDesc,
                @Nullable String signature) {
            if (name.equals(realName) && hasMatchingParameters(realDesc, signature)) {
                hasMatchingRealMethod = true;
                nativeRealMethod = isNative(realAccess);
                return true;
            }

            return false;
        }

        /**
         * Has matching parameters.
         *
         * @param methodDesc
         *            the method desc
         * @param signature
         *            the signature
         *
         * @return true, if successful
         */
        private boolean hasMatchingParameters(@NonNull String methodDesc, @Nullable String signature) {
            boolean sameParametersIgnoringGenerics = fakeDescWithoutInvocationParameter.equals(methodDesc);

            if (sameParametersIgnoringGenerics || signature == null) {
                return sameParametersIgnoringGenerics;
            }

            if (fakeSignature == null) {
                fakeSignature = typeParametersToTypeArguments.parseSignature(fakeDescWithoutInvocationParameter);
            }

            return fakeSignature.satisfiesGenericSignature(signature);
        }

        /**
         * Is match by name.
         *
         * @param realName
         *            the real name
         *
         * @return true, if successful
         */
        boolean isMatchByName(@NonNull String realName) {
            return isByNameOnly && name.equals(realName);
        }

        /**
         * Gets the real class.
         *
         * @return the real class
         */
        @NonNull
        Class<?> getRealClass() {
            return realClass;
        }

        /**
         * Gets the index for fake state.
         *
         * @return the index for fake state
         */
        int getIndexForFakeState() {
            return indexForFakeState;
        }

        /**
         * Checks if is static.
         *
         * @return true, if successful
         */
        boolean isStatic() {
            return Modifier.isStatic(access);
        }

        /**
         * Checks if is public.
         *
         * @return true, if successful
         */
        boolean isPublic() {
            return Modifier.isPublic(access);
        }

        /**
         * Checks if is for generic method.
         *
         * @return true, if successful
         */
        boolean isForGenericMethod() {
            return fakeSignature != null;
        }

        /**
         * Checks if is for native method.
         *
         * @return true, if successful
         */
        boolean isForNativeMethod() {
            return nativeRealMethod;
        }

        /**
         * Requires fake state.
         *
         * @return true, if successful
         */
        boolean requiresFakeState() {
            return hasInvocationParameter() || reentrantRealClass;
        }

        /**
         * Can be reentered.
         *
         * @return true, if successful
         */
        boolean canBeReentered() {
            return targetTypeIsAClass && !nativeRealMethod;
        }

        // Shared helper used by FakeState to render @Mock invocation constraint violations.
        /**
         * Error message.
         *
         * @param quantifier
         *            the quantifier
         * @param numExpectedInvocations
         *            the num expected invocations
         * @param timesInvoked
         *            the times invoked
         *
         * @return the string
         */
        @NonNull
        String errorMessage(@NonNull String quantifier, int numExpectedInvocations, int timesInvoked) {
            String nameAndDesc = name + desc;
            return "Expected " + quantifier + ' ' + numExpectedInvocations + " invocation(s) of "
                    + new MethodFormatter(fakeClassInternalName, nameAndDesc) + ", but was invoked " + timesInvoked
                    + " time(s)";
        }
    }

    /**
     * Instantiates a new fake methods.
     *
     * @param realClass
     *            the real class
     * @param targetType
     *            the target type
     */
    FakeMethods(@NonNull Class<?> realClass, @Nullable Type targetType) {
        this.realClass = realClass;

        if (targetType == null || realClass == targetType) {
            targetTypeIsAClass = true;
        } else {
            Class<?> targetClass = Utilities.getClassType(targetType);
            targetTypeIsAClass = !targetClass.isInterface();
        }

        reentrantRealClass = targetTypeIsAClass
                && ClassLoadingBridge.instanceOfClassThatParticipatesInClassLoading(realClass);
        methods = new ArrayList<>();
        typeParametersToTypeArguments = new GenericTypeReflection(realClass, targetType);
        fakeClassInternalName = "";
    }

    /**
     * Gets the real class.
     *
     * @return the real class
     */
    @NonNull
    Class<?> getRealClass() {
        return realClass;
    }

    /**
     * Add method.
     *
     * @param fromSuperClass
     *            the from super class
     * @param access
     *            the access
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return the fake method
     */
    @Nullable
    FakeMethod addMethod(boolean fromSuperClass, int access, @NonNull String name, @NonNull String desc) {
        if (fromSuperClass && isMethodAlreadyAdded(name, desc)) {
            return null;
        }

        FakeMethod fakeMethod = new FakeMethod(access, name, desc);

        if (fakeMethod.isAdvice) {
            adviceMethod = fakeMethod;
        } else {
            methods.add(fakeMethod);
        }

        return fakeMethod;
    }

    /**
     * Is method already added.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    private boolean isMethodAlreadyAdded(@NonNull String name, @NonNull String desc) {
        int p = desc.lastIndexOf(')');
        String params = desc.substring(0, p + 1);

        for (FakeMethod fakeMethod : methods) {
            if (fakeMethod.name.equals(name) && fakeMethod.desc.startsWith(params)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Add fake state.
     *
     * @param fakeState
     *            the fake state
     */
    void addFakeState(@NonNull FakeState fakeState) {
        if (fakeStates == null) {
            fakeStates = new ArrayList<>(4);
        }

        fakeState.fakeMethod.indexForFakeState = fakeStates.size();
        fakeStates.add(fakeState);
    }

    /**
     * Finds a fake method with the same signature of a given real method, if previously collected from the fake class.
     * Also handles "match-by-name-only" fake methods with only the <code>Invocation</code> parameter, and the
     * <code>$advice</code> fake method.
     * <p>
     * This operation can be performed only once for any given fake method in this container, so that after the last
     * real method is processed there should be no fake methods left unused in the container.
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
     * @return the fake method
     */
    @Nullable
    FakeMethod findMethod(int access, @NonNull String name, @NonNull String desc, @Nullable String signature) {
        FakeMethod fakeMethodMatchingByNameOnly = null;

        for (FakeMethod fakeMethod : methods) {
            if (fakeMethod.isMatch(access, name, desc, signature)) {
                // Mocking native methods with IntrinsicCandidate annotations will cause the VM to terminate illegally.
                if (isNative(access) && hasIntrinsicCandidateAnnotation(getRealClass(), name, desc)) {
                    throw new UnsupportedOperationException(
                            "Native methods annotated with IntrinsicCandidate cannot be mocked: "
                                    + getRealClass().getSimpleName() + "#" + name);
                }
                return fakeMethod;
            }

            if (fakeMethod.isMatchByName(name)) {
                fakeMethodMatchingByNameOnly = fakeMethod;
            }
        }

        if (fakeMethodMatchingByNameOnly != null) {
            return fakeMethodMatchingByNameOnly;
        }

        if (adviceMethod != null && !isNative(access) && !isConstructorOrClassInitialization(name)
                && !isMethodFromObject(name, desc)) {
            return adviceMethod;
        }

        return null;
    }

    /**
     * Has intrinsic candidate annotation.
     *
     * @param clazz
     *            the clazz
     * @param methodName
     *            the method name
     * @param methodDescriptor
     *            the method descriptor
     *
     * @return true, if successful
     */
    private boolean hasIntrinsicCandidateAnnotation(Class<?> clazz, String methodName, String methodDescriptor) {
        Class<?>[] parameterTypes = TypeDescriptor.getParameterTypes(methodDescriptor);

        try {
            // All access modifiers
            Method method = clazz.getDeclaredMethod(methodName, parameterTypes);
            Annotation[] annotations = method.getAnnotations();

            for (Annotation annotation : annotations) {
                String annotationName = annotation.annotationType().getSimpleName();
                // JDK11: jdk.internal.HotSpotIntrinsicCandidate
                // JDK17, 21: jdk.internal.vm.annotation.IntrinsicCandidate
                if (annotationName.contains("IntrinsicCandidate")) {
                    return true;
                }
            }
        } catch (NoSuchMethodException e) {
            return false;
        }
        return false;
    }

    /**
     * Is constructor or class initialization.
     *
     * @param memberName
     *            the member name
     *
     * @return true, if successful
     */
    private static boolean isConstructorOrClassInitialization(@NonNull String memberName) {
        return "$init".equals(memberName) || "$clinit".equals(memberName);
    }

    /**
     * Gets the fake class internal name.
     *
     * @return the fake class internal name
     */
    @NonNull
    String getFakeClassInternalName() {
        return fakeClassInternalName;
    }

    /**
     * Sets the fake class internal name.
     *
     * @param fakeClassInternalName
     *            the fake class internal name
     */
    void setFakeClassInternalName(@NonNull String fakeClassInternalName) {
        this.fakeClassInternalName = fakeClassInternalName.intern();
    }

    /**
     * Has unused fakes.
     *
     * @return true, if successful
     */
    boolean hasUnusedFakes() {
        if (adviceMethod != null) {
            return true;
        }

        for (FakeMethod method : methods) {
            if (!method.hasMatchingRealMethod) {
                return true;
            }
        }

        return false;
    }

    /**
     * Report an ordinary fake method when the entire target hierarchy was left unchanged.
     */
    void checkForUnmatchedMethods() {
        for (FakeMethod method : methods) {
            if (!method.hasMatchingRealMethod && !method.name.equals("$init") && !method.name.equals("$clinit")) {
                throw new IllegalArgumentException(
                        "No matching real method for " + realClass.getName() + '#' + method.name + method.desc);
            }
        }
    }

    /**
     * Register fake states.
     *
     * @param fake
     *            the fake
     * @param forStartupFake
     *            the for startup fake
     */
    void registerFakeStates(@NonNull Object fake, boolean forStartupFake) {
        if (fakeStates != null) {
            FakeStates allFakeStates = TestRun.getFakeStates();

            if (forStartupFake) {
                allFakeStates.addStartupFakeAndItsFakeStates(fake, fakeStates);
            } else {
                allFakeStates.addFakeAndItsFakeStates(fake, fakeStates);
            }
        }
    }
}
