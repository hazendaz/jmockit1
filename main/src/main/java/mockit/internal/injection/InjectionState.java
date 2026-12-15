/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.injection.InjectionPoint.getQualifiedName;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

import mockit.internal.reflection.FieldReflection;
import mockit.internal.reflection.GenericTypeReflection;

/**
 * Holds state used throughout the injection process while it's in progress for a given set of tested objects.
 */
public final class InjectionState {
    /** The global objects. */
    @NonNull
    private static final Map<InjectionPoint, Object> globalObjects = new ConcurrentHashMap<>(2);

    /** The tested objects. */
    @NonNull
    private final Map<InjectionPoint, Object> testedObjects;
    /** The instantiated dependencies. */
    @NonNull
    private final Map<InjectionPoint, Object> instantiatedDependencies;
    /** The injection providers. */
    @NonNull
    public final InjectionProviders injectionProviders;
    /** The lifecycle methods. */
    @NonNull
    public final LifecycleMethods lifecycleMethods;
    /** The interface resolution. */
    @NonNull
    final InterfaceResolution interfaceResolution;
    /** The bean exporter. */
    @Nullable
    private BeanExporter beanExporter;
    /** The current test class instance. */
    private Object currentTestClassInstance;

    /**
     * Instantiates a new injection state.
     */
    InjectionState() {
        testedObjects = new LinkedHashMap<>();
        instantiatedDependencies = new LinkedHashMap<>();
        lifecycleMethods = new LifecycleMethods();
        injectionProviders = new InjectionProviders(lifecycleMethods);
        interfaceResolution = new InterfaceResolution();
    }

    /**
     * Set injectables.
     *
     * @param testClassInstance
     *            the test class instance
     * @param injectables
     *            the injectables
     */
    void setInjectables(@NonNull Object testClassInstance, @NonNull List<? extends InjectionProvider> injectables) {
        currentTestClassInstance = testClassInstance;
        injectionProviders.setInjectables(injectables);
        lifecycleMethods.getServletConfigForInitMethodsIfAny(injectables, testClassInstance);
    }

    /**
     * Add injectables.
     *
     * @param testClassInstance
     *            the test class instance
     * @param injectablesToAdd
     *            the injectables to add
     */
    void addInjectables(@NonNull Object testClassInstance,
            @NonNull List<? extends InjectionProvider> injectablesToAdd) {
        currentTestClassInstance = testClassInstance;
        List<InjectionProvider> injectables = injectionProviders.addInjectables(injectablesToAdd);
        lifecycleMethods.getServletConfigForInitMethodsIfAny(injectables, testClassInstance);
    }

    /**
     * Gets the current test class instance.
     *
     * @return the current test class instance
     */
    Object getCurrentTestClassInstance() {
        return currentTestClassInstance;
    }

    /**
     * Get value to inject.
     *
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @Nullable
    public Object getValueToInject(@NonNull InjectionProvider injectionProvider) {
        return injectionProviders.getValueToInject(injectionProvider, currentTestClassInstance);
    }

    /**
     * Save tested object.
     *
     * @param key
     *            the key
     * @param testedObject
     *            the tested object
     * @param global
     *            the global
     */
    void saveTestedObject(@NonNull InjectionPoint key, @NonNull Object testedObject, boolean global) {
        Map<InjectionPoint, Object> objects = global ? globalObjects : testedObjects;
        objects.put(key, testedObject);
    }

    /**
     * Get tested instance.
     *
     * @param injectionPoint
     *            the injection point
     * @param global
     *            the global
     *
     * @return the object
     */
    @Nullable
    Object getTestedInstance(@NonNull InjectionPoint injectionPoint, boolean global) {
        Object testedInstance = instantiatedDependencies.isEmpty() ? null
                : findPreviouslyInstantiatedDependency(injectionPoint);

        if (testedInstance == null) {
            testedInstance = testedObjects.isEmpty() ? null : getValueFromExistingTestedObject(injectionPoint);
        }

        if (testedInstance == null && global) {
            testedInstance = globalObjects.get(injectionPoint);
        }

        return testedInstance;
    }

    /**
     * Find previously instantiated dependency.
     *
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    private Object findPreviouslyInstantiatedDependency(@NonNull InjectionPoint injectionPoint) {
        Object dependency = instantiatedDependencies.get(injectionPoint);

        if (dependency == null) {
            InjectionPoint injectionPointWithTypeOnly = new InjectionPoint(injectionPoint.type);
            dependency = instantiatedDependencies.get(injectionPointWithTypeOnly);

            if (dependency == null) {
                dependency = findMatchingObject(instantiatedDependencies, null, injectionPointWithTypeOnly);
            }
        }

        return dependency;
    }

    /**
     * Get value from existing tested object.
     *
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    private Object getValueFromExistingTestedObject(@NonNull InjectionPoint injectionPoint) {
        for (Object testedObject : testedObjects.values()) {
            Object fieldValue = getValueFromFieldOfEquivalentTypeAndName(injectionPoint, testedObject);

            if (fieldValue != null) {
                return fieldValue;
            }
        }

        return null;
    }

    /**
     * Get value from field of equivalent type and name.
     *
     * @param injectionPoint
     *            the injection point
     * @param testedObject
     *            the tested object
     *
     * @return the object
     */
    @Nullable
    private static Object getValueFromFieldOfEquivalentTypeAndName(@NonNull InjectionPoint injectionPoint,
            @NonNull Object testedObject) {
        for (Field internalField : testedObject.getClass().getDeclaredFields()) {
            Type fieldType = internalField.getGenericType();
            String qualifiedName = getQualifiedName(internalField.getDeclaredAnnotations());
            boolean qualified = qualifiedName != null;
            String fieldName = qualified ? qualifiedName : internalField.getName();
            InjectionPoint internalInjectionPoint = new InjectionPoint(fieldType, fieldName, qualified);

            if (internalInjectionPoint.equals(injectionPoint)) {
                return FieldReflection.getFieldValue(internalField, testedObject);
            }
        }

        return null;
    }

    /**
     * Get global dependency.
     *
     * @param <D>
     *            the d
     * @param key
     *            the key
     *
     * @return the d
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public static <D> D getGlobalDependency(@NonNull InjectionPoint key) {
        return (D) globalObjects.get(key);
    }

    /**
     * Get tested value.
     *
     * @param testedClass
     *            the tested class
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    public Object getTestedValue(@NonNull TestedClass testedClass, @NonNull InjectionPoint injectionPoint) {
        Object testedValue = testedObjects.get(injectionPoint);

        if (testedValue == null) {
            testedValue = findMatchingObject(testedObjects, testedClass, injectionPoint);
        }

        return testedValue;
    }

    /**
     * Get instantiated dependency.
     *
     * @param testedClass
     *            the tested class
     * @param dependencyKey
     *            the dependency key
     *
     * @return the object
     */
    @Nullable
    public Object getInstantiatedDependency(@Nullable TestedClass testedClass, @NonNull InjectionPoint dependencyKey) {
        Object dependency = testedObjects.get(dependencyKey);

        if (dependency == null) {
            dependency = findMatchingObject(testedObjects, testedClass, dependencyKey);

            if (dependency == null) {
                dependency = instantiatedDependencies.get(dependencyKey);

                if (dependency == null) {
                    dependency = findMatchingObject(instantiatedDependencies, testedClass, dependencyKey);

                    if (dependency == null) {
                        dependency = findMatchingObject(globalObjects, testedClass, dependencyKey);
                    }
                }
            }
        }

        return dependency;
    }

    /**
     * Find matching object.
     *
     * @param availableObjects
     *            the available objects
     * @param testedClass
     *            the tested class
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    private static Object findMatchingObject(@NonNull Map<InjectionPoint, Object> availableObjects,
            @Nullable TestedClass testedClass, @NonNull InjectionPoint injectionPoint) {
        if (availableObjects.isEmpty()) {
            return null;
        }

        GenericTypeReflection reflection = testedClass == null ? null : testedClass.reflection;
        Type dependencyType = injectionPoint.type;
        Object found = null;

        for (Entry<InjectionPoint, Object> injectionPointAndObject : availableObjects.entrySet()) {
            InjectionPoint dependencyIP = injectionPointAndObject.getKey();
            Object dependencyObject = injectionPointAndObject.getValue();

            if (injectionPoint.equals(dependencyIP)) {
                return dependencyObject;
            }

            if (reflection != null) {
                if (!reflection.areMatchingTypes(dependencyType, dependencyIP.type)) {
                    continue;
                }
                found = dependencyObject;
            }

            if (injectionPoint.hasSameName(dependencyIP)) {
                return dependencyObject;
            }
        }

        return injectionPoint.qualified ? null : found;
    }

    /**
     * Save instantiated dependency.
     *
     * @param dependencyKey
     *            the dependency key
     * @param dependency
     *            the dependency
     */
    public void saveInstantiatedDependency(@NonNull InjectionPoint dependencyKey, @NonNull Object dependency) {
        instantiatedDependencies.put(dependencyKey, dependency);
    }

    /**
     * Save global dependency.
     *
     * @param dependencyKey
     *            the dependency key
     * @param dependency
     *            the dependency
     */
    public static void saveGlobalDependency(@NonNull InjectionPoint dependencyKey, @NonNull Object dependency) {
        globalObjects.put(dependencyKey, dependency);
    }

    /**
     * Clear tested objects and instantiated dependencies.
     */
    void clearTestedObjectsAndInstantiatedDependencies() {
        testedObjects.clear();
        instantiatedDependencies.clear();
    }

    /**
     * Gets the bean exporter.
     *
     * @return the bean exporter
     */
    @NonNull
    BeanExporter getBeanExporter() {
        if (beanExporter == null) {
            beanExporter = new BeanExporter(this);
        }

        return beanExporter;
    }

    /**
     * Resolve interface.
     *
     * @param anInterface
     *            the an interface
     *
     * @return the class
     */
    @Nullable
    public Class<?> resolveInterface(@NonNull Class<?> anInterface) {
        return interfaceResolution.resolveInterface(anInterface, currentTestClassInstance);
    }
}
