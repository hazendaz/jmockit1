/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Member;
import java.lang.reflect.Method;

import mockit.internal.util.ClassLoad;
import mockit.internal.util.TypeDescriptor;

/**
 * The Class RealMethodOrConstructor.
 */
public final class RealMethodOrConstructor {
    /** The member. */
    @NonNull
    public final Member member;

    /**
     * Instantiates a new real method or constructor.
     *
     * @param className
     *            the class name
     * @param memberNameAndDesc
     *            the member name and desc
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    public RealMethodOrConstructor(@NonNull String className, @NonNull String memberNameAndDesc)
            throws NoSuchMethodException {
        this(ClassLoad.loadFromLoader(RealMethodOrConstructor.class.getClassLoader(), className), memberNameAndDesc);
    }

    /**
     * Instantiates a new real method or constructor.
     *
     * @param realClass
     *            the real class
     * @param memberNameAndDesc
     *            the member name and desc
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    public RealMethodOrConstructor(@NonNull Class<?> realClass, @NonNull String memberNameAndDesc)
            throws NoSuchMethodException {
        int p = memberNameAndDesc.indexOf('(');
        String memberDesc = memberNameAndDesc.substring(p);

        if (memberNameAndDesc.charAt(0) == '<') {
            member = findConstructor(realClass, memberDesc);
        } else {
            String methodName = memberNameAndDesc.substring(0, p);
            member = findMethod(realClass, methodName, memberDesc);
        }
    }

    /**
     * Instantiates a new real method or constructor.
     *
     * @param realClass
     *            the real class
     * @param memberName
     *            the member name
     * @param memberDesc
     *            the member desc
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    public RealMethodOrConstructor(@NonNull Class<?> realClass, @NonNull String memberName, @NonNull String memberDesc)
            throws NoSuchMethodException {
        if (memberName.charAt(0) == '<') {
            member = findConstructor(realClass, memberDesc);
        } else {
            member = findMethod(realClass, memberName, memberDesc);
        }
    }

    /**
     * Find constructor.
     *
     * @param realClass
     *            the real class
     * @param constructorDesc
     *            the constructor desc
     *
     * @return the constructor
     */
    @NonNull
    private static Constructor<?> findConstructor(@NonNull Class<?> realClass, @NonNull String constructorDesc) {
        Class<?>[] parameterTypes = TypeDescriptor.getParameterTypes(constructorDesc);
        return ConstructorReflection.findSpecifiedConstructor(realClass, parameterTypes);
    }

    /**
     * Find method.
     *
     * @param realClass
     *            the real class
     * @param methodName
     *            the method name
     * @param methodDesc
     *            the method desc
     *
     * @return the method
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @NonNull
    private static Method findMethod(@NonNull Class<?> realClass, @NonNull String methodName,
            @NonNull String methodDesc) throws NoSuchMethodException {
        Class<?>[] parameterTypes = TypeDescriptor.getParameterTypes(methodDesc);
        Class<?> ownerClass = realClass;

        while (true) {
            try {
                Method method = ownerClass.getDeclaredMethod(methodName, parameterTypes);

                if (method.isBridge()) {
                    ownerClass = ownerClass.getSuperclass();
                    continue;
                }

                return method;
            } catch (NoSuchMethodException e) {
                Method interfaceMethod = findInterfaceMethod(ownerClass, methodName, parameterTypes);

                if (interfaceMethod != null) {
                    return interfaceMethod;
                }

                ownerClass = ownerClass.getSuperclass();

                if (ownerClass == null || ownerClass == Object.class) {
                    throw e;
                }
            }
        }
    }

    /**
     * Find interface method.
     *
     * @param aType
     *            the a type
     * @param methodName
     *            the method name
     * @param parameterTypes
     *            the parameter types
     *
     * @return the method
     */
    @Nullable
    private static Method findInterfaceMethod(@NonNull Class<?> aType, @NonNull String methodName,
            @NonNull Class<?>[] parameterTypes) {
        for (Class<?> anInterface : aType.getInterfaces()) {
            try {
                return anInterface.getMethod(methodName, parameterTypes);
            } catch (NoSuchMethodException ignore) {
            }
        }

        return null;
    }

    /**
     * Gets the member.
     *
     * @param <M>
     *            the m
     *
     * @return the member
     */
    @NonNull
    public <M extends Member> M getMember() {
        // noinspection unchecked
        return (M) member;
    }
}
