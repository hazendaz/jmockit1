/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.injection.InjectionPoint.JAKARTA_INJECT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_INJECT_CLASS;
import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import mockit.internal.injection.InjectionPoint.KindOfInjectionPoint;
import mockit.internal.reflection.GenericTypeReflection;

/**
 * The Class InjectionProviders.
 */
public final class InjectionProviders {
    /** The injectables. */
    @NonNull
    private List<InjectionProvider> injectables;
    /** The consumed injection providers. */
    @NonNull
    private List<InjectionProvider> consumedInjectionProviders;
    /** The type of injection point. */
    private Type typeOfInjectionPoint;
    /** The kind of injection point. */
    private KindOfInjectionPoint kindOfInjectionPoint;

    /**
     * Instantiates a new injection providers.
     *
     * @param lifecycleMethods
     *            the lifecycle methods
     */
    InjectionProviders(@NonNull LifecycleMethods lifecycleMethods) {
        injectables = List.of();
        consumedInjectionProviders = new ArrayList<>();
    }

    /**
     * Sets the injectables.
     *
     * @param injectables
     *            the injectables
     *
     * @return true, if successful
     */
    boolean setInjectables(
            @SuppressWarnings("ParameterHidesMemberVariable") @NonNull List<? extends InjectionProvider> injectables) {
        if (injectables.isEmpty()) {
            this.injectables = List.of();
            return false;
        }

        this.injectables = new ArrayList<>(injectables);
        return true;
    }

    /**
     * Add injectables.
     *
     * @param injectablesToAdd
     *            the injectables to add
     *
     * @return the list
     */
    @NonNull
    List<InjectionProvider> addInjectables(@NonNull List<? extends InjectionProvider> injectablesToAdd) {
        if (!injectablesToAdd.isEmpty()) {
            if (injectables.isEmpty()) {
                injectables = new ArrayList<>(injectablesToAdd);
            } else {
                injectables.addAll(injectablesToAdd);
            }
        }

        return injectables;
    }

    /**
     * Set type of injection point.
     *
     * @param typeOfInjectionPoint
     *            the type of injection point
     * @param kindOfInjectionPoint
     *            the kind of injection point
     */
    public void setTypeOfInjectionPoint(@NonNull Type typeOfInjectionPoint,
            @NonNull KindOfInjectionPoint kindOfInjectionPoint) {
        this.typeOfInjectionPoint = typeOfInjectionPoint;
        this.kindOfInjectionPoint = kindOfInjectionPoint;
    }

    /**
     * Get provider by type and optionally name.
     *
     * @param nameOfInjectionPoint
     *            the name of injection point
     * @param testedClass
     *            the tested class
     *
     * @return the injection provider
     */
    @Nullable
    public InjectionProvider getProviderByTypeAndOptionallyName(@NonNull String nameOfInjectionPoint,
            @NonNull TestedClass testedClass) {
        if (kindOfInjectionPoint == KindOfInjectionPoint.Required) {
            Type elementTypeOfIterable = getElementTypeIfIterable(typeOfInjectionPoint);

            if (elementTypeOfIterable != null) {
                InjectionProvider provider = findInjectablesByTypeOnly(elementTypeOfIterable, testedClass);
                if (provider == null && InjectionPoint.isCdiInstance(typeOfInjectionPoint)) {
                    return new MultiValuedProvider(elementTypeOfIterable);
                }
                return provider;
            }
        }

        return findInjectableByTypeAndOptionallyName(nameOfInjectionPoint, testedClass);
    }

    /**
     * Get element type if iterable.
     *
     * @param injectableType
     *            the injectable type
     *
     * @return the type
     */
    @Nullable
    private static Type getElementTypeIfIterable(@NonNull Type injectableType) {
        if (injectableType instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) injectableType;
            Class<?> classOfInjectionPoint = (Class<?>) parameterizedType.getRawType();

            if (Iterable.class.isAssignableFrom(classOfInjectionPoint)) {
                return parameterizedType.getActualTypeArguments()[0];
            }
        }

        return null;
    }

    /**
     * Find next injectable for injection point.
     *
     * @param testedClass
     *            the tested class
     *
     * @return the injection provider
     */
    @Nullable
    public InjectionProvider findNextInjectableForInjectionPoint(@NonNull TestedClass testedClass) {
        for (InjectionProvider injectable : injectables) {
            if (hasTypeAssignableToInjectionPoint(injectable, testedClass)
                    && !consumedInjectionProviders.contains(injectable)) {
                return injectable;
            }
        }

        return null;
    }

    /**
     * Has type assignable to injection point.
     *
     * @param injectable
     *            the injectable
     * @param testedClass
     *            the tested class
     *
     * @return true, if successful
     */
    private boolean hasTypeAssignableToInjectionPoint(@NonNull InjectionProvider injectable,
            @NonNull TestedClass testedClass) {
        Type declaredType = injectable.getDeclaredType();
        return isAssignableToInjectionPoint(declaredType, testedClass);
    }

    /**
     * Is assignable to injection point.
     *
     * @param injectableType
     *            the injectable type
     * @param testedClass
     *            the tested class
     *
     * @return true, if successful
     */
    boolean isAssignableToInjectionPoint(@NonNull Type injectableType, @NonNull TestedClass testedClass) {
        if (testedClass.reflection.areMatchingTypes(typeOfInjectionPoint, injectableType)) {
            return true;
        }

        if (typeOfInjectionPoint instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) typeOfInjectionPoint;
            Class<?> classOfInjectionPoint = (Class<?>) parameterizedType.getRawType();

            if ((kindOfInjectionPoint == KindOfInjectionPoint.Required
                    && Iterable.class.isAssignableFrom(classOfInjectionPoint))
                    || ((JAKARTA_INJECT_CLASS != null
                            && jakarta.inject.Provider.class.isAssignableFrom(classOfInjectionPoint))
                            || (JAVAX_INJECT_CLASS != null
                                    && javax.inject.Provider.class.isAssignableFrom(classOfInjectionPoint)))) {
                Type providedType = parameterizedType.getActualTypeArguments()[0];

                if (providedType.equals(injectableType)) {
                    return true;
                }

                Class<?> injectableClass = getClassType(injectableType);
                Class<?> providedClass = getClassType(providedType);

                return providedClass.isAssignableFrom(injectableClass);
            }
        }

        return false;
    }

    /**
     * Find injectables by type only.
     *
     * @param elementType
     *            the element type
     * @param testedClass
     *            the tested class
     *
     * @return the injection provider
     */
    @Nullable
    private InjectionProvider findInjectablesByTypeOnly(@NonNull Type elementType, @NonNull TestedClass testedClass) {
        GenericTypeReflection typeReflection = testedClass.reflection;
        MultiValuedProvider found = null;

        for (InjectionProvider injectable : injectables) {
            Type injectableType = injectable.getDeclaredType();
            Type elementTypeOfIterable = getElementTypeIfIterable(injectableType);

            if (elementTypeOfIterable != null && typeReflection.areMatchingTypes(elementType, elementTypeOfIterable)) {
                return injectable;
            }

            if (isAssignableToInjectionPoint(injectableType, testedClass)) {
                if (found == null) {
                    found = new MultiValuedProvider(elementType);
                }

                found.addInjectable(injectable);
            }
        }

        return found;
    }

    /**
     * Find injectable by type and optionally name.
     *
     * @param nameOfInjectionPoint
     *            the name of injection point
     * @param testedClass
     *            the tested class
     *
     * @return the injection provider
     */
    @Nullable
    private InjectionProvider findInjectableByTypeAndOptionallyName(@NonNull String nameOfInjectionPoint,
            @NonNull TestedClass testedClass) {
        InjectionProvider foundInjectable = null;

        for (InjectionProvider injectable : injectables) {
            if (hasTypeAssignableToInjectionPoint(injectable, testedClass)) {
                if (nameOfInjectionPoint.equals(injectable.getName())) {
                    return injectable;
                }

                if (foundInjectable == null) {
                    foundInjectable = injectable;
                }
            }
        }

        return foundInjectable;
    }

    /**
     * Find injectable by type and name.
     *
     * @param nameOfInjectionPoint
     *            the name of injection point
     * @param testedClass
     *            the tested class
     *
     * @return the injection provider
     */
    @Nullable
    InjectionProvider findInjectableByTypeAndName(@NonNull String nameOfInjectionPoint,
            @NonNull TestedClass testedClass) {
        for (InjectionProvider injectable : injectables) {
            if (hasTypeAssignableToInjectionPoint(injectable, testedClass)
                    && nameOfInjectionPoint.equals(injectable.getName())) {
                return injectable;
            }
        }

        return null;
    }

    /**
     * Get value to inject.
     *
     * @param injectionProvider
     *            the injection provider
     * @param currentTestClassInstance
     *            the current test class instance
     *
     * @return the object
     */
    @Nullable
    Object getValueToInject(@NonNull InjectionProvider injectionProvider, @Nullable Object currentTestClassInstance) {
        if (consumedInjectionProviders.contains(injectionProvider)) {
            return null;
        }

        Object value = injectionProvider.getValue(currentTestClassInstance);

        if (value != null) {
            consumedInjectionProviders.add(injectionProvider);
        }

        return value;
    }

    /**
     * Reset consumed injection providers.
     */
    void resetConsumedInjectionProviders() {
        consumedInjectionProviders.clear();
    }

    /**
     * Save consumed injection providers.
     *
     * @return the list
     */
    @NonNull
    public List<InjectionProvider> saveConsumedInjectionProviders() {
        List<InjectionProvider> previouslyConsumed = consumedInjectionProviders;
        consumedInjectionProviders = new ArrayList<>();
        return previouslyConsumed;
    }

    /**
     * Restore consumed injection providers.
     *
     * @param previouslyConsumed
     *            the previously consumed
     */
    public void restoreConsumedInjectionProviders(@NonNull List<InjectionProvider> previouslyConsumed) {
        consumedInjectionProviders = previouslyConsumed;
    }
}
