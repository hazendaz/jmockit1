/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.invocation;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Member;
import java.util.List;
import java.util.Map;

import mockit.asm.jvmConstants.Access;
import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.state.ExecutingTest;
import mockit.internal.reflection.RealMethodOrConstructor;
import mockit.internal.state.TestRun;
import mockit.internal.util.MethodFormatter;

/**
 * The Class InvocationArguments.
 */
public final class InvocationArguments {
    /** The class desc. */
    @NonNull
    final String classDesc;
    /** The method name and desc. */
    @NonNull
    final String methodNameAndDesc;
    /** The generic signature. */
    @Nullable
    final String genericSignature;
    /** The values and matchers. */
    @NonNull
    private final ArgumentValuesAndMatchers valuesAndMatchers;
    /** The real method or constructor. */
    @Nullable
    private Member realMethodOrConstructor;

    /**
     * Instantiates a new invocation arguments.
     *
     * @param access
     *            the access
     * @param classDesc
     *            the class desc
     * @param methodNameAndDesc
     *            the method name and desc
     * @param genericSignature
     *            the generic signature
     * @param args
     *            the args
     */
    InvocationArguments(int access, @NonNull String classDesc, @NonNull String methodNameAndDesc,
            @Nullable String genericSignature, @NonNull Object[] args) {
        this.classDesc = classDesc;
        this.methodNameAndDesc = methodNameAndDesc;
        this.genericSignature = genericSignature;
        valuesAndMatchers = (access & Access.VARARGS) == 0 ? new ArgumentValuesAndMatchersWithoutVarargs(this, args)
                : new ArgumentValuesAndMatchersWithVarargs(this, args);
    }

    /**
     * Gets the class name.
     *
     * @return the class name
     */
    @NonNull
    String getClassName() {
        return classDesc.replace('/', '.');
    }

    /**
     * Checks if is for constructor.
     *
     * @return true, if successful
     */
    boolean isForConstructor() {
        return methodNameAndDesc.charAt(0) == '<';
    }

    /**
     * Gets the values.
     *
     * @return the values
     */
    @NonNull
    public Object[] getValues() {
        return valuesAndMatchers.values;
    }

    /**
     * Sets the values.
     *
     * @param values
     *            the values
     */
    void setValues(@NonNull Object[] values) {
        valuesAndMatchers.values = values;
    }

    /**
     * Sets the values with no matchers.
     *
     * @param argsToVerify
     *            the args to verify
     */
    public void setValuesWithNoMatchers(@NonNull Object[] argsToVerify) {
        valuesAndMatchers.setValuesWithNoMatchers(argsToVerify);
    }

    /**
     * Set values and matchers.
     *
     * @param argsToVerify
     *            the args to verify
     * @param matchers
     *            the matchers
     */
    public void setValuesAndMatchers(@NonNull Object[] argsToVerify, @Nullable List<ArgumentMatcher<?>> matchers) {
        valuesAndMatchers.setValuesAndMatchers(argsToVerify, matchers);
    }

    /**
     * Gets the matchers.
     *
     * @return the matchers
     */
    @Nullable
    public List<ArgumentMatcher<?>> getMatchers() {
        return valuesAndMatchers.matchers;
    }

    /**
     * Sets the matchers.
     *
     * @param matchers
     *            the matchers
     */
    public void setMatchers(@Nullable List<ArgumentMatcher<?>> matchers) {
        valuesAndMatchers.matchers = matchers;
    }

    /**
     * Prepare for verification.
     *
     * @param argsToVerify
     *            the args to verify
     * @param matchers
     *            the matchers
     *
     * @return the object[]
     */
    @NonNull
    public Object[] prepareForVerification(@NonNull Object[] argsToVerify,
            @Nullable List<ArgumentMatcher<?>> matchers) {
        return valuesAndMatchers.prepareForVerification(argsToVerify, matchers);
    }

    /**
     * Is match.
     *
     * @param replayArgs
     *            the replay args
     * @param instanceMap
     *            the instance map
     *
     * @return true, if successful
     */
    public boolean isMatch(@NonNull Object[] replayArgs, @NonNull Map<Object, Object> instanceMap) {
        TestRun.enterNoMockingZone();
        ExecutingTest executingTest = TestRun.getExecutingTest();
        boolean previousFlag = executingTest.setShouldIgnoreMockingCallbacks(true);

        try {
            return valuesAndMatchers.isMatch(replayArgs, instanceMap);
        } finally {
            executingTest.setShouldIgnoreMockingCallbacks(previousFlag);
            TestRun.exitNoMockingZone();
        }
    }

    @Override
    public String toString() {
        MethodFormatter methodFormatter = new MethodFormatter(classDesc, methodNameAndDesc, false);
        List<String> parameterTypes = methodFormatter.getParameterTypes();
        String arguments = valuesAndMatchers.toString(parameterTypes);
        methodFormatter.append(arguments);
        return methodFormatter.toString();
    }

    /**
     * Has equivalent matchers.
     *
     * @param other
     *            the other
     *
     * @return true, if successful
     */
    public boolean hasEquivalentMatchers(@NonNull InvocationArguments other) {
        return valuesAndMatchers.hasEquivalentMatchers(other.valuesAndMatchers);
    }

    /**
     * Gets the real method or constructor.
     *
     * @return the real method or constructor
     */
    @NonNull
    Member getRealMethodOrConstructor() {
        if (realMethodOrConstructor == null) {
            try {
                realMethodOrConstructor = new RealMethodOrConstructor(getClassName(), methodNameAndDesc).getMember();
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }
        }

        return realMethodOrConstructor;
    }
}
