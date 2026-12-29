/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.util.List;

import mockit.Tested;
import mockit.internal.state.TestRun;
import mockit.internal.util.TestMethod;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TestedParameters.
 */
public final class TestedParameters {
    /** The test method. */
    @NonNull
    private final TestMethod testMethod;
    /** The injection state. */
    @NonNull
    private final InjectionState injectionState;
    /** The tested classes. */
    private final TestedClassInstantiations testedClasses;
    /** The register for test. */
    private final boolean registerForTest;

    /**
     * Instantiates a new tested parameters.
     *
     * @param testMethod
     *            the test method
     */
    public TestedParameters(@NonNull TestMethod testMethod) {
        this(testMethod, TestRun.getTestedClassInstantiations());
    }

    /**
     * Instantiates a new tested parameters.
     *
     * @param testMethod
     *            the test method
     * @param existing
     *            the existing
     */
    public TestedParameters(@NonNull TestMethod testMethod, @Nullable TestedClassInstantiations existing) {
        this.testMethod = testMethod;
        registerForTest = existing == null;
        testedClasses = existing == null ? new TestedClassInstantiations() : existing;
        injectionState = testedClasses.injectionState;
    }

    /**
     * Create tested parameters.
     *
     * @param testClassInstance
     *            the test class instance
     * @param injectables
     *            the injectables
     */
    public void createTestedParameters(@NonNull Object testClassInstance,
            @NonNull List<? extends InjectionProvider> injectables) {
        injectionState.addInjectables(testClassInstance, injectables);

        for (int n = testMethod.getParameterCount(), i = 0; i < n; i++) {
            TestedParameter testedParameter = createTestedParameterIfApplicable(i);

            if (testedParameter != null) {
                // Parameter-only tests also need an owner for termination and resource cleanup.
                if (registerForTest) {
                    TestRun.setTestedClassInstantiations(testedClasses);
                }
                instantiateTestedObject(testClassInstance, testedParameter);
            }
        }
    }

    /**
     * Create tested parameter if applicable.
     *
     * @param parameterIndex
     *            the parameter index
     *
     * @return the tested parameter
     */
    @Nullable
    private TestedParameter createTestedParameterIfApplicable(@NonNegative int parameterIndex) {
        Annotation[] parameterAnnotations = testMethod.getParameterAnnotations(parameterIndex);

        for (Annotation parameterAnnotation : parameterAnnotations) {
            Tested testedMetadata = TestedObject.getTestedAnnotationIfPresent(parameterAnnotation);

            if (testedMetadata != null) {
                return new TestedParameter(injectionState, testMethod, parameterIndex, testedMetadata);
            }
        }

        return null;
    }

    /**
     * Instantiate tested object.
     *
     * @param testClassInstance
     *            the test class instance
     * @param testedObject
     *            the tested object
     */
    private void instantiateTestedObject(@NonNull Object testClassInstance, @NonNull TestedParameter testedObject) {
        try {
            testedObject.instantiateWithInjectableValues(testClassInstance);
        } finally {
            injectionState.injectionProviders.resetConsumedInjectionProviders();
        }
    }
}
