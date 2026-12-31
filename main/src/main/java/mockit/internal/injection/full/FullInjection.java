/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import static java.lang.reflect.Modifier.isStatic;

import static mockit.internal.injection.InjectionPoint.JAKARTA_CONVERSATION_CLASS;
import static mockit.internal.injection.InjectionPoint.JAKARTA_INJECT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAKARTA_PERSISTENCE_UNIT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAKARTA_RESOURCE_CLASS;
import static mockit.internal.injection.InjectionPoint.JAKARTA_SERVLET_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_CONVERSATION_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_INJECT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_PERSISTENCE_UNIT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_RESOURCE_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_SERVLET_CLASS;
import static mockit.internal.reflection.ConstructorReflection.newInstanceUsingDefaultConstructorIfAvailable;
import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.logging.Logger;

import javax.sql.CommonDataSource;

import mockit.asm.jvmConstants.Access;
import mockit.internal.injection.InjectionPoint;
import mockit.internal.injection.InjectionProvider;
import mockit.internal.injection.InjectionState;
import mockit.internal.injection.Injector;
import mockit.internal.injection.TestedClass;
import mockit.internal.injection.TestedObjectCreation;

/**
 * Responsible for recursive injection of dependencies into a <code>@Tested(fullyInitialized = true)</code> object.
 */
public final class FullInjection {
    /** The invalid types. */
    private static final int INVALID_TYPES = Access.ABSTRACT + Access.ANNOTATION + Access.ENUM;

    /** The injection state. */
    @NonNull
    private final InjectionState injectionState;

    /** The tested class name. */
    @NonNull
    private final String testedClassName;

    /** The tested name. */
    @NonNull
    private final String testedName;

    /** The servlet jakarta dependencies. */
    @Nullable
    private final ServletJakartaDependencies servletJakartaDependencies;
    /** The servlet javax dependencies. */
    @Nullable
    private final ServletJavaxDependencies servletJavaxDependencies;

    /** The jpa jakarta dependencies. */
    @Nullable
    private final JPAJakartaDependencies jpaJakartaDependencies;
    /** The jpa javax dependencies. */
    @Nullable
    private final JPAJavaxDependencies jpaJavaxDependencies;

    /** The dependency class. */
    @Nullable
    private Class<?> dependencyClass;

    /** The parent injection provider. */
    @Nullable
    private InjectionProvider parentInjectionProvider;

    /**
     * Instantiates a new full injection.
     *
     * @param injectionState
     *            the injection state
     * @param testedClass
     *            the tested class
     * @param testedName
     *            the tested name
     */
    public FullInjection(@NonNull InjectionState injectionState, @NonNull Class<?> testedClass,
            @NonNull String testedName) {
        this.injectionState = injectionState;
        testedClassName = testedClass.getSimpleName();
        this.testedName = testedName;
        servletJakartaDependencies = JAKARTA_SERVLET_CLASS == null ? null
                : new ServletJakartaDependencies(injectionState);
        servletJavaxDependencies = JAVAX_SERVLET_CLASS == null ? null : new ServletJavaxDependencies(injectionState);
        jpaJakartaDependencies = JAKARTA_PERSISTENCE_UNIT_CLASS == null ? null
                : new JPAJakartaDependencies(injectionState);
        jpaJavaxDependencies = JAVAX_PERSISTENCE_UNIT_CLASS == null ? null : new JPAJavaxDependencies(injectionState);
    }

    /**
     * Create or reuse instance.
     *
     * @param testedClass
     *            the tested class
     * @param injector
     *            the injector
     * @param injectionProvider
     *            the injection provider
     * @param qualifiedName
     *            the qualified name
     *
     * @return the object
     */
    @Nullable
    public Object createOrReuseInstance(@NonNull TestedClass testedClass, @NonNull Injector injector,
            @Nullable InjectionProvider injectionProvider, @Nullable String qualifiedName) {
        setInjectionProvider(injectionProvider);

        InjectionPoint injectionPoint = getInjectionPoint(testedClass, injectionProvider, qualifiedName);
        Object dependency = injectionState.getInstantiatedDependency(testedClass, injectionPoint);

        if (dependency != null) {
            injectionState.retainForGlobalTarget(dependency);
            return dependency;
        }

        Class<?> typeToInject = dependencyClass;

        if (typeToInject == Logger.class) {
            return createLogger(testedClass);
        }

        if (typeToInject == null || !isInstantiableType(typeToInject)) {
            return null;
        }

        dependency = createInstance(testedClass, injector, injectionProvider, injectionPoint);
        injectionState.retainForGlobalTarget(dependency);
        return dependency;
    }

    /**
     * Sets the injection provider.
     *
     * @param injectionProvider
     *            the injection provider
     */
    public void setInjectionProvider(@Nullable InjectionProvider injectionProvider) {
        if (injectionProvider != null) {
            injectionProvider.parent = parentInjectionProvider;
        }

        parentInjectionProvider = injectionProvider;
    }

    /**
     * Get injection point.
     *
     * @param testedClass
     *            the tested class
     * @param injectionProvider
     *            the injection provider
     * @param qualifiedName
     *            the qualified name
     *
     * @return the injection point
     */
    @NonNull
    private InjectionPoint getInjectionPoint(@NonNull TestedClass testedClass,
            @Nullable InjectionProvider injectionProvider, @Nullable String qualifiedName) {
        if (injectionProvider == null) {
            dependencyClass = testedClass.targetClass;
            return new InjectionPoint(dependencyClass, qualifiedName, true);
        }

        Type dependencyType = injectionProvider.getDeclaredType();

        if (dependencyType instanceof TypeVariable<?>) {
            dependencyType = testedClass.reflection.resolveTypeVariable((TypeVariable<?>) dependencyType);
            dependencyClass = getClassType(dependencyType);
        } else {
            dependencyClass = injectionProvider.getClassOfDeclaredType();
        }

        if (qualifiedName != null && !qualifiedName.isEmpty()) {
            return new InjectionPoint(dependencyClass, qualifiedName, true);
        }

        if (jpaJakartaDependencies != null && JPAJakartaDependencies.isApplicable(dependencyClass)) {
            for (Annotation annotation : injectionProvider.getAnnotations()) {
                InjectionPoint injectionPoint = jpaJakartaDependencies.getInjectionPointIfAvailable(annotation);

                if (injectionPoint != null) {
                    return injectionPoint;
                }
            }
        }

        if (jpaJavaxDependencies != null && JPAJavaxDependencies.isApplicable(dependencyClass)) {
            for (Annotation annotation : injectionProvider.getAnnotations()) {
                InjectionPoint injectionPoint = jpaJavaxDependencies.getInjectionPointIfAvailable(annotation);

                if (injectionPoint != null) {
                    return injectionPoint;
                }
            }
        }

        return new InjectionPoint(dependencyType, injectionProvider.getName(), false);
    }

    /**
     * Create logger.
     *
     * @param testedClass
     *            the tested class
     *
     * @return the object
     */
    @NonNull
    private static Object createLogger(@NonNull TestedClass testedClass) {
        TestedClass testedClassWithLogger = testedClass.parent;
        assert testedClassWithLogger != null;
        return Logger.getLogger(testedClassWithLogger.nameOfTestedClass);
    }

    /**
     * Is instantiable type.
     *
     * @param type
     *            the type
     *
     * @return true, if successful
     */
    public static boolean isInstantiableType(@NonNull Class<?> type) {
        if (type.isPrimitive() || type.isArray() || type.isAnnotation()) {
            return false;
        }

        if (type.isInterface()) {
            return true;
        }

        int typeModifiers = type.getModifiers();

        if ((typeModifiers & INVALID_TYPES) != 0 || (!isStatic(typeModifiers) && type.isMemberClass())) {
            return false;
        }

        return type.getClassLoader() != null;
    }

    /**
     * Create instance.
     *
     * @param testedClass
     *            the tested class
     * @param injector
     *            the injector
     * @param injectionProvider
     *            the injection provider
     * @param injectionPoint
     *            the injection point
     *
     * @return the object
     */
    @Nullable
    private Object createInstance(@NonNull TestedClass testedClass, @NonNull Injector injector,
            @Nullable InjectionProvider injectionProvider, @NonNull InjectionPoint injectionPoint) {
        @SuppressWarnings("ConstantConditions")
        @NonNull
        Class<?> typeToInject = dependencyClass;
        Object dependency = null;

        if (typeToInject.isInterface()) {
            dependency = createInstanceOfSupportedInterfaceIfApplicable(testedClass, typeToInject, injectionPoint,
                    injectionProvider);

            if (dependency == null && typeToInject.getClassLoader() != null) {
                Class<?> resolvedType = injectionState.resolveInterface(typeToInject);

                if (resolvedType != null && !resolvedType.isInterface()) {
                    // noinspection AssignmentToMethodParameter
                    testedClass = new TestedClass(resolvedType, resolvedType);
                    typeToInject = resolvedType;
                }
            }
        }

        if (dependency == null) {
            dependency = createAndRegisterNewInstance(typeToInject, testedClass, injector, injectionPoint,
                    injectionProvider);
        }

        return dependency;
    }

    /**
     * Create instance of supported interface if applicable.
     *
     * @param testedClass
     *            the tested class
     * @param typeToInject
     *            the type to inject
     * @param injectionPoint
     *            the injection point
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @Nullable
    private Object createInstanceOfSupportedInterfaceIfApplicable(@NonNull TestedClass testedClass,
            @NonNull Class<?> typeToInject, @NonNull InjectionPoint injectionPoint,
            @Nullable InjectionProvider injectionProvider) {
        Object dependency = null;

        if (CommonDataSource.class.isAssignableFrom(typeToInject)) {
            dependency = createAndRegisterDataSource(testedClass, injectionPoint, injectionProvider);
        } else if (JAKARTA_INJECT_CLASS != null && typeToInject == jakarta.inject.Provider.class) {
            assert injectionProvider != null;
            dependency = createProviderJakartaInstance(injectionProvider);
        } else if (JAVAX_INJECT_CLASS != null && typeToInject == javax.inject.Provider.class) {
            assert injectionProvider != null;
            dependency = createProviderJavaxInstance(injectionProvider);
        } else if (JAKARTA_CONVERSATION_CLASS != null
                && typeToInject == jakarta.enterprise.context.Conversation.class) {
            dependency = createAndRegisterConversationJakartaInstance();
        } else if (JAVAX_CONVERSATION_CLASS != null && typeToInject == javax.enterprise.context.Conversation.class) {
            dependency = createAndRegisterConversationJavaxInstance();
        } else if (servletJakartaDependencies != null && ServletJakartaDependencies.isApplicable(typeToInject)) {
            dependency = servletJakartaDependencies.createAndRegisterDependency(typeToInject);
        } else if (servletJavaxDependencies != null && ServletJavaxDependencies.isApplicable(typeToInject)) {
            dependency = servletJavaxDependencies.createAndRegisterDependency(typeToInject);
        } else if (jpaJakartaDependencies != null && JPAJakartaDependencies.isApplicable(typeToInject)) {
            dependency = jpaJakartaDependencies.createAndRegisterDependency(typeToInject, injectionPoint,
                    injectionProvider);
        } else if (jpaJavaxDependencies != null && JPAJavaxDependencies.isApplicable(typeToInject)) {
            dependency = jpaJavaxDependencies.createAndRegisterDependency(typeToInject, injectionPoint,
                    injectionProvider);
        }

        return dependency;
    }

    /**
     * Create and register data source.
     *
     * @param testedClass
     *            the tested class
     * @param injectionPoint
     *            the injection point
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @Nullable
    private Object createAndRegisterDataSource(@NonNull TestedClass testedClass, @NonNull InjectionPoint injectionPoint,
            @Nullable InjectionProvider injectionProvider) {
        if (injectionProvider == null) {
            return null;
        }

        // Check annotation is present (both jars)
        if ((JAKARTA_RESOURCE_CLASS != null && injectionProvider.hasAnnotation(jakarta.annotation.Resource.class))
                || (JAVAX_RESOURCE_CLASS != null && injectionProvider.hasAnnotation(javax.annotation.Resource.class))) {
            TestDataSource dsCreation = new TestDataSource(injectionPoint);
            CommonDataSource dataSource = dsCreation.createIfDataSourceDefinitionAvailable(testedClass);

            if (dataSource != null) {
                injectionState.saveInstantiatedDependency(injectionPoint, dataSource);
            }

            return dataSource;
        }

        return null;
    }

    /**
     * Create provider jakarta instance.
     *
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @NonNull
    private Object createProviderJakartaInstance(@NonNull InjectionProvider injectionProvider) {
        ParameterizedType genericType = (ParameterizedType) injectionProvider.getDeclaredType();
        final Class<?> providedClass = (Class<?>) genericType.getActualTypeArguments()[0];

        if (providedClass.isAnnotationPresent(jakarta.inject.Singleton.class)) {
            return new jakarta.inject.Provider<Object>() {
                /** The dependency. */
                private Object dependency;

                @Override
                public synchronized Object get() {
                    if (dependency == null) {
                        dependency = createNewInstance(providedClass, true);
                    }

                    return dependency;
                }
            };
        }

        return (jakarta.inject.Provider<Object>) () -> createNewInstance(providedClass, false);
    }

    /**
     * Create provider javax instance.
     *
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @NonNull
    private Object createProviderJavaxInstance(@NonNull InjectionProvider injectionProvider) {
        ParameterizedType genericType = (ParameterizedType) injectionProvider.getDeclaredType();
        final Class<?> providedClass = (Class<?>) genericType.getActualTypeArguments()[0];

        if (providedClass.isAnnotationPresent(javax.inject.Singleton.class)) {
            return new javax.inject.Provider<Object>() {
                /** The dependency. */
                private Object dependency;

                @Override
                public synchronized Object get() {
                    if (dependency == null) {
                        dependency = createNewInstance(providedClass, true);
                    }

                    return dependency;
                }
            };
        }

        return (javax.inject.Provider<Object>) () -> createNewInstance(providedClass, false);
    }

    /**
     * Create new instance.
     *
     * @param classToInstantiate
     *            the class to instantiate
     * @param required
     *            the required
     *
     * @return the object
     */
    @Nullable
    private Object createNewInstance(@NonNull Class<?> classToInstantiate, boolean required) {
        if (classToInstantiate.isInterface()) {
            return null;
        }

        if (classToInstantiate.getClassLoader() == null) {
            return newInstanceUsingDefaultConstructorIfAvailable(classToInstantiate);
        }

        return new TestedObjectCreation(injectionState, this, classToInstantiate).create(required, false);
    }

    /**
     * Create and register conversation jakarta instance.
     *
     * @return the object
     */
    @NonNull
    private Object createAndRegisterConversationJakartaInstance() {
        jakarta.enterprise.context.Conversation conversation = new TestConversationJakarta();

        InjectionPoint injectionPoint = new InjectionPoint(jakarta.enterprise.context.Conversation.class);
        injectionState.saveInstantiatedDependency(injectionPoint, conversation);
        return conversation;
    }

    /**
     * Create and register conversation javax instance.
     *
     * @return the object
     */
    @NonNull
    private Object createAndRegisterConversationJavaxInstance() {
        javax.enterprise.context.Conversation conversation = new TestConversationJavax();

        InjectionPoint injectionPoint = new InjectionPoint(javax.enterprise.context.Conversation.class);
        injectionState.saveInstantiatedDependency(injectionPoint, conversation);
        return conversation;
    }

    /**
     * Create and register new instance.
     *
     * @param typeToInstantiate
     *            the type to instantiate
     * @param testedClass
     *            the tested class
     * @param injector
     *            the injector
     * @param injectionPoint
     *            the injection point
     * @param injectionProvider
     *            the injection provider
     *
     * @return the object
     */
    @Nullable
    private Object createAndRegisterNewInstance(@NonNull Class<?> typeToInstantiate, @NonNull TestedClass testedClass,
            @NonNull Injector injector, @NonNull InjectionPoint injectionPoint,
            @Nullable InjectionProvider injectionProvider) {
        Object dependency = createNewInstance(typeToInstantiate,
                injectionProvider != null && injectionProvider.isRequired());

        if (dependency != null) {
            if (injectionPoint.name == null) {
                assert injectionProvider != null;
                injectionPoint = new InjectionPoint(injectionPoint.type, injectionProvider.getName());
            }

            registerNewInstance(testedClass, injector, injectionPoint, dependency);
        }

        return dependency;
    }

    /**
     * Register new instance.
     *
     * @param testedClass
     *            the tested class
     * @param injector
     *            the injector
     * @param injectionPoint
     *            the injection point
     * @param dependency
     *            the dependency
     */
    private void registerNewInstance(@NonNull TestedClass testedClass, @NonNull Injector injector,
            @NonNull InjectionPoint injectionPoint, @NonNull Object dependency) {
        injectionState.saveInstantiatedDependency(injectionPoint, dependency);

        Class<?> instantiatedClass = dependency.getClass();

        if (testedClass.isClassFromSameModuleOrSystemAsTestedClass(instantiatedClass)) {
            injector.fillOutDependenciesRecursively(dependency, testedClass);
            injectionState.lifecycleMethods.findLifecycleMethods(instantiatedClass);
            injectionState.lifecycleMethods.executeInitializationMethodsIfAny(instantiatedClass, dependency);
        }
    }

    @Override
    public String toString() {
        String description = "@Tested object \"" + testedClassName + ' ' + testedName + '"';

        if (parentInjectionProvider != null) {
            InjectionProvider injectionProvider = parentInjectionProvider.parent;

            if (injectionProvider != null) {
                description = injectionProvider + "\r\n  of " + description;
            }
        }

        return description;
    }

    /**
     * Clear.
     */
    public void clear() {
        parentInjectionProvider = null;
    }
}
