/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.injection.TestedObject.getTestedAnnotationIfPresent;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import mockit.Injectable;
import mockit.Tested;
import mockit.asm.jvmConstants.Access;
import mockit.internal.expectations.mocking.MockedType;

/**
 * The Class TestedClassInstantiations.
 */
public final class TestedClassInstantiations {
    /** The field access mask. */
    private static final int FIELD_ACCESS_MASK = Access.SYNTHETIC + Access.STATIC;
    /** The method access mask. */
    private static final int METHOD_ACCESS_MASK = Access.BRIDGE + Access.VARARGS + Access.NATIVE + Access.ABSTRACT
            + Access.SYNTHETIC;

    /** The tested fields. */
    @NonNull
    private final List<TestedField> testedFields;
    /** The injectable fields. */
    @NonNull
    private final List<InjectionProvider> injectableFields;
    /** The injection state. */
    @NonNull
    final InjectionState injectionState;

    /**
     * Instantiates a new tested class instantiations.
     */
    public TestedClassInstantiations() {
        testedFields = new LinkedList<>();
        injectableFields = new ArrayList<>();
        injectionState = new InjectionState();
    }

    /**
     * Finish persistence scope.
     */
    public void finishPersistenceScope() {
        injectionState.finishPersistenceScope();
    }

    /**
     * Find tested and injectable members.
     *
     * @param testClass
     *            the test class
     *
     * @return true, if successful
     */
    public boolean findTestedAndInjectableMembers(@NonNull Class<?> testClass) {
        findAllTestedAndInjectableMembersInTestClassHierarchy(testClass);

        return injectionState.injectionProviders.setInjectables(injectableFields) || !testedFields.isEmpty()
                || injectionState.interfaceResolution.canResolveInterfaces();
    }

    /**
     * Find all tested and injectable members in test class hierarchy.
     *
     * @param testClass
     *            the test class
     */
    private void findAllTestedAndInjectableMembersInTestClassHierarchy(@NonNull Class<?> testClass) {
        Class<?> superclass = testClass.getSuperclass();

        if (superclass.getClassLoader() != null) {
            findAllTestedAndInjectableMembersInTestClassHierarchy(superclass);
        }

        examineInstanceFields(testClass);
        examineMethods(testClass);
    }

    /**
     * Examine instance fields.
     *
     * @param testClass
     *            the test class
     */
    private void examineInstanceFields(@NonNull Class<?> testClass) {
        for (Field candidateField : testClass.getDeclaredFields()) {
            if ((candidateField.getModifiers() & FIELD_ACCESS_MASK) == 0) {
                addAsTestedOrInjectableFieldIfApplicable(candidateField);
            }
        }
    }

    /**
     * Examine methods.
     *
     * @param testClass
     *            the test class
     */
    private void examineMethods(@NonNull Class<?> testClass) {
        for (Method candidateMethod : testClass.getDeclaredMethods()) {
            if ((candidateMethod.getModifiers() & METHOD_ACCESS_MASK) == 0) {
                addAsTestedMethodIfApplicable(candidateMethod);
            }
        }
    }

    /**
     * Add as tested or injectable field if applicable.
     *
     * @param fieldFromTestClass
     *            the field from test class
     */
    private void addAsTestedOrInjectableFieldIfApplicable(@NonNull Field fieldFromTestClass) {
        for (Annotation fieldAnnotation : fieldFromTestClass.getDeclaredAnnotations()) {
            if (fieldAnnotation instanceof Injectable) {
                InjectionProvider mockedType = new MockedType(fieldFromTestClass);
                injectableFields.add(mockedType);
                break;
            }

            Tested testedMetadata = getTestedAnnotationIfPresent(fieldAnnotation);

            if (testedMetadata != null) {
                TestedField testedField = new TestedField(injectionState, fieldFromTestClass, testedMetadata);
                testedFields.add(testedField);
                break;
            }
        }
    }

    /**
     * Add as tested method if applicable.
     *
     * @param methodFromTestClass
     *            the method from test class
     */
    private void addAsTestedMethodIfApplicable(@NonNull Method methodFromTestClass) {
        for (Annotation methodAnnotation : methodFromTestClass.getDeclaredAnnotations()) {
            Tested testedMetadata = getTestedAnnotationIfPresent(methodAnnotation);

            if (testedMetadata != null) {
                addTestedMethodIfApplicable(methodFromTestClass);
                break;
            }
        }
    }

    /**
     * Add tested method if applicable.
     *
     * @param methodFromTestClass
     *            the method from test class
     */
    private void addTestedMethodIfApplicable(@NonNull Method methodFromTestClass) {
        Class<?> returnType = methodFromTestClass.getReturnType();

        if (returnType == Class.class) {
            Type[] parameterTypes = methodFromTestClass.getGenericParameterTypes();

            if (parameterTypes.length == 1) {
                Type parameterType = parameterTypes[0];

                if (parameterType instanceof ParameterizedType) {
                    ParameterizedType interfaceType = (ParameterizedType) parameterType;

                    if (interfaceType.getRawType() == Class.class) {
                        injectionState.interfaceResolution.addInterfaceResolutionMethod(interfaceType,
                                methodFromTestClass);
                    }
                }
            }
        }
    }

    /**
     * Assign new instances to tested fields from base classes.
     *
     * @param testClassInstance
     *            the test class instance
     */
    public void assignNewInstancesToTestedFieldsFromBaseClasses(@NonNull Object testClassInstance) {
        injectionState.setInjectables(testClassInstance, injectableFields);

        Class<?> testClass = testClassInstance.getClass();

        for (TestedField testedField : testedFields) {
            if (testedField.isFromBaseClass(testClass)) {
                instantiateTestedObject(testClassInstance, testedField);
            }
        }
    }

    /**
     * Assign new instances to tested fields.
     *
     * @param testClassInstance
     *            the test class instance
     * @param beforeSetup
     *            the before setup
     * @param injectableParameters
     *            the injectable parameters
     */
    public void assignNewInstancesToTestedFields(@NonNull Object testClassInstance, boolean beforeSetup,
            @NonNull List<? extends InjectionProvider> injectableParameters) {
        List<InjectionProvider> injectables = injectableFields;

        if (!injectableParameters.isEmpty()) {
            injectables = new ArrayList<>(injectables);
            injectables.addAll(injectableParameters);
        }

        injectionState.setInjectables(testClassInstance, injectables);

        for (TestedField testedField : testedFields) {
            if (!beforeSetup || testedField.isAvailableDuringSetup()) {
                instantiateTestedObject(testClassInstance, testedField);
            }
        }
    }

    /**
     * Instantiate tested object.
     *
     * @param testClassInstance
     *            the test class instance
     * @param testedObject
     *            the tested object
     */
    private void instantiateTestedObject(@NonNull Object testClassInstance, @NonNull TestedObject testedObject) {
        try {
            testedObject.instantiateWithInjectableValues(testClassInstance);
        } finally {
            injectionState.injectionProviders.resetConsumedInjectionProviders();
        }
    }

    /**
     * Clear tested objects.
     */
    public void clearTestedObjects() {
        try {
            injectionState.lifecycleMethods.executeTerminationMethodsIfAny();
        } finally {
            try {
                injectionState.clearTestedObjectsAndInstantiatedDependencies();
            } finally {
                resetTestedFields(false);
            }
        }
    }

    /**
     * Reset tested fields.
     *
     * @param duringTearDown
     *            the during tear down
     */
    private void resetTestedFields(boolean duringTearDown) {
        Object testClassInstance = injectionState.getCurrentTestClassInstance();

        if (testClassInstance != null) {
            for (TestedObject testedField : testedFields) {
                testedField.clearIfAutomaticCreation(testClassInstance, duringTearDown);
            }
        }
    }

    /**
     * Clear tested objects created during setup.
     */
    public void clearTestedObjectsCreatedDuringSetup() {
        resetTestedFields(true);
    }

    /**
     * Gets the bean exporter.
     *
     * @return the bean exporter
     */
    @NonNull
    public BeanExporter getBeanExporter() {
        return injectionState.getBeanExporter();
    }
}
