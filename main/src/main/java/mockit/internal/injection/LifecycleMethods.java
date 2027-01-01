/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.injection.InjectionPoint.JAKARTA_POST_CONSTRUCT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAKARTA_SERVLET_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_POST_CONSTRUCT_CLASS;
import static mockit.internal.injection.InjectionPoint.JAVAX_SERVLET_CLASS;
import static mockit.internal.injection.InjectionPoint.isJakartaServlet;
import static mockit.internal.injection.InjectionPoint.isJavaxServlet;
import static mockit.internal.reflection.ParameterReflection.getParameterCount;
import static mockit.internal.util.Utilities.NO_ARGS;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import mockit.internal.reflection.MethodReflection;
import mockit.internal.state.TestRun;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class LifecycleMethods.
 */
public final class LifecycleMethods {

    /** The classes searched. */
    @NonNull
    private final List<Class<?>> classesSearched;

    /** The initialization methods. */
    @NonNull
    private final IdentityHashMap<Class<?>, Method> initializationMethods;

    /** The termination methods. */
    @NonNull
    private final IdentityHashMap<Class<?>, Method> terminationMethods;

    /** One callback per method and instance, in initialization order. */
    @NonNull
    private final List<Entry<Method, Object>> pendingTerminations;

    /** The servlet config. */
    @Nullable
    private Object servletConfig;

    /**
     * Instantiates a new lifecycle methods.
     */
    LifecycleMethods() {
        classesSearched = new ArrayList<>();
        initializationMethods = new IdentityHashMap<>();
        terminationMethods = new IdentityHashMap<>();
        pendingTerminations = new ArrayList<>();
    }

    /**
     * Find lifecycle methods.
     *
     * @param testedClass
     *            the tested class
     */
    public void findLifecycleMethods(@NonNull Class<?> testedClass) {
        if (testedClass.isInterface() || classesSearched.contains(testedClass)) {
            return;
        }

        boolean isServlet = isJakartaServlet(testedClass);
        if (!isServlet) {
            isServlet = isJavaxServlet(testedClass);
        }
        Class<?> classWithLifecycleMethods = testedClass;

        do {
            findLifecycleMethodsInSingleClass(isServlet, classWithLifecycleMethods);
            classWithLifecycleMethods = classWithLifecycleMethods.getSuperclass();
        } while (classWithLifecycleMethods != Object.class);

        classesSearched.add(testedClass);
    }

    /**
     * Find lifecycle methods in single class.
     *
     * @param isServlet
     *            the is servlet
     * @param classWithLifecycleMethods
     *            the class with lifecycle methods
     */
    private void findLifecycleMethodsInSingleClass(boolean isServlet, @NonNull Class<?> classWithLifecycleMethods) {
        Method initializationMethod = null;
        Method terminationMethod = null;
        int methodsFoundInSameClass = 0;

        for (Method method : classWithLifecycleMethods.getDeclaredMethods()) {
            if (method.isSynthetic()) {
                continue;
            }

            if (initializationMethod == null && isInitializationMethod(method, isServlet)) {
                initializationMethods.put(classWithLifecycleMethods, method);
                initializationMethod = method;
                methodsFoundInSameClass++;
            } else if (terminationMethod == null && isTerminationMethod(method, isServlet)) {
                terminationMethods.put(classWithLifecycleMethods, method);
                terminationMethod = method;
                methodsFoundInSameClass++;
            }

            if (methodsFoundInSameClass == 2) {
                break;
            }
        }
    }

    /**
     * Is initialization method.
     *
     * @param method
     *            the method
     * @param isServlet
     *            the is servlet
     *
     * @return true, if successful
     */
    private static boolean isInitializationMethod(@NonNull Method method, boolean isServlet) {
        if (hasLifecycleAnnotationJakarta(method, true) || hasLifecycleAnnotationJavax(method, true)) {
            return true;
        }

        if (isServlet && "init".equals(method.getName())) {
            Class<?>[] parameterTypes = method.getParameterTypes();

            if (parameterTypes.length != 1) {
                return false;
            }
            return (JAKARTA_SERVLET_CLASS != null && parameterTypes[0] == jakarta.servlet.ServletConfig.class)
                    || (JAVAX_SERVLET_CLASS != null && parameterTypes[0] == javax.servlet.ServletConfig.class);
        }

        return false;
    }

    /**
     * Has lifecycle annotation jakarta.
     *
     * @param method
     *            the method
     * @param postConstruct
     *            the post construct
     *
     * @return true, if successful
     */
    private static boolean hasLifecycleAnnotationJakarta(@NonNull Method method, boolean postConstruct) {
        if (JAKARTA_POST_CONSTRUCT_CLASS == null) {
            return false;
        }

        try {
            Class<? extends Annotation> lifecycleAnnotation = postConstruct ? jakarta.annotation.PostConstruct.class
                    : jakarta.annotation.PreDestroy.class;

            if (method.isAnnotationPresent(lifecycleAnnotation)) {
                return true;
            }
        } catch (NoClassDefFoundError ignore) {
            /* can occur on JDK 9 */ }

        return false;
    }

    /**
     * Has lifecycle annotation javax.
     *
     * @param method
     *            the method
     * @param postConstruct
     *            the post construct
     *
     * @return true, if successful
     */
    private static boolean hasLifecycleAnnotationJavax(@NonNull Method method, boolean postConstruct) {
        if (JAVAX_POST_CONSTRUCT_CLASS == null) {
            return false;
        }

        try {
            Class<? extends Annotation> lifecycleAnnotation = postConstruct ? javax.annotation.PostConstruct.class
                    : javax.annotation.PreDestroy.class;

            if (method.isAnnotationPresent(lifecycleAnnotation)) {
                return true;
            }
        } catch (NoClassDefFoundError ignore) {
            /* can occur on JDK 9 */ }

        return false;
    }

    /**
     * Is termination method.
     *
     * @param method
     *            the method
     * @param isServlet
     *            the is servlet
     *
     * @return true, if successful
     */
    private static boolean isTerminationMethod(@NonNull Method method, boolean isServlet) {
        return hasLifecycleAnnotationJakarta(method, false) || hasLifecycleAnnotationJavax(method, false)
                || (isServlet && "destroy".equals(method.getName()) && getParameterCount(method) == 0);
    }

    /**
     * Execute initialization methods if any.
     *
     * @param testedClass
     *            the tested class
     * @param testedObject
     *            the tested object
     */
    public void executeInitializationMethodsIfAny(@NonNull Class<?> testedClass, @NonNull Object testedObject) {
        Class<?> superclass = testedClass.getSuperclass();

        if (superclass != Object.class) {
            executeInitializationMethodsIfAny(superclass, testedObject);
        }

        Method postConstructMethod = initializationMethods.get(testedClass);

        if (postConstructMethod != null) {
            executeInitializationMethod(testedObject, postConstructMethod);
        }

        Method preDestroyMethod = terminationMethods.get(testedClass);

        if (preDestroyMethod != null) {
            for (Entry<Method, Object> pending : pendingTerminations) {
                if (sameInstance(pending.getValue(), testedObject) && pending.getKey().equals(preDestroyMethod)) {
                    return;
                }
            }
            pendingTerminations.add(Map.entry(preDestroyMethod, testedObject));
        }
    }

    /**
     * Execute initialization method.
     *
     * @param testedObject
     *            the tested object
     * @param initializationMethod
     *            the initialization method
     */
    private void executeInitializationMethod(@NonNull Object testedObject, @NonNull Method initializationMethod) {
        Object[] args = NO_ARGS;

        if ("init".equals(initializationMethod.getName()) && getParameterCount(initializationMethod) == 1) {
            args = new Object[] { servletConfig };
        }

        TestRun.exitNoMockingZone();

        try {
            MethodReflection.invoke(testedObject, initializationMethod, args);
        } finally {
            TestRun.enterNoMockingZone();
        }
    }

    /**
     * Execute termination methods if any.
     */
    void executeTerminationMethodsIfAny() {
        try {
            for (int i = pendingTerminations.size() - 1; i >= 0; i--) {
                Entry<Method, Object> pending = pendingTerminations.get(i);
                executeTerminationMethod(pending.getKey(), pending.getValue());
            }
        } finally {
            pendingTerminations.clear();
        }
    }

    /**
     * Execute termination method.
     *
     * @param terminationMethod
     *            the callback registered during initialization
     * @param testedObject
     *            the tested object
     */
    private static void executeTerminationMethod(@NonNull Method terminationMethod, @NonNull Object testedObject) {
        TestRun.exitNoMockingZone();

        try {
            MethodReflection.invoke(testedObject, terminationMethod);
        } catch (RuntimeException | AssertionError ignore) {
            // Continue cleanup even if a termination callback fails.
        } finally {
            TestRun.enterNoMockingZone();
        }
    }

    /**
     * Get servlet config for init methods if any.
     *
     * @param injectables
     *            the injectables
     * @param testClassInstance
     *            the test class instance
     */
    void getServletConfigForInitMethodsIfAny(@NonNull List<? extends InjectionProvider> injectables,
            @NonNull Object testClassInstance) {
        for (InjectionProvider injectable : injectables) {
            // Try Jakarta first
            if (JAKARTA_SERVLET_CLASS != null && injectable.getDeclaredType() == jakarta.servlet.ServletConfig.class) {
                servletConfig = injectable.getValue(testClassInstance);
                break;
            }

            // Then try Javax
            if (JAVAX_SERVLET_CLASS != null && injectable.getDeclaredType() == javax.servlet.ServletConfig.class) {
                servletConfig = injectable.getValue(testClassInstance);
                break;
            }
        }
    }

}
