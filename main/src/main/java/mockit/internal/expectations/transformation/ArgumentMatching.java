/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.transformation;

import static mockit.asm.jvmConstants.Opcodes.GETFIELD;
import static mockit.asm.jvmConstants.Opcodes.SIPUSH;

import mockit.asm.methods.MethodWriter;
import mockit.asm.types.ArrayType;
import mockit.asm.types.JavaType;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;

/**
 * The Class ArgumentMatching.
 */
final class ArgumentMatching {
    /** The no parameters. */
    private static final JavaType[] NO_PARAMETERS = {};
    /** The any fields. */
    private static final String ANY_FIELDS = "any anyString anyInt anyBoolean anyLong anyDouble anyFloat anyChar anyShort anyByte";
    /** The with methods. */
    private static final String WITH_METHODS = "with(Lmockit/Delegate;)Ljava/lang/Object; "
            + "withAny(Ljava/lang/Object;)Ljava/lang/Object; "
            + "withArgThat(Lorg/hamcrest/Matcher;)Ljava/lang/Object; "
            + "withPredicate(Ljava/util/function/Predicate;)Ljava/lang/Object; "
            + "withCondition(Lorg/assertj/core/api/Condition;)Ljava/lang/Object; "
            + "withCapture()Ljava/lang/Object; withCapture(Ljava/util/List;)Ljava/lang/Object; "
            + "withCapture(Ljava/lang/Object;)Ljava/util/List; "
            + "withEqual(Ljava/lang/Object;)Ljava/lang/Object; withEqual(DD)D withEqual(FD)F "
            + "withInstanceLike(Ljava/lang/Object;)Ljava/lang/Object; "
            + "withInstanceOf(Ljava/lang/Class;)Ljava/lang/Object; "
            + "withNotEqual(Ljava/lang/Object;)Ljava/lang/Object; "
            + "withNull()Ljava/lang/Object; withNotNull()Ljava/lang/Object; "
            + "withSameInstance(Ljava/lang/Object;)Ljava/lang/Object; "
            + "withSubstring(Ljava/lang/CharSequence;)Ljava/lang/CharSequence; "
            + "withPrefix(Ljava/lang/CharSequence;)Ljava/lang/CharSequence; "
            + "withSuffix(Ljava/lang/CharSequence;)Ljava/lang/CharSequence; "
            + "withMatch(Ljava/lang/CharSequence;)Ljava/lang/CharSequence;";

    /** The modifier. */
    @NonNull
    private final InvocationBlockModifier modifier;

    // Helper fields that allow argument matchers to be moved to the correct positions of their corresponding
    // parameters:
    /** The matcher stacks. */
    private final int @NonNull [] matcherStacks;
    /** The matcher count. */
    @NonNegative
    private int matcherCount;
    /** The parameter types. */
    private JavaType @NonNull [] parameterTypes;

    /**
     * Is any field.
     *
     * @param name
     *            the name
     *
     * @return true, if successful
     */
    static boolean isAnyField(@NonNull String name) {
        return name.startsWith("any") && ANY_FIELDS.contains(name);
    }

    /**
     * Is call to argument matcher.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    static boolean isCallToArgumentMatcher(@NonNull String name, @NonNull String desc) {
        return name.startsWith("with") && WITH_METHODS.contains(name + desc);
    }

    /**
     * Instantiates a new argument matching.
     *
     * @param modifier
     *            the modifier
     */
    ArgumentMatching(@NonNull InvocationBlockModifier modifier) {
        this.modifier = modifier;
        matcherStacks = new int[40];
        parameterTypes = NO_PARAMETERS;
    }

    /**
     * Add matcher.
     *
     * @param stackSize
     *            the stack size
     */
    void addMatcher(@NonNegative int stackSize) {
        matcherStacks[matcherCount++] = stackSize;
    }

    /**
     * Gets the matcher count.
     *
     * @return the matcher count
     */
    @NonNegative
    int getMatcherCount() {
        return matcherCount;
    }

    /**
     * Get parameter type.
     *
     * @param parameterIndex
     *            the parameter index
     *
     * @return the java type
     */
    @NonNull
    JavaType getParameterType(@NonNegative int parameterIndex) {
        return parameterTypes[parameterIndex];
    }

    /**
     * Generate code to add argument matcher for any field.
     *
     * @param fieldOwner
     *            the field owner
     * @param name
     *            the name
     * @param desc
     *            the desc
     */
    void generateCodeToAddArgumentMatcherForAnyField(@NonNull String fieldOwner, @NonNull String name,
            @NonNull String desc) {
        MethodWriter mw = modifier.getMethodWriter();
        mw.visitFieldInsn(GETFIELD, fieldOwner, name, desc);
        modifier.generateCallToActiveInvocationsMethod(name);
    }

    /**
     * Handle invocation parameters.
     *
     * @param stackSize
     *            the stack size
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    boolean handleInvocationParameters(@NonNegative int stackSize, @NonNull String desc) {
        parameterTypes = JavaType.getArgumentTypes(desc);
        int stackAfter = stackSize - getSumOfParameterSizes();
        boolean mockedInvocationUsingTheMatchers = stackAfter < matcherStacks[0];

        if (mockedInvocationUsingTheMatchers) {
            generateCallsToMoveArgMatchers(stackAfter);
            modifier.argumentCapturing.generateCallsToSetArgumentTypesToCaptureIfAny();
            matcherCount = 0;
        }

        return mockedInvocationUsingTheMatchers;
    }

    /**
     * Gets the sum of parameter sizes.
     *
     * @return the sum of parameter sizes
     */
    @NonNegative
    private int getSumOfParameterSizes() {
        @NonNegative
        int sum = 0;

        for (JavaType argType : parameterTypes) {
            sum += argType.getSize();
        }

        return sum;
    }

    /**
     * Generate calls to move arg matchers.
     *
     * @param initialStack
     *            the initial stack
     */
    private void generateCallsToMoveArgMatchers(@NonNegative int initialStack) {
        @NonNegative
        int stack = initialStack;
        @NonNegative
        int nextMatcher = 0;
        @NonNegative
        int matcherStack = matcherStacks[0];

        for (int i = 0; i < parameterTypes.length && nextMatcher < matcherCount; i++) {
            stack += parameterTypes[i].getSize();

            // javac keeps the array on the stack while pushing its duplicate, index and element for the store.
            boolean firstVararg = i == parameterTypes.length - 1 && parameterTypes[i] instanceof ArrayType
                    && matcherStack == stack + 3;
            if (stack == matcherStack || stack == matcherStack + 1 || firstVararg) {
                if (nextMatcher < i) {
                    generateCallToMoveArgMatcher(nextMatcher, i);
                    modifier.argumentCapturing.updateCaptureIfAny(nextMatcher, i);
                }

                nextMatcher++;
                matcherStack = matcherStacks[nextMatcher];
            }
        }
    }

    /**
     * Generate call to move arg matcher.
     *
     * @param originalMatcherIndex
     *            the original matcher index
     * @param toIndex
     *            the to index
     */
    private void generateCallToMoveArgMatcher(@NonNegative int originalMatcherIndex, @NonNegative int toIndex) {
        MethodWriter mw = modifier.getMethodWriter();
        mw.visitIntInsn(SIPUSH, originalMatcherIndex);
        mw.visitIntInsn(SIPUSH, toIndex);
        modifier.generateCallToActiveInvocationsMethod("moveArgMatcher", "(II)V");
    }
}
