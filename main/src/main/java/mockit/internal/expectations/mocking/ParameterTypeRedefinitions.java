/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import mockit.internal.util.TestMethod;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ParameterTypeRedefinitions.
 */
public final class ParameterTypeRedefinitions extends TypeRedefinitions {
    /** The test method. */
    @NonNull
    private final TestMethod testMethod;
    /** The mock parameters. */
    @NonNull
    private final MockedType[] mockParameters;
    /** The injectable parameters. */
    @NonNull
    private final List<MockedType> injectableParameters;

    /**
     * Instantiates a new parameter type redefinitions.
     *
     * @param testMethod
     *            the test method
     * @param parameterValues
     *            the parameter values
     */
    public ParameterTypeRedefinitions(@NonNull TestMethod testMethod, @NonNull Object[] parameterValues) {
        this.testMethod = testMethod;
        int n = testMethod.getParameterCount();
        mockParameters = new MockedType[n];
        injectableParameters = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            Object mock = parameterValues[i];
            createMockedTypeFromMockParameterDeclaration(i, mock);
        }

        InstanceFactory[] instanceFactories = redefineMockedTypes();
        instantiateMockedTypes(instanceFactories);
    }

    /**
     * Create mocked type from mock parameter declaration.
     *
     * @param parameterIndex
     *            the parameter index
     * @param mock
     *            the mock
     */
    private void createMockedTypeFromMockParameterDeclaration(@NonNegative int parameterIndex, @Nullable Object mock) {
        Type parameterType = testMethod.getParameterType(parameterIndex);
        Annotation[] annotationsOnParameter = testMethod.getParameterAnnotations(parameterIndex);
        Class<?> parameterImplementationClass = mock == null ? null : mock.getClass();
        MockedType mockedType = new MockedType(testMethod, parameterIndex, parameterType, annotationsOnParameter,
                parameterImplementationClass);

        if (mockedType.isMockableType()) {
            mockParameters[parameterIndex] = mockedType;
        }

        if (mockedType.injectable) {
            injectableParameters.add(mockedType);
            testMethod.setParameterValue(parameterIndex, mockedType.providedValue);
        }
    }

    /**
     * Redefine mocked types.
     *
     * @return the instance factory[]
     */
    @NonNull
    private InstanceFactory[] redefineMockedTypes() {
        int n = mockParameters.length;
        InstanceFactory[] instanceFactories = new InstanceFactory[n];

        for (int i = 0; i < n; i++) {
            MockedType mockedType = mockParameters[i];

            if (mockedType != null) {
                instanceFactories[i] = redefineMockedType(mockedType);
            }
        }

        return instanceFactories;
    }

    /**
     * Redefine mocked type.
     *
     * @param mockedType
     *            the mocked type
     *
     * @return the instance factory
     */
    @Nullable
    private InstanceFactory redefineMockedType(@NonNull MockedType mockedType) {
        TypeRedefinition typeRedefinition = new TypeRedefinition(mockedType);
        InstanceFactory instanceFactory = typeRedefinition.redefineType();

        if (instanceFactory != null) {
            addTargetClass(mockedType);
        }

        return instanceFactory;
    }

    /**
     * Register capture of new instances.
     *
     * @param mockedType
     *            the mocked type
     * @param originalInstance
     *            the original instance
     */
    private void registerCaptureOfNewInstances(@NonNull MockedType mockedType, @NonNull Object originalInstance) {
        if (captureOfNewInstances == null) {
            captureOfNewInstances = new CaptureOfNewInstances();
        }

        captureOfNewInstances.registerCaptureOfNewInstances(mockedType, originalInstance);
        captureOfNewInstances.makeSureAllSubtypesAreModified(mockedType);
    }

    /**
     * Instantiate mocked types.
     *
     * @param instanceFactories
     *            the instance factories
     */
    private void instantiateMockedTypes(@NonNull InstanceFactory[] instanceFactories) {
        for (int paramIndex = 0; paramIndex < instanceFactories.length; paramIndex++) {
            InstanceFactory instanceFactory = instanceFactories[paramIndex];

            if (instanceFactory != null) {
                MockedType mockedType = mockParameters[paramIndex];
                @NonNull
                Object mockedInstance = instantiateMockedType(mockedType, instanceFactory, paramIndex);
                testMethod.setParameterValue(paramIndex, mockedInstance);
                mockedType.providedValue = mockedInstance;
            }
        }
    }

    /**
     * Instantiate mocked type.
     *
     * @param mockedType
     *            the mocked type
     * @param instanceFactory
     *            the instance factory
     * @param paramIndex
     *            the param index
     *
     * @return the object
     */
    @NonNull
    private Object instantiateMockedType(@NonNull MockedType mockedType, @NonNull InstanceFactory instanceFactory,
            @NonNegative int paramIndex) {
        Object mock = testMethod.getParameterValue(paramIndex);

        if (mock == null) {
            mock = instanceFactory.create();
        }

        registerMock(mockedType, mock);

        if (mockedType.withInstancesToCapture()) {
            registerCaptureOfNewInstances(mockedType, mock);
        }

        return mock;
    }

    /**
     * Gets the injectable parameters.
     *
     * @return the injectable parameters
     */
    @NonNull
    public List<MockedType> getInjectableParameters() {
        return injectableParameters;
    }
}
