/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.injection.InjectionPoint.getQualifiedName;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import mockit.internal.reflection.FieldReflection;
import mockit.internal.reflection.GenericTypeReflection;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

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
    /** The persistence managers. */
    private final List<Object> persistenceManagers = new ArrayList<>();
    /** The global persistence users. */
    private static final Set<InjectionPoint> globalPersistenceUsers = ConcurrentHashMap.newKeySet();
    /** The global target. */
    InjectionPoint globalTarget;
    /** The defer persistence cleanup. */
    boolean deferPersistenceCleanup;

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

        if (dependency == null && !injectionPoint.qualified) {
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
    @SuppressWarnings({ "unchecked", "TypeParameterUnusedInFormals" })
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

    // Spring requests a name without a required type and performs its own type check afterwards.
    /**
     * Get bean by name.
     *
     * @param name
     *            the name
     *
     * @return the object
     */
    Object getBeanByName(InjectionPoint name) {
        for (Map<InjectionPoint, Object> objects : List.of(testedObjects, instantiatedDependencies, globalObjects)) {
            Object found = null;
            for (Entry<InjectionPoint, Object> entry : objects.entrySet()) {
                if (name.hasSameName(entry.getKey())) {
                    if (found != null && !sameInstance(found, entry.getValue())) {
                        return null;
                    }
                    found = entry.getValue();
                }
            }
            if (found != null) {
                return found;
            }
        }
        return null;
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
        Object exact = availableObjects.get(injectionPoint);
        if (exact != null) {
            return exact;
        }

        // A qualifier requires a name match. Otherwise prefer matching names, then exact types.
        // Equally good distinct objects are ambiguous, regardless of iteration order.
        int best = 0;
        Object found = null;
        boolean ambiguous = false;
        for (Entry<InjectionPoint, Object> entry : availableObjects.entrySet()) {
            InjectionPoint candidate = entry.getKey();
            boolean sameName = injectionPoint.hasSameName(candidate);
            if (injectionPoint.qualified && !sameName) {
                continue;
            }
            boolean sameType = injectionPoint.type.equals(candidate.type);
            if (!sameType
                    && (reflection == null || !reflection.areMatchingTypes(injectionPoint.type, candidate.type))) {
                continue;
            }
            int rank = sameName ? 3 : sameType ? 2 : 1;
            if (rank > best) {
                best = rank;
                found = entry.getValue();
                ambiguous = false;
            } else if (rank == best && !sameInstance(found, entry.getValue())) {
                ambiguous = true;
            }
        }
        return ambiguous ? null : found;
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
        if (!deferPersistenceCleanup) {
            closePersistenceManagers();
        }
    }

    /**
     * Finish persistence scope.
     */
    void finishPersistenceScope() {
        deferPersistenceCleanup = false;
        if (!persistenceManagers.isEmpty()) {
            // Setup may have failed before normal tested-object cleanup ran.
            clearTestedObjectsAndInstantiatedDependencies();
        }
    }

    /**
     * Close persistence managers.
     */
    private void closePersistenceManagers() {
        try {
            PersistenceResources.release(persistenceManagers);
        } finally {
            persistenceManagers.clear();
        }
    }

    /**
     * Persistence factory.
     *
     * @param <F>
     *            the f
     * @param key
     *            the key
     * @param create
     *            the create
     * @param close
     *            the close
     *
     * @return the f
     */
    @SuppressWarnings("unchecked")
    public <F> F persistenceFactory(InjectionPoint key, Supplier<F> create, Consumer<F> close) {
        F supplied = (F) getInstantiatedDependency(null, key);
        return supplied != null ? supplied : PersistenceResources.factory(key, create, close);
    }

    /**
     * Save persistence manager.
     *
     * @param key
     *            the key
     * @param manager
     *            the manager
     * @param close
     *            the close
     */
    public void savePersistenceManager(InjectionPoint key, Object manager, Runnable close) {
        PersistenceResources.register(manager, close);
        persistenceManagers.add(manager);
        saveInstantiatedDependency(key, manager);
    }

    /**
     * Retain for global target.
     *
     * @param dependency
     *            the dependency
     */
    public void retainForGlobalTarget(Object dependency) {
        if (globalTarget != null && PersistenceResources.owns(dependency)) {
            persistenceManagers.removeIf(manager -> sameInstance(manager, dependency));
            globalPersistenceUsers.add(globalTarget);
        }
    }

    /**
     * Remove owned globals.
     *
     * @param factories
     *            the factories
     * @param managers
     *            the managers
     */
    static void removeOwnedGlobals(Map<Object, Runnable> factories, Map<Object, Runnable> managers) {
        globalObjects.entrySet().removeIf(entry -> factories.containsKey(entry.getValue())
                || managers.containsKey(entry.getValue()) || globalPersistenceUsers.contains(entry.getKey()));
        globalPersistenceUsers.clear();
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
