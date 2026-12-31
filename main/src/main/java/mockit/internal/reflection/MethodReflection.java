/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static java.lang.reflect.Modifier.isPrivate;
import static java.lang.reflect.Modifier.isStatic;

import static mockit.internal.reflection.ParameterReflection.acceptsArgumentTypes;
import static mockit.internal.reflection.ParameterReflection.getArgumentTypesFromArgumentValues;
import static mockit.internal.reflection.ParameterReflection.getParameterTypesDescription;
import static mockit.internal.reflection.ParameterReflection.hasMoreSpecificTypes;
import static mockit.internal.reflection.ParameterReflection.indexOfFirstRealParameter;
import static mockit.internal.reflection.ParameterReflection.matchesParameterTypes;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.regex.Pattern;

import mockit.Delegate;
import mockit.internal.util.StackTrace;
import mockit.internal.util.Utilities;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class MethodReflection.
 */
// The caller supplies the expected type of the reflective result through assignment.
@SuppressWarnings("TypeParameterUnusedInFormals")
public final class MethodReflection {
    /** The java lang. */
    @NonNull
    public static final Pattern JAVA_LANG = Pattern.compile("java.lang.", Pattern.LITERAL);

    /**
     * Instantiates a new method reflection.
     */
    private MethodReflection() {
    }

    /**
     * Invoke.
     *
     * @param <T>
     *            the t
     * @param theClass
     *            the the class
     * @param targetInstance
     *            the target instance
     * @param methodName
     *            the method name
     * @param paramTypes
     *            the param types
     * @param methodArgs
     *            the method args
     *
     * @return the t
     */
    @Nullable
    public static <T> T invoke(@NonNull Class<?> theClass, @Nullable Object targetInstance, @NonNull String methodName,
            Class<?> @NonNull [] paramTypes, Object @NonNull... methodArgs) {
        Method method = findSpecifiedMethod(theClass, methodName, paramTypes);
        return invoke(targetInstance, method, methodArgs);
    }

    /**
     * Find specified method.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param paramTypes
     *            the param types
     *
     * @return the method
     */
    @NonNull
    private static Method findSpecifiedMethod(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] paramTypes) {
        while (true) {
            Method declaredMethod = findSpecifiedMethodInGivenClass(theClass, methodName, paramTypes);

            if (declaredMethod != null) {
                return declaredMethod;
            }

            Class<?> superClass = theClass.getSuperclass();

            if (superClass == null || superClass == Object.class) {
                String paramTypesDesc = getParameterTypesDescription(paramTypes);
                throw new IllegalArgumentException("Specified method not found: " + methodName + paramTypesDesc);
            }

            // noinspection AssignmentToMethodParameter
            theClass = superClass;
        }
    }

    /**
     * Find specified method in given class.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param paramTypes
     *            the param types
     *
     * @return the method
     */
    @Nullable
    private static Method findSpecifiedMethodInGivenClass(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] paramTypes) {
        for (Method declaredMethod : theClass.getDeclaredMethods()) {
            if (declaredMethod.getName().equals(methodName)) {
                Class<?>[] declaredParameterTypes = declaredMethod.getParameterTypes();
                int firstRealParameter = indexOfFirstRealParameter(declaredParameterTypes, paramTypes);

                if (firstRealParameter >= 0
                        && matchesParameterTypes(declaredMethod.getParameterTypes(), paramTypes, firstRealParameter)) {
                    return declaredMethod;
                }
            }
        }

        return null;
    }

    /**
     * Invoke public if available.
     *
     * @param <T>
     *            the t
     * @param aClass
     *            the a class
     * @param targetInstance
     *            the target instance
     * @param methodName
     *            the method name
     * @param parameterTypes
     *            the parameter types
     * @param methodArgs
     *            the method args
     *
     * @return the t
     */
    @Nullable
    public static <T> T invokePublicIfAvailable(@NonNull Class<?> aClass, @Nullable Object targetInstance,
            @NonNull String methodName, Class<?> @NonNull [] parameterTypes, Object @NonNull... methodArgs) {
        Method publicMethod;
        try {
            publicMethod = aClass.getMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException ignore) {
            return null;
        }

        return invoke(targetInstance, publicMethod, methodArgs);
    }

    /**
     * Invoke with checked throws.
     *
     * @param <T>
     *            the t
     * @param theClass
     *            the the class
     * @param targetInstance
     *            the target instance
     * @param methodName
     *            the method name
     * @param paramTypes
     *            the param types
     * @param methodArgs
     *            the method args
     *
     * @return the t
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    public static <T> T invokeWithCheckedThrows(@NonNull Class<?> theClass, @Nullable Object targetInstance,
            @NonNull String methodName, Class<?> @NonNull [] paramTypes, Object @NonNull... methodArgs)
            throws Throwable {
        Method method = findSpecifiedMethod(theClass, methodName, paramTypes);
        return invokeWithCheckedThrows(targetInstance, method, methodArgs);
    }

    /**
     * Invoke.
     *
     * @param <T>
     *            the t
     * @param targetInstance
     *            the target instance
     * @param method
     *            the method
     * @param methodArgs
     *            the method args
     *
     * @return the t
     */
    @Nullable
    public static <T> T invoke(@Nullable Object targetInstance, @NonNull Method method, Object @NonNull... methodArgs) {
        Utilities.ensureThatMemberIsAccessible(method);

        try {
            // noinspection unchecked
            return (T) method.invoke(targetInstance, methodArgs);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        } catch (IllegalArgumentException e) {
            StackTrace.filterStackTrace(e);
            throw new IllegalArgumentException("Failure to invoke method: " + method, e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();

            if (cause instanceof Error) {
                throw (Error) cause;
            } else if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            } else {
                ThrowOfCheckedException.doThrow((Exception) cause);
                return null;
            }
        }
    }

    /**
     * Invoke with checked throws.
     *
     * @param <T>
     *            the t
     * @param targetInstance
     *            the target instance
     * @param method
     *            the method
     * @param methodArgs
     *            the method args
     *
     * @return the t
     *
     * @throws Throwable
     *             the throwable
     */
    @Nullable
    public static <T> T invokeWithCheckedThrows(@Nullable Object targetInstance, @NonNull Method method,
            Object @NonNull... methodArgs) throws Throwable {
        Utilities.ensureThatMemberIsAccessible(method);

        try {
            // noinspection unchecked
            return (T) method.invoke(targetInstance, methodArgs);
        } catch (IllegalArgumentException e) {
            StackTrace.filterStackTrace(e);
            throw new IllegalArgumentException("Failure to invoke method: " + method, e);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /**
     * Invoke.
     *
     * @param <T>
     *            the t
     * @param theClass
     *            the the class
     * @param targetInstance
     *            the target instance
     * @param methodName
     *            the method name
     * @param methodArgs
     *            the method args
     *
     * @return the t
     */
    @Nullable
    public static <T> T invoke(@NonNull Class<?> theClass, @Nullable Object targetInstance, @NonNull String methodName,
            Object @NonNull... methodArgs) {
        boolean staticMethod = targetInstance == null;
        Class<?>[] argTypes = getArgumentTypesFromArgumentValues(methodArgs);
        Method method = staticMethod ? findCompatibleStaticMethod(theClass, methodName, argTypes)
                : findCompatibleMethod(theClass, methodName, argTypes);

        if (staticMethod && !isStatic(method.getModifiers())) {
            throw new IllegalArgumentException(
                    "Attempted to invoke non-static method without an instance to invoke it on");
        }

        T result = invoke(targetInstance, method, methodArgs);
        return result;
    }

    /**
     * Find compatible static method.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param argTypes
     *            the arg types
     *
     * @return the method
     */
    @NonNull
    private static Method findCompatibleStaticMethod(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] argTypes) {
        Method methodFound = findCompatibleMethodInClass(theClass, methodName, argTypes);

        if (methodFound != null) {
            return methodFound;
        }

        String argTypesDesc = getParameterTypesDescription(argTypes);
        throw new IllegalArgumentException("No compatible static method found: " + methodName + argTypesDesc);
    }

    /**
     * Find compatible method.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param argTypes
     *            the arg types
     *
     * @return the method
     */
    @NonNull
    public static Method findCompatibleMethod(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] argTypes) {
        Method methodFound = findCompatibleMethodIfAvailable(theClass, methodName, argTypes);

        if (methodFound != null) {
            return methodFound;
        }

        String argTypesDesc = getParameterTypesDescription(argTypes);
        throw new IllegalArgumentException("No compatible method found: " + methodName + argTypesDesc);
    }

    /**
     * Find compatible method if available.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param argTypes
     *            the arg types
     *
     * @return the method
     */
    @Nullable
    private static Method findCompatibleMethodIfAvailable(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] argTypes) {
        Method methodFound = null;

        while (true) {
            Method compatibleMethod = findCompatibleMethodInClass(theClass, methodName, argTypes);

            if (compatibleMethod != null && (methodFound == null
                    || hasMoreSpecificTypes(compatibleMethod.getParameterTypes(), methodFound.getParameterTypes()))) {
                methodFound = compatibleMethod;
            }

            Class<?> superClass = theClass.getSuperclass();

            if (superClass == null || superClass == Object.class) {
                break;
            }

            // noinspection AssignmentToMethodParameter
            theClass = superClass;
        }

        return methodFound;
    }

    /**
     * Find compatible method in class.
     *
     * @param theClass
     *            the the class
     * @param methodName
     *            the method name
     * @param argTypes
     *            the arg types
     *
     * @return the method
     */
    @Nullable
    private static Method findCompatibleMethodInClass(@NonNull Class<?> theClass, @NonNull String methodName,
            Class<?> @NonNull [] argTypes) {
        Method found = null;
        Class<?>[] foundParamTypes = null;

        for (Method declaredMethod : theClass.getDeclaredMethods()) {
            if (declaredMethod.getName().equals(methodName)) {
                Class<?>[] declaredParamTypes = declaredMethod.getParameterTypes();
                int firstRealParameter = indexOfFirstRealParameter(declaredParamTypes, argTypes);

                if (firstRealParameter >= 0
                        && (matchesParameterTypes(declaredParamTypes, argTypes, firstRealParameter)
                                || acceptsArgumentTypes(declaredParamTypes, argTypes, firstRealParameter))
                        && (foundParamTypes == null || hasMoreSpecificTypes(declaredParamTypes, foundParamTypes))) {
                    found = declaredMethod;
                    foundParamTypes = declaredParamTypes;
                }
            }
        }

        return found;
    }

    /**
     * Find non private handler method.
     *
     * @param handler
     *            the handler
     *
     * @return the method
     */
    @NonNull
    public static Method findNonPrivateHandlerMethod(@NonNull Object handler) {
        Class<?> handlerClass = handler.getClass();
        Method nonPrivateMethod;

        do {
            nonPrivateMethod = findNonPrivateHandlerMethod(handlerClass);

            if (nonPrivateMethod != null) {
                break;
            }

            handlerClass = handlerClass.getSuperclass();
        } while (handlerClass != null && handlerClass != Object.class);

        if (nonPrivateMethod == null) {
            throw new IllegalArgumentException("No non-private instance method found");
        }

        return nonPrivateMethod;
    }

    /**
     * Find non private handler method.
     *
     * @param handlerClass
     *            the handler class
     *
     * @return the method
     */
    @Nullable
    private static Method findNonPrivateHandlerMethod(@NonNull Class<?> handlerClass) {
        Method[] declaredMethods = handlerClass.getDeclaredMethods();
        Method found = null;

        for (Method declaredMethod : declaredMethods) {
            int methodModifiers = declaredMethod.getModifiers();

            if (!isPrivate(methodModifiers) && !isStatic(methodModifiers)) {
                if (found != null) {
                    String methodType = Delegate.class.isAssignableFrom(handlerClass) ? "delegate"
                            : "invocation handler";
                    throw new IllegalArgumentException("More than one candidate " + methodType + " method found: "
                            + methodSignature(found) + ", " + methodSignature(declaredMethod));
                }

                found = declaredMethod;
            }
        }

        return found;
    }

    /**
     * Method signature.
     *
     * @param method
     *            the method
     *
     * @return the string
     */
    @NonNull
    private static String methodSignature(@NonNull Method method) {
        String signature = JAVA_LANG.matcher(method.toGenericString()).replaceAll("");
        int p = signature.lastIndexOf('(');
        int q = signature.lastIndexOf('.', p);

        return signature.substring(q + 1);
    }
}
