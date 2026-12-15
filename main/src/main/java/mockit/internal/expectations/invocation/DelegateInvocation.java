/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Member;

import mockit.internal.BaseInvocation;
import mockit.internal.expectations.state.ExecutingTest;
import mockit.internal.state.TestRun;

/**
 * The Class DelegateInvocation.
 */
final class DelegateInvocation extends BaseInvocation {
    /** The invocation arguments. */
    @NonNull
    private final InvocationArguments invocationArguments;

    /**
     * Instantiates a new delegate invocation.
     *
     * @param invokedInstance
     *            the invoked instance
     * @param invokedArguments
     *            the invoked arguments
     * @param expectedInvocation
     *            the expected invocation
     * @param constraints
     *            the constraints
     */
    DelegateInvocation(@Nullable Object invokedInstance, @NonNull Object[] invokedArguments,
            @NonNull ExpectedInvocation expectedInvocation, @NonNull InvocationConstraints constraints) {
        super(invokedInstance, invokedArguments, constraints.invocationCount);
        invocationArguments = expectedInvocation.arguments;
    }

    @NonNull
    @Override
    protected Member findRealMember() {
        return invocationArguments.getRealMethodOrConstructor();
    }

    @Override
    public void prepareToProceed() {
        ExecutingTest executingTest = TestRun.getExecutingTest();

        if (getInvokedMember() instanceof Constructor) {
            executingTest.markAsProceedingIntoRealImplementation();
        } else {
            executingTest.markAsProceedingIntoRealImplementation(this);
        }
    }

    @Override
    public void cleanUpAfterProceed() {
        TestRun.getExecutingTest().clearProceedingState();
    }
}
