/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceUnit;

import java.lang.annotation.Annotation;

import mockit.internal.injection.InjectionPoint;
import mockit.internal.injection.InjectionProvider;
import mockit.internal.injection.InjectionState;

/**
 * Detects and resolves dependencies belonging to the <code>jakarta.persistence</code> API, namely
 * <code>EntityManagerFactory</code> and <code>EntityManager</code>.
 */
final class JPAJakartaDependencies {
    /**
     * Is applicable.
     *
     * @param dependencyType
     *            the dependency type
     *
     * @return true, if successful
     */
    static boolean isApplicable(@NonNull Class<?> dependencyType) {
        return dependencyType == EntityManager.class || dependencyType == EntityManagerFactory.class;
    }

    /** The injection state. */
    @NonNull
    private final InjectionState injectionState;
    /** The default persistence unit name. */
    @Nullable
    private String defaultPersistenceUnitName;

    /**
     * Instantiates a new jpa jakarta dependencies.
     *
     * @param injectionState
     *            the injection state
     */
    JPAJakartaDependencies(@NonNull InjectionState injectionState) {
        this.injectionState = injectionState;
    }

    /**
     * Get injection point if available.
     *
     * @param jpaAnnotation
     *            the jpa annotation
     *
     * @return the injection point
     */
    @Nullable
    InjectionPoint getInjectionPointIfAvailable(@NonNull Annotation jpaAnnotation) {
        Class<? extends Annotation> annotationType = jpaAnnotation.annotationType();
        Class<?> jpaClass;
        String unitName;

        if (annotationType == PersistenceUnit.class) {
            jpaClass = EntityManagerFactory.class;
            unitName = ((PersistenceUnit) jpaAnnotation).unitName();
        } else if (annotationType == PersistenceContext.class) {
            jpaClass = EntityManager.class;
            unitName = ((PersistenceContext) jpaAnnotation).unitName();
        } else {
            return null;
        }

        if (unitName.isEmpty()) {
            unitName = discoverNameOfDefaultPersistenceUnit();
        }

        return new InjectionPoint(jpaClass, unitName, true);
    }

    /**
     * Discover name of default persistence unit.
     *
     * @return the string
     */
    @NonNull
    private String discoverNameOfDefaultPersistenceUnit() {
        if (defaultPersistenceUnitName != null) {
            return defaultPersistenceUnitName;
        }

        defaultPersistenceUnitName = PersistenceUnitDiscovery.defaultUnit();
        return defaultPersistenceUnitName;
    }

    /**
     * Create and register dependency.
     *
     * @param dependencyType
     *            the dependency type
     * @param dependencyKey
     *            the dependency key
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @Nullable
    Object createAndRegisterDependency(@NonNull Class<?> dependencyType, @NonNull InjectionPoint dependencyKey,
            @Nullable InjectionProvider injectionProvider) {
        if (injectionProvider != null) {
            if (dependencyType == EntityManagerFactory.class
                    && injectionProvider.hasAnnotation(PersistenceUnit.class)) {
                InjectionPoint injectionPoint = createFactoryInjectionPoint(dependencyKey);
                return createAndRegisterEntityManagerFactory(injectionPoint);
            }

            if (dependencyType == EntityManager.class && injectionProvider.hasAnnotation(PersistenceContext.class)) {
                return createAndRegisterEntityManager(dependencyKey);
            }
        }

        return null;
    }

    /**
     * Create factory injection point.
     *
     * @param injectionPoint
     *            the injection point
     *
     * @return the injection point
     */
    @NonNull
    private InjectionPoint createFactoryInjectionPoint(@NonNull InjectionPoint injectionPoint) {
        String persistenceUnitName = getNameOfPersistentUnit(injectionPoint.name);
        return new InjectionPoint(EntityManagerFactory.class, persistenceUnitName, injectionPoint.qualified);
    }

    /**
     * Get name of persistent unit.
     *
     * @param injectionPointName
     *            the injection point name
     *
     * @return the string
     */
    @NonNull
    private String getNameOfPersistentUnit(@Nullable String injectionPointName) {
        return injectionPointName != null && !injectionPointName.isEmpty() ? injectionPointName
                : discoverNameOfDefaultPersistenceUnit();
    }

    /**
     * Create and register entity manager factory.
     *
     * @param injectionPoint
     *            the injection point
     *
     * @return the entity manager factory
     */
    @NonNull
    private EntityManagerFactory createAndRegisterEntityManagerFactory(@NonNull InjectionPoint injectionPoint) {
        return injectionState.persistenceFactory(injectionPoint,
                () -> Persistence.createEntityManagerFactory(injectionPoint.name), EntityManagerFactory::close);
    }

    /**
     * Create and register entity manager.
     *
     * @param injectionPoint
     *            the injection point
     *
     * @return the entity manager
     */
    @NonNull
    private EntityManager createAndRegisterEntityManager(@NonNull InjectionPoint injectionPoint) {
        InjectionPoint emFactoryKey = createFactoryInjectionPoint(injectionPoint);
        EntityManagerFactory emFactory = createAndRegisterEntityManagerFactory(emFactoryKey);
        EntityManager entityManager = emFactory.createEntityManager();
        injectionState.savePersistenceManager(injectionPoint, entityManager, entityManager::close);
        return entityManager;
    }
}
