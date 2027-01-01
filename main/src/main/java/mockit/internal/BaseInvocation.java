/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Constructor;
import java.lang.reflect.Member;
import java.lang.reflect.Method;

import mockit.Invocation;
import mockit.internal.reflection.MethodReflection;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Base class for encapsulating state and logic needed by both the Mocking and Faking APIs, but which should not go into
 * {@link Invocation} in order to keep the published API clean.
 */
public abstract class BaseInvocation extends Invocation {
    /** The real member. */
    @Nullable
    private Member realMember;
    /** The previous invocation. */
    @Nullable
    private BaseInvocation previousInvocation;

    /**
     * Instantiates a new base invocation.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param invokedArguments
     *            the invoked arguments
     * @param invocationCount
     *            the invocation count
     */
    protected BaseInvocation(@Nullable Object invokedInstance, Object @NonNull [] invokedArguments,
            @NonNegative int invocationCount) {
        super(invokedInstance, invokedArguments, invocationCount);
    }

    /**
     * Gets the real member.
     *
     * @return the real member
     */
    @NonNull
    public final Member getRealMember() {
        if (realMember == null) {
            realMember = findRealMember();
        }

        return realMember;
    }

    /**
     * Find real member.
     *
     * @return the member
     */
    @NonNull
    protected abstract Member findRealMember();

    /**
     * Do proceed.
     *
     * @param <T>
     *            the t
     * @param replacementArguments
     *            the replacement arguments
     *
     * @return the t
     */
    @SuppressWarnings("TypeParameterUnusedInFormals")
    @Nullable
    public final <T> T doProceed(Object @Nullable [] replacementArguments) {
        Member memberToInvoke = getRealMember();

        if (memberToInvoke instanceof Constructor) {
            prepareToProceed();
            return null;
        }

        prepareToProceed();

        Method realMethod = (Method) memberToInvoke;
        Object[] actualArgs = getInvokedArguments();

        if (replacementArguments != null && replacementArguments.length > 0) {
            actualArgs = replacementArguments;
        }

        try {
            return MethodReflection.invoke(getInvokedInstance(), realMethod, actualArgs);
        } finally {
            cleanUpAfterProceed();
        }
    }

    /**
     * Prepare to proceed.
     */
    public abstract void prepareToProceed();

    /**
     * Clean up after proceed.
     */
    protected abstract void cleanUpAfterProceed();

    /**
     * Gets the previous.
     *
     * @return the previous
     */
    @Nullable
    public final BaseInvocation getPrevious() {
        return previousInvocation;
    }

    /**
     * Sets the previous.
     *
     * @param previous
     *            the previous
     */
    public final void setPrevious(@NonNull BaseInvocation previous) {
        previousInvocation = previous;
    }

    /**
     * Is method in superclass.
     *
     * @param mock
     *            the mock
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    public final boolean isMethodInSuperclass(@Nullable Object mock, @NonNull String classDesc) {
        if (mock != null && sameInstance(mock, getInvokedInstance()) && getInvokedMember() instanceof Method) {
            Method methodToInvoke = getInvokedMember();
            String invokedClassDesc = methodToInvoke.getDeclaringClass().getName().replace('.', '/');
            return !invokedClassDesc.equals(classDesc);
        }

        return previousInvocation != null && previousInvocation.isMethodInSuperclass(mock, classDesc);
    }
}
