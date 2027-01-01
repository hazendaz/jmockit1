/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.util.AutoBoxing.isWrapperOfPrimitiveType;
import static mockit.internal.util.DefaultValues.defaultValueForPrimitiveType;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.List;

import mockit.Tested;
import mockit.internal.injection.field.FieldInjection;
import mockit.internal.injection.full.FullInjection;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class TestedObject.
 */
abstract class TestedObject {
    /** The injection state. */
    @NonNull
    private final InjectionState injectionState;
    /** The metadata. */
    @NonNull
    final Tested metadata;
    /** The tested name. */
    @NonNull
    private final String testedName;
    /** The full injection. */
    @Nullable
    private final FullInjection fullInjection;
    /** The tested class. */
    @NonNull
    private final TestedClass testedClass;
    /** The tested object creation. */
    @Nullable
    private final TestedObjectCreation testedObjectCreation;
    /** The target fields. */
    @Nullable
    private List<Field> targetFields;
    /** The create automatically. */
    boolean createAutomatically;

    /**
     * Get tested annotation if present.
     *
     * @param annotation
     *            the annotation
     *
     * @return the tested
     */
    @Nullable
    static Tested getTestedAnnotationIfPresent(@NonNull Annotation annotation) {
        if (annotation instanceof Tested) {
            return (Tested) annotation;
        }

        return annotation.annotationType().getAnnotation(Tested.class);
    }

    /**
     * Instantiates a new tested object.
     *
     * @param injectionState
     *            the injection state
     * @param metadata
     *            the metadata
     * @param testClass
     *            the test class
     * @param testedName
     *            the tested name
     * @param testedType
     *            the tested type
     * @param testedClass
     *            the tested class
     */
    TestedObject(@NonNull InjectionState injectionState, @NonNull Tested metadata, @NonNull Class<?> testClass,
            @NonNull String testedName, @NonNull Type testedType, @NonNull Class<?> testedClass) {
        this.injectionState = injectionState;
        this.metadata = metadata;
        this.testedName = testedName;
        fullInjection = metadata.fullyInitialized() ? new FullInjection(injectionState, testedClass, testedName) : null;

        if (testedClass.isInterface() || testedClass.isEnum() || testedClass.isPrimitive() || testedClass.isArray()) {
            testedObjectCreation = null;
            this.testedClass = new TestedClass(testedType, testedClass);
        } else {
            testedObjectCreation = new TestedObjectCreation(injectionState, fullInjection, testedType, testedClass);
            this.testedClass = testedObjectCreation.testedClass;
            injectionState.lifecycleMethods.findLifecycleMethods(testedClass);
        }

        this.testedClass.testClass = testClass;
    }

    /**
     * Checks if is available during setup.
     *
     * @return true, if successful
     */
    boolean isAvailableDuringSetup() {
        return metadata.availableDuringSetup();
    }

    /**
     * Instantiate with injectable values.
     *
     * @param testClassInstance
     *            the test class instance
     */
    void instantiateWithInjectableValues(@NonNull Object testClassInstance) {
        InjectionPoint previous = injectionState.globalTarget;
        if (metadata.availableDuringSetup()) {
            injectionState.deferPersistenceCleanup = true;
        }
        if (metadata.global()) {
            injectionState.globalTarget = new InjectionPoint(testedClass.declaredType, testedName);
        }
        try {
            instantiate(testClassInstance);
        } catch (RuntimeException | Error failure) {
            try {
                injectionState.finishPersistenceScope();
            } catch (RuntimeException | Error cleanup) {
                if (!sameInstance(cleanup, failure)) {
                    failure.addSuppressed(cleanup);
                }
            }
            throw failure;
        } finally {
            injectionState.globalTarget = previous;
        }
    }

    /**
     * Instantiate.
     *
     * @param testClassInstance
     *            the test class instance
     */
    private void instantiate(Object testClassInstance) {
        if (alreadyInstantiated(testClassInstance)) {
            return;
        }

        Object testedObject = getExistingTestedInstanceIfApplicable(testClassInstance);
        Class<?> testedObjectClass = testedClass.targetClass;
        InjectionPoint injectionPoint = new InjectionPoint(testedClass.declaredType, testedName);

        if (isNonInstantiableType(testedObjectClass, testedObject)) {
            reusePreviouslyCreatedInstance(testClassInstance, injectionPoint);
            return;
        }

        if (testedObject == null && createAutomatically) {
            if (reusePreviouslyCreatedInstance(testClassInstance, injectionPoint)) {
                return;
            }

            testedObject = createAndRegisterNewObject(testClassInstance, injectionPoint);
        } else if (testedObject != null) {
            registerTestedObject(injectionPoint, testedObject);
            testedObjectClass = testedObject.getClass();
        }

        if (testedObject != null && testedObjectClass.getClassLoader() != null) {
            performFieldInjection(testedObjectClass, testedObject);

            if (createAutomatically) {
                injectionState.lifecycleMethods.executeInitializationMethodsIfAny(testedObjectClass, testedObject);
            }
        }
    }

    /**
     * Already instantiated.
     *
     * @param testClassInstance
     *            the test class instance
     *
     * @return true, if successful
     */
    boolean alreadyInstantiated(@NonNull Object testClassInstance) {
        return false;
    }

    /**
     * Get existing tested instance if applicable.
     *
     * @param testClassInstance
     *            the test class instance
     *
     * @return the object
     */
    @Nullable
    abstract Object getExistingTestedInstanceIfApplicable(@NonNull Object testClassInstance);

    /**
     * Is non instantiable type.
     *
     * @param targetClass
     *            the target class
     * @param currentValue
     *            the current value
     *
     * @return true, if successful
     */
    static boolean isNonInstantiableType(@NonNull Class<?> targetClass, @Nullable Object currentValue) {
        return (targetClass.isPrimitive() && defaultValueForPrimitiveType(targetClass).equals(currentValue))
                || (currentValue == null && (targetClass.isArray() || targetClass.isEnum() || targetClass.isAnnotation()
                        || isWrapperOfPrimitiveType(targetClass)));
    }

    /**
     * Reuse previously created instance.
     *
     * @param testClassInstance
     *            the test class instance
     * @param injectionPoint
     *            the injection point
     *
     * @return true, if successful
     */
    private boolean reusePreviouslyCreatedInstance(@NonNull Object testClassInstance,
            @NonNull InjectionPoint injectionPoint) {
        Object previousInstance = injectionState.getTestedInstance(injectionPoint, metadata.global());

        if (previousInstance != null) {
            setInstance(testClassInstance, previousInstance);
            return true;
        }

        return false;
    }

    /**
     * Set instance.
     *
     * @param testClassInstance
     *            the test class instance
     * @param testedInstance
     *            the tested instance
     */
    abstract void setInstance(@NonNull Object testClassInstance, @Nullable Object testedInstance);

    /**
     * Create and register new object.
     *
     * @param testClassInstance
     *            the test class instance
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    private Object createAndRegisterNewObject(@NonNull Object testClassInstance,
            @NonNull InjectionPoint injectionPoint) {
        Object testedInstance = null;

        if (testedObjectCreation != null) {
            testedInstance = testedObjectCreation.create(false, true);

            if (testedInstance != null) {
                setInstance(testClassInstance, testedInstance);
                registerTestedObject(injectionPoint, testedInstance);
            }
        }

        return testedInstance;
    }

    /**
     * Register tested object.
     *
     * @param injectionPoint
     *            the injection point
     * @param testedObject
     *            the tested object
     */
    private void registerTestedObject(@NonNull InjectionPoint injectionPoint, @NonNull Object testedObject) {
        injectionState.saveTestedObject(injectionPoint, testedObject, metadata.global());
    }

    /**
     * Perform field injection.
     *
     * @param targetClass
     *            the target class
     * @param testedObject
     *            the tested object
     */
    private void performFieldInjection(@NonNull Class<?> targetClass, @NonNull Object testedObject) {
        FieldInjection fieldInjection = new FieldInjection(injectionState, fullInjection);

        if (targetFields == null) {
            targetFields = Injector.findAllTargetInstanceFieldsInTestedClassHierarchy(targetClass, testedClass);
        }

        fieldInjection.injectIntoEligibleFields(targetFields, testedObject, testedClass);
    }

    /**
     * Clear if automatic creation.
     *
     * @param testClassInstance
     *            the test class instance
     * @param duringTearDown
     *            the during tear down
     */
    void clearIfAutomaticCreation(@NonNull Object testClassInstance, boolean duringTearDown) {
        if (createAutomatically && (duringTearDown ? !metadata.global() : !isAvailableDuringSetup())) {
            setInstance(testClassInstance, null);

            if (fullInjection != null) {
                fullInjection.clear();
            }
        }
    }
}
