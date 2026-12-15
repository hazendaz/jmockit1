/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.types.JavaType;

/**
 * The Class MockingFilters.
 */
public final class MockingFilters {
    /**
     * Instantiates a new mocking filters.
     */
    private MockingFilters() {
    }

    /**
     * Validate as mockable.
     *
     * @param type
     *            the type
     */
    public static void validateAsMockable(@NonNull Class<?> type) {
        String typeDesc = JavaType.getInternalName(type);
        validateAsMockable(typeDesc);
    }

    /**
     * Validate as mockable.
     *
     * @param typeDesc
     *            the type desc
     */
    public static void validateAsMockable(@NonNull String typeDesc) {
        boolean unmockable = ("java/lang/String java/lang/StringBuffer java/lang/StringBuilder java/lang/AbstractStringBuilder "
                + "java/lang/Throwable java/lang/Object java/lang/Enum java/lang/System java/lang/ThreadLocal "
                + "java/lang/ClassLoader java/lang/Math java/lang/StrictMath java/time/Duration").contains(typeDesc)
                || "java/nio/file/Paths".equals(typeDesc) || typeDesc.startsWith("java/util/jar/");

        if (unmockable) {
            throw new IllegalArgumentException(typeDesc.replace('/', '.') + " is not mockable");
        }
    }

    /**
     * Is subclass of unmockable.
     *
     * @param aClass
     *            the a class
     *
     * @return true, if successful
     */
    public static boolean isSubclassOfUnmockable(@NonNull Class<?> aClass) {
        return Throwable.class.isAssignableFrom(aClass) || ClassLoader.class.isAssignableFrom(aClass)
                || ThreadLocal.class.isAssignableFrom(aClass) || Number.class.isAssignableFrom(aClass);
    }
}
