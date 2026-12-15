/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Member;
import java.lang.reflect.Method;

import mockit.internal.expectations.invocation.MissingInvocation;
import mockit.internal.expectations.invocation.UnexpectedInvocation;
import mockit.internal.faking.FakeMethods.FakeMethod;
import mockit.internal.reflection.MethodReflection;
import mockit.internal.reflection.RealMethodOrConstructor;
import mockit.internal.util.ClassLoad;

/**
 * The Class FakeState.
 */
final class FakeState {
    /** The this cl. */
    private static final ClassLoader THIS_CL = FakeState.class.getClassLoader();

    /** The fake method. */
    @NonNull
    final FakeMethod fakeMethod;
    /** The actual fake method. */
    @Nullable
    private Method actualFakeMethod;
    /** The real method or constructor. */
    @Nullable
    private Member realMethodOrConstructor;
    /** The real class. */
    @Nullable
    private Object realClass;

    // Constraints pulled from the @Mock annotation; negative values indicate "no constraint".
    /** The expected invocations. */
    private int expectedInvocations;
    /** The min expected invocations. */
    private int minExpectedInvocations;
    /** The max expected invocations. */
    private int maxExpectedInvocations;

    // Current fake invocation state:
    /** The invocation count. */
    private int invocationCount;
    /** The proceeding invocation. */
    @Nullable
    private ThreadLocal<FakeInvocation> proceedingInvocation;

    // Helper field just for synchronization:
    /** The invocation count lock. */
    @NonNull
    private final Object invocationCountLock;

    /**
     * Instantiates a new fake state.
     *
     * @param fakeMethod
     *            the fake method
     */
    FakeState(@NonNull FakeMethod fakeMethod) {
        this.fakeMethod = fakeMethod;
        invocationCountLock = new Object();
        expectedInvocations = -1;
        minExpectedInvocations = 0;
        maxExpectedInvocations = -1;

        if (fakeMethod.canBeReentered()) {
            makeReentrant();
        }
    }

    /**
     * Instantiates a new fake state.
     *
     * @param fakeState
     *            the fake state
     */
    FakeState(@NonNull FakeState fakeState) {
        fakeMethod = fakeState.fakeMethod;
        actualFakeMethod = fakeState.actualFakeMethod;
        realMethodOrConstructor = fakeState.realMethodOrConstructor;
        invocationCountLock = new Object();
        realClass = fakeState.realClass;
        invocationCount = fakeState.invocationCount;
        expectedInvocations = fakeState.expectedInvocations;
        minExpectedInvocations = fakeState.minExpectedInvocations;
        maxExpectedInvocations = fakeState.maxExpectedInvocations;

        if (fakeState.proceedingInvocation != null) {
            makeReentrant();
        }
    }

    /**
     * Gets the real class.
     *
     * @return the real class
     */
    @NonNull
    Class<?> getRealClass() {
        return fakeMethod.getRealClass();
    }

    /**
     * Make reentrant.
     */
    private void makeReentrant() {
        proceedingInvocation = new ThreadLocal<>();
    }

    /**
     * Checks if is with expectations.
     *
     * @return true, if successful
     */
    boolean isWithExpectations() {
        return expectedInvocations >= 0 || minExpectedInvocations > 0 || maxExpectedInvocations >= 0;
    }

    /**
     * Sets the expected invocations.
     *
     * @param expectedInvocations
     *            the expected invocations
     */
    void setExpectedInvocations(int expectedInvocations) {
        this.expectedInvocations = expectedInvocations;
    }

    /**
     * Sets the min expected invocations.
     *
     * @param minExpectedInvocations
     *            the min expected invocations
     */
    void setMinExpectedInvocations(int minExpectedInvocations) {
        this.minExpectedInvocations = minExpectedInvocations;
    }

    /**
     * Sets the max expected invocations.
     *
     * @param maxExpectedInvocations
     *            the max expected invocations
     */
    void setMaxExpectedInvocations(int maxExpectedInvocations) {
        this.maxExpectedInvocations = maxExpectedInvocations;
    }

    /**
     * Update.
     *
     * @return true, if successful
     */
    boolean update() {
        if (proceedingInvocation != null) {
            FakeInvocation invocation = proceedingInvocation.get();

            if (invocation != null && invocation.proceeding) {
                invocation.proceeding = false;
                return false;
            }
        }

        int timesInvoked;

        synchronized (invocationCountLock) {
            timesInvoked = ++invocationCount;
        }

        verifyUnexpectedInvocation(timesInvoked);

        return true;
    }

    /**
     * Verify unexpected invocation.
     *
     * @param timesInvoked
     *            the times invoked
     */
    private void verifyUnexpectedInvocation(int timesInvoked) {
        if (expectedInvocations >= 0 && timesInvoked > expectedInvocations) {
            throw new UnexpectedInvocation(fakeMethod.errorMessage("exactly", expectedInvocations, timesInvoked));
        }

        if (maxExpectedInvocations >= 0 && timesInvoked > maxExpectedInvocations) {
            throw new UnexpectedInvocation(fakeMethod.errorMessage("at most", maxExpectedInvocations, timesInvoked));
        }
    }

    /**
     * Verify missing invocations.
     */
    void verifyMissingInvocations() {
        int timesInvoked = getTimesInvoked();

        if (expectedInvocations >= 0 && timesInvoked < expectedInvocations) {
            throw new MissingInvocation(fakeMethod.errorMessage("exactly", expectedInvocations, timesInvoked));
        }

        if (minExpectedInvocations > 0 && timesInvoked < minExpectedInvocations) {
            throw new MissingInvocation(fakeMethod.errorMessage("at least", minExpectedInvocations, timesInvoked));
        }
    }

    /**
     * Gets the times invoked.
     *
     * @return the times invoked
     */
    int getTimesInvoked() {
        synchronized (invocationCountLock) {
            return invocationCount;
        }
    }

    /**
     * Reset.
     */
    void reset() {
        synchronized (invocationCountLock) {
            invocationCount = 0;
        }
    }

    /**
     * Get real method or constructor.
     *
     * @param fakedClassDesc
     *            the faked class desc
     * @param fakedMethodName
     *            the faked method name
     * @param fakedMethodDesc
     *            the faked method desc
     *
     * @return the member
     */
    @NonNull
    Member getRealMethodOrConstructor(@NonNull String fakedClassDesc, @NonNull String fakedMethodName,
            @NonNull String fakedMethodDesc) {
        Class<?> fakedClass = ClassLoad.loadFromLoader(THIS_CL, fakedClassDesc.replace('/', '.'));
        return getRealMethodOrConstructor(fakedClass, fakedMethodName, fakedMethodDesc);
    }

    /**
     * Get real method or constructor.
     *
     * @param fakedClass
     *            the faked class
     * @param fakedMethodName
     *            the faked method name
     * @param fakedMethodDesc
     *            the faked method desc
     *
     * @return the member
     */
    @NonNull
    Member getRealMethodOrConstructor(@NonNull Class<?> fakedClass, @NonNull String fakedMethodName,
            @NonNull String fakedMethodDesc) {
        Member member = realMethodOrConstructor;

        if (member == null || !fakedClass.equals(realClass)) {
            String memberName = "$init".equals(fakedMethodName) ? "<init>" : fakedMethodName;

            RealMethodOrConstructor realMember;
            try {
                realMember = new RealMethodOrConstructor(fakedClass, memberName, fakedMethodDesc);
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }

            member = realMember.getMember();

            if (!fakeMethod.isAdvice) {
                realMethodOrConstructor = member;
                realClass = fakedClass;
            }
        }

        return member;
    }

    /**
     * Should proceed into real implementation.
     *
     * @param fake
     *            the fake
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    boolean shouldProceedIntoRealImplementation(@Nullable Object fake, @NonNull String classDesc) {
        if (proceedingInvocation != null) {
            FakeInvocation pendingInvocation = proceedingInvocation.get();

            // noinspection RedundantIfStatement
            if (pendingInvocation != null && pendingInvocation.isMethodInSuperclass(fake, classDesc)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Prepare to proceed.
     *
     * @param invocation
     *            the invocation
     */
    void prepareToProceed(@NonNull FakeInvocation invocation) {
        if (proceedingInvocation == null) {
            throw new UnsupportedOperationException("Cannot proceed into abstract/interface method");
        }

        if (fakeMethod.isForNativeMethod()) {
            throw new UnsupportedOperationException("Cannot proceed into real implementation of native method");
        }

        FakeInvocation previousInvocation = proceedingInvocation.get();

        if (previousInvocation != null) {
            invocation.setPrevious(previousInvocation);
        }

        proceedingInvocation.set(invocation);
    }

    /**
     * Prepare to proceed from non recursive fake.
     *
     * @param invocation
     *            the invocation
     */
    void prepareToProceedFromNonRecursiveFake(@NonNull FakeInvocation invocation) {
        assert proceedingInvocation != null;
        proceedingInvocation.set(invocation);
    }

    /**
     * Clear proceed indicator.
     */
    void clearProceedIndicator() {
        assert proceedingInvocation != null;
        FakeInvocation currentInvocation = proceedingInvocation.get();
        FakeInvocation previousInvocation = (FakeInvocation) currentInvocation.getPrevious();
        proceedingInvocation.set(previousInvocation);
    }

    /**
     * Get fake method.
     *
     * @param fakeClass
     *            the fake class
     * @param parameterTypes
     *            the parameter types
     *
     * @return the method
     */
    @NonNull
    Method getFakeMethod(@NonNull Class<?> fakeClass, @NonNull Class<?>[] parameterTypes) {
        if (actualFakeMethod == null) {
            actualFakeMethod = MethodReflection.findCompatibleMethod(fakeClass, fakeMethod.name, parameterTypes);
        }

        return actualFakeMethod;
    }
}
