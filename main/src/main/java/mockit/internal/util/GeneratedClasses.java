/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Proxy;

/**
 * The Class GeneratedClasses.
 */
public final class GeneratedClasses {
    /** The implclass prefix. */
    private static final String IMPLCLASS_PREFIX = "$Impl_";
    /** The subclass prefix. */
    private static final String SUBCLASS_PREFIX = "$Subclass_";

    /**
     * Instantiates a new generated classes.
     */
    private GeneratedClasses() {
    }

    /**
     * Get name for generated class.
     *
     * @param aClass
     *            the a class
     * @param suffix
     *            the suffix
     *
     * @return the string
     */
    @NonNull
    public static String getNameForGeneratedClass(@NonNull Class<?> aClass, @Nullable String suffix) {
        String prefix = aClass.isInterface() ? IMPLCLASS_PREFIX : SUBCLASS_PREFIX;
        StringBuilder name = new StringBuilder(60).append(prefix).append(aClass.getSimpleName());

        if (suffix != null) {
            name.append('_').append(suffix);
        }

        if (aClass.getClassLoader() != null) {
            Package targetPackage = aClass.getPackage();

            if (targetPackage != null && !targetPackage.isSealed() && !targetPackage.getName().isEmpty()) {
                name.insert(0, '.').insert(0, targetPackage.getName());
            }
        }

        return name.toString();
    }

    /**
     * Is generated implementation class.
     *
     * @param mockedType
     *            the mocked type
     *
     * @return true, if successful
     */
    public static boolean isGeneratedImplementationClass(@NonNull Class<?> mockedType) {
        return isGeneratedImplementationClassName(mockedType.getName());
    }

    /**
     * Is generated implementation class name.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    public static boolean isGeneratedImplementationClassName(@NonNull String className) {
        return className.contains(IMPLCLASS_PREFIX);
    }

    /**
     * Is generated subclass.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    private static boolean isGeneratedSubclass(@NonNull String className) {
        return className.contains(SUBCLASS_PREFIX);
    }

    /**
     * Is externally generated subclass.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    public static boolean isExternallyGeneratedSubclass(@NonNull String className) {
        int p = className.indexOf('$') + 1;

        // noinspection SimplifiableIfStatement
        if (p < 2 || p == className.length() || className.charAt(p) != '$') {
            return false;
        }

        return className.contains("_$$_javassist_") || className.contains("_$$_jvst") || className.contains("CGLIB$$");
    }

    /**
     * Is generated class.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    public static boolean isGeneratedClass(@NonNull String className) {
        return isGeneratedSubclass(className) || isGeneratedImplementationClassName(className);
    }

    /**
     * Get mocked class or interface type.
     *
     * @param aClass
     *            the a class
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getMockedClassOrInterfaceType(@NonNull Class<?> aClass) {
        if (Proxy.isProxyClass(aClass) || isGeneratedImplementationClass(aClass)) {
            // Assumes that a proxy class implements a single interface.
            return aClass.getInterfaces()[0];
        }

        if (isGeneratedSubclass(aClass.getName())) {
            return aClass.getSuperclass();
        }

        return aClass;
    }

    /**
     * Get mocked class.
     *
     * @param mock
     *            the mock
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getMockedClass(@NonNull Object mock) {
        return getMockedClassOrInterfaceType(mock.getClass());
    }
}
