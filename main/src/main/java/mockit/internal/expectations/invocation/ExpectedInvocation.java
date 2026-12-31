/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import static mockit.internal.util.TypeDescriptor.getClassForType;
import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;
import java.util.Map;

import mockit.asm.types.JavaType;
import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.state.MockedTypeCascade;
import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.reflection.GenericTypeReflection.GenericSignature;
import mockit.internal.state.TestRun;
import mockit.internal.util.ClassLoad;
import mockit.internal.util.DefaultValues;
import mockit.internal.util.ObjectMethods;
import mockit.internal.util.StackTrace;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ExpectedInvocation.
 */
@SuppressWarnings("OverlyComplexClass")
public final class ExpectedInvocation {
    /** The undefined default return. */
    @NonNull
    private static final Object UNDEFINED_DEFAULT_RETURN = new Object();

    /** The instance. */
    @Nullable
    public final Object instance;
    /** The replacement instance. */
    @Nullable
    public Object replacementInstance;
    /** The match instance. */
    public boolean matchInstance;
    /** The arguments. */
    @NonNull
    public final InvocationArguments arguments;
    /** The invocation cause. */
    @Nullable
    private final ExpectationError invocationCause;
    /** The default return value. */
    @Nullable
    Object defaultReturnValue;

    /**
     * Instantiates a new expected invocation.
     *
     * @param mock
     *            the mock
     * @param mockedClassDesc
     *            the mocked class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param genericSignature
     *            the generic signature
     * @param args
     *            the args
     */
    public ExpectedInvocation(@Nullable Object mock, @NonNull String mockedClassDesc, @NonNull String mockNameAndDesc,
            @Nullable String genericSignature, @NonNull Object[] args) {
        instance = mock;
        arguments = new InvocationArguments(0, mockedClassDesc, mockNameAndDesc, genericSignature, args);
        invocationCause = null;
        defaultReturnValue = determineDefaultReturnValueFromMethodSignature();
    }

    /**
     * Instantiates a new expected invocation.
     *
     * @param mock
     *            the mock
     * @param access
     *            the access
     * @param mockedClassDesc
     *            the mocked class desc
     * @param mockNameAndDesc
     *            the mock name and desc
     * @param matchInstance
     *            the match instance
     * @param genericSignature
     *            the generic signature
     * @param args
     *            the args
     */
    public ExpectedInvocation(@Nullable Object mock, int access, @NonNull String mockedClassDesc,
            @NonNull String mockNameAndDesc, boolean matchInstance, @Nullable String genericSignature,
            @NonNull Object[] args) {
        instance = mock;
        this.matchInstance = matchInstance;
        arguments = new InvocationArguments(access, mockedClassDesc, mockNameAndDesc, genericSignature, args);
        invocationCause = new ExpectationError();
        defaultReturnValue = determineDefaultReturnValueFromMethodSignature();
    }

    /**
     * Gets the invocation cause.
     *
     * @return the invocation cause
     */
    @Nullable
    public AssertionError getInvocationCause() {
        return invocationCause;
    }

    /**
     * Determine default return value from method signature.
     *
     * @return the object
     */
    @NonNull
    private Object determineDefaultReturnValueFromMethodSignature() {
        if (instance != null) {
            Object rv = ObjectMethods.evaluateOverride(instance, getMethodNameAndDescription(), getArgumentValues());

            if (rv != null) {
                return rv;
            }
        }

        return UNDEFINED_DEFAULT_RETURN;
    }

    // Simple getters
    // //////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Gets the class desc.
     *
     * @return the class desc
     */
    @NonNull
    public String getClassDesc() {
        return arguments.classDesc;
    }

    /**
     * Gets the class name.
     *
     * @return the class name
     */
    @NonNull
    public String getClassName() {
        return arguments.getClassName();
    }

    /**
     * Gets the method name and description.
     *
     * @return the method name and description
     */
    @NonNull
    public String getMethodNameAndDescription() {
        return arguments.methodNameAndDesc;
    }

    /**
     * Gets the argument values.
     *
     * @return the argument values
     */
    @NonNull
    public Object[] getArgumentValues() {
        return arguments.getValues();
    }

    /**
     * Checks if is constructor.
     *
     * @return true, if successful
     */
    public boolean isConstructor() {
        return arguments.isForConstructor();
    }

    /**
     * Gets the signature with resolved return type.
     *
     * @return the signature with resolved return type
     */
    @NonNull
    public String getSignatureWithResolvedReturnType() {
        String signature = arguments.genericSignature;

        if (signature != null) {
            // TODO: cache it for use in return type conversion, cascading, etc.
            String classDesc = getClassDesc();
            Class<?> mockedClass = instance != null ? instance.getClass() : ClassLoad.loadByInternalName(classDesc);
            GenericTypeReflection reflection = new GenericTypeReflection(mockedClass, null);
            signature = reflection.resolveSignature(classDesc, signature);

            char firstTypeChar = signature.charAt(signature.indexOf(')') + 1);

            if (firstTypeChar != 'T' && firstTypeChar != '[') {
                return signature;
            }
        }

        return arguments.methodNameAndDesc;
    }

    // Matching based on instance or mocked type
    // ///////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Is match.
     *
     * @param mock
     *            the mock
     * @param invokedClassDesc
     *            the invoked class desc
     * @param invokedMethod
     *            the invoked method
     *
     * @return true, if successful
     */
    public boolean isMatch(@Nullable Object mock, @NonNull String invokedClassDesc, @NonNull String invokedMethod) {
        return (invokedClassDesc.equals(getClassDesc()) || (mock != null && TestRun.mockFixture().isCaptured(mock)))
                && (isMatchingGenericMethod(mock, invokedMethod) || isMatchingMethod(invokedMethod));
    }

    /**
     * Is matching generic method.
     *
     * @param mock
     *            the mock
     * @param invokedMethod
     *            the invoked method
     *
     * @return true, if successful
     */
    private boolean isMatchingGenericMethod(@Nullable Object mock, @NonNull String invokedMethod) {
        if (mock != null && instance != null) {
            String genericSignature = arguments.genericSignature;

            if (genericSignature != null) {
                Class<?> mockedClass = mock.getClass();

                if (mockedClass != instance.getClass()) {
                    GenericTypeReflection typeReflection = new GenericTypeReflection(mockedClass, null);
                    GenericSignature parsedSignature = typeReflection.parseSignature(genericSignature);
                    return parsedSignature.satisfiesSignature(invokedMethod) && isMatchingMethodName(invokedMethod);
                }
            }
        }

        return false;
    }

    /**
     * Is matching method.
     *
     * @param invokedMethod
     *            the invoked method
     *
     * @return true, if successful
     */
    private boolean isMatchingMethod(@NonNull String invokedMethod) {
        int returnTypeStartPos = getReturnTypePosition(invokedMethod);

        if (returnTypeStartPos < 0) {
            return false;
        }

        if (haveSameReturnTypes(invokedMethod, returnTypeStartPos)) {
            return true;
        }

        // At this point the methods are known to differ only in return type, so check if the return type of
        // the recorded one is assignable to the return type of the one invoked:
        return isReturnTypeOfRecordedMethodAssignableToReturnTypeOfInvokedMethod(invokedMethod, returnTypeStartPos);
    }

    /**
     * Is matching method name.
     *
     * @param invokedMethod
     *            the invoked method
     *
     * @return true, if successful
     */
    private boolean isMatchingMethodName(@NonNull String invokedMethod) {
        int methodNameEndPos = invokedMethod.indexOf('(');
        String methodName = invokedMethod.substring(0, methodNameEndPos + 1);
        return getMethodNameAndDescription().startsWith(methodName);
    }

    // Returns -1 if the method names or parameters are different.
    /**
     * Get return type position.
     *
     * @param invokedMethod
     *            the invoked method
     *
     * @return the int
     */
    private int getReturnTypePosition(@NonNull String invokedMethod) {
        String recordedMethod = getMethodNameAndDescription();
        int i = 0;

        while (true) {
            char c = recordedMethod.charAt(i);

            if (c != invokedMethod.charAt(i)) {
                return -1;
            }

            i++;

            if (c == ')') {
                return i;
            }
        }
    }

    /**
     * Have same return types.
     *
     * @param invokedMethod
     *            the invoked method
     * @param returnTypeStartPos
     *            the return type start pos
     *
     * @return true, if successful
     */
    private boolean haveSameReturnTypes(@NonNull String invokedMethod, @NonNegative int returnTypeStartPos) {
        String recordedMethod = getMethodNameAndDescription();
        int n = invokedMethod.length();

        if (n != recordedMethod.length()) {
            return false;
        }

        int j = returnTypeStartPos;

        while (true) {
            char c = recordedMethod.charAt(j);

            if (c != invokedMethod.charAt(j)) {
                return false;
            }

            j++;

            if (j == n) {
                return true;
            }
        }
    }

    /**
     * Is return type of recorded method assignable to return type of invoked method.
     *
     * @param invokedMethod
     *            the invoked method
     * @param returnTypeStartPos
     *            the return type start pos
     *
     * @return true, if successful
     */
    private boolean isReturnTypeOfRecordedMethodAssignableToReturnTypeOfInvokedMethod(@NonNull String invokedMethod,
            @NonNegative int returnTypeStartPos) {
        String recordedMethod = getMethodNameAndDescription();
        JavaType recordedRT = JavaType.getType(recordedMethod.substring(returnTypeStartPos));
        JavaType invokedRT = JavaType.getType(invokedMethod.substring(returnTypeStartPos));

        return getClassForType(invokedRT).isAssignableFrom(getClassForType(recordedRT));
    }

    /**
     * Is match.
     *
     * @param other
     *            the other
     *
     * @return true, if successful
     */
    public boolean isMatch(@NonNull ExpectedInvocation other) {
        return isMatch(other.instance, other.getClassDesc(), other.getMethodNameAndDescription(), null);
    }

    /**
     * Is match.
     *
     * @param replayInstance
     *            the replay instance
     * @param invokedClassDesc
     *            the invoked class desc
     * @param invokedMethod
     *            the invoked method
     * @param replacementMap
     *            the replacement map
     *
     * @return true, if successful
     */
    public boolean isMatch(@Nullable Object replayInstance, @NonNull String invokedClassDesc,
            @NonNull String invokedMethod, @Nullable Map<Object, Object> replacementMap) {
        return isMatch(replayInstance, invokedClassDesc, invokedMethod) && (arguments.isForConstructor()
                || !matchInstance || isEquivalentInstance(replayInstance, replacementMap));
    }

    /**
     * Is equivalent instance.
     *
     * @param mockedInstance
     *            the mocked instance
     * @param replacementMap
     *            the replacement map
     *
     * @return true, if successful
     */
    private boolean isEquivalentInstance(@Nullable Object mockedInstance,
            @Nullable Map<Object, Object> replacementMap) {
        return sameInstance(mockedInstance, instance) || (mockedInstance != null && instance != null
                && replacementMap != null && sameInstance(replacementMap.get(mockedInstance), instance));
    }

    // Creation of Error instances for invocation mismatch reporting
    // ///////////////////////////////////////////////////////////////////////

    /**
     * Error for unexpected invocation.
     *
     * @return the unexpected invocation
     */
    @NonNull
    public UnexpectedInvocation errorForUnexpectedInvocation() {
        String initialMessage = "Unexpected invocation of " + this;
        return newUnexpectedInvocationWithCause("Unexpected invocation", initialMessage);
    }

    /**
     * New unexpected invocation with cause.
     *
     * @param titleForCause
     *            the title for cause
     * @param initialMessage
     *            the initial message
     *
     * @return the unexpected invocation
     */
    @NonNull
    private UnexpectedInvocation newUnexpectedInvocationWithCause(@NonNull String titleForCause,
            @NonNull String initialMessage) {
        UnexpectedInvocation error = new UnexpectedInvocation(initialMessage);
        setErrorAsInvocationCause(titleForCause, error);
        return error;
    }

    /**
     * Set error as invocation cause.
     *
     * @param titleForCause
     *            the title for cause
     * @param error
     *            the error
     */
    private void setErrorAsInvocationCause(@NonNull String titleForCause, @NonNull Throwable error) {
        if (invocationCause != null) {
            invocationCause.defineCause(titleForCause, error);
        }
    }

    /**
     * Error for missing invocation.
     *
     * @param nonMatchingInvocations
     *            the non matching invocations
     *
     * @return the missing invocation
     */
    @NonNull
    public MissingInvocation errorForMissingInvocation(@NonNull List<ExpectedInvocation> nonMatchingInvocations) {
        StringBuilder errorMessage = new StringBuilder(200);
        errorMessage.append("Missing invocation to:\n").append(this);
        appendNonMatchingInvocations(errorMessage, nonMatchingInvocations);

        return newMissingInvocationWithCause("Missing invocation", errorMessage.toString());
    }

    /**
     * Error for missing invocations.
     *
     * @param missingInvocations
     *            the missing invocations
     * @param nonMatchingInvocations
     *            the non matching invocations
     *
     * @return the missing invocation
     */
    @NonNull
    public MissingInvocation errorForMissingInvocations(@NonNegative int missingInvocations,
            @NonNull List<ExpectedInvocation> nonMatchingInvocations) {
        StringBuilder errorMessage = new StringBuilder(200);
        errorMessage.append("Missing ").append(missingInvocations).append(invocationsTo(missingInvocations))
                .append(this);
        appendNonMatchingInvocations(errorMessage, nonMatchingInvocations);

        return newMissingInvocationWithCause("Missing invocations", errorMessage.toString());
    }

    /**
     * Append non matching invocations.
     *
     * @param errorMessage
     *            the error message
     * @param nonMatchingInvocations
     *            the non matching invocations
     */
    private void appendNonMatchingInvocations(@NonNull StringBuilder errorMessage,
            @NonNull List<ExpectedInvocation> nonMatchingInvocations) {
        if (!nonMatchingInvocations.isEmpty()) {
            errorMessage.append("\ninstead got:\n");
            String sep = "";

            for (ExpectedInvocation nonMatchingInvocation : nonMatchingInvocations) {
                String invocationDescription = nonMatchingInvocation.toString(instance);
                errorMessage.append(sep).append(invocationDescription);
                sep = "\n";
                nonMatchingInvocation.printCause(errorMessage);
            }
        }
    }

    /**
     * New missing invocation with cause.
     *
     * @param titleForCause
     *            the title for cause
     * @param initialMessage
     *            the initial message
     *
     * @return the missing invocation
     */
    @NonNull
    private MissingInvocation newMissingInvocationWithCause(@NonNull String titleForCause,
            @NonNull String initialMessage) {
        MissingInvocation error = new MissingInvocation(initialMessage);
        setErrorAsInvocationCause(titleForCause, error);
        return error;
    }

    /**
     * Invocations to.
     *
     * @param invocations
     *            the invocations
     *
     * @return the string
     */
    @NonNull
    private static String invocationsTo(@NonNegative int invocations) {
        return invocations == 1 ? " invocation to:\n" : " invocations to:\n";
    }

    /**
     * Error for unexpected invocation.
     *
     * @param replayArgs
     *            the replay args
     *
     * @return the unexpected invocation
     */
    @NonNull
    public UnexpectedInvocation errorForUnexpectedInvocation(@NonNull Object[] replayArgs) {
        String message = "Unexpected invocation to:\n" + toString(replayArgs);
        return newUnexpectedInvocationWithCause("Unexpected invocation", message);
    }

    /**
     * Error for unexpected invocations.
     *
     * @param replayArgs
     *            the replay args
     * @param numUnexpected
     *            the num unexpected
     *
     * @return the unexpected invocation
     */
    @NonNull
    public UnexpectedInvocation errorForUnexpectedInvocations(@NonNull Object[] replayArgs, int numUnexpected) {
        String message = numUnexpected + " unexpected" + invocationsTo(numUnexpected) + toString(replayArgs);
        String titleForCause = numUnexpected == 1 ? "Unexpected invocation" : "Unexpected invocations";
        return newUnexpectedInvocationWithCause(titleForCause, message);
    }

    @NonNull
    @Override
    public String toString() {
        return toString((Object) null);
    }

    /**
     * To string.
     *
     * @param otherInstance
     *            the other instance
     *
     * @return the string
     */
    @NonNull
    public String toString(@Nullable Object otherInstance) {
        StringBuilder desc = new StringBuilder().append(arguments.toString());

        if (!sameInstance(instance, otherInstance) && instance != null) {
            desc.append("\n   on mock instance: ").append(ObjectMethods.objectIdentity(instance));
        }

        return desc.toString();
    }

    /**
     * To string.
     *
     * @param actualInvocationArguments
     *            the actual invocation arguments
     *
     * @return the string
     */
    @NonNull
    String toString(@NonNull Object[] actualInvocationArguments) {
        Object[] invocationArgs = arguments.getValues();
        List<ArgumentMatcher<?>> matchers = arguments.getMatchers();
        arguments.setValues(actualInvocationArguments);
        arguments.setMatchers(null);
        String description = toString();
        arguments.setMatchers(matchers);
        arguments.setValues(invocationArgs);
        return description;
    }

    /**
     * Print cause.
     *
     * @param errorMessage
     *            the error message
     */
    private void printCause(@NonNull StringBuilder errorMessage) {
        if (invocationCause != null) {
            errorMessage.append('\n');

            StackTrace st = new StackTrace(invocationCause);
            st.filter();
            st.print(errorMessage);
        }
    }

    // Default result
    // //////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Gets the default value for return type.
     *
     * @return the default value for return type
     */
    @Nullable
    public Object getDefaultValueForReturnType() {
        if (sameInstance(defaultReturnValue, UNDEFINED_DEFAULT_RETURN)) {
            Class<?> resolvedReturnType = getReturnTypeAsResolvedFromClassArgument();

            if (resolvedReturnType != null) {
                defaultReturnValue = DefaultValues.computeForType(resolvedReturnType);

                if (defaultReturnValue == null) {
                    String returnTypeDesc = 'L' + resolvedReturnType.getName().replace('.', '/') + ';';
                    String mockedTypeDesc = getClassDesc();
                    defaultReturnValue = MockedTypeCascade.getMock(mockedTypeDesc, arguments.methodNameAndDesc,
                            instance, returnTypeDesc, resolvedReturnType);
                }

                return defaultReturnValue;
            }

            String returnTypeDesc = DefaultValues.getReturnTypeDesc(arguments.methodNameAndDesc);

            if ("V".equals(returnTypeDesc)) {
                return null;
            }

            defaultReturnValue = DefaultValues.computeForType(returnTypeDesc);

            if (defaultReturnValue == null) {
                String mockedTypeDesc = getClassDesc();
                defaultReturnValue = MockedTypeCascade.getMock(mockedTypeDesc, arguments.methodNameAndDesc, instance,
                        returnTypeDesc, arguments.genericSignature);
            }
        }

        return defaultReturnValue;
    }

    /**
     * Gets the return type as resolved from class argument.
     *
     * @return the return type as resolved from class argument
     */
    @Nullable
    private Class<?> getReturnTypeAsResolvedFromClassArgument() {
        String genericSignature = arguments.genericSignature;

        if (genericSignature != null) {
            int returnTypePos = genericSignature.lastIndexOf(')') + 1;
            char c = genericSignature.charAt(returnTypePos);

            if (c == 'T') {
                for (Object arg : arguments.getValues()) {
                    if (arg instanceof Class<?>) {
                        return (Class<?>) arg;
                    }
                }
            }
        }

        return null;
    }

    /**
     * Copy default return value.
     *
     * @param other
     *            the other
     */
    public void copyDefaultReturnValue(@NonNull ExpectedInvocation other) {
        defaultReturnValue = other.defaultReturnValue;
    }
}
