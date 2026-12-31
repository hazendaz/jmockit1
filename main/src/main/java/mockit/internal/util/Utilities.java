/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.net.URI;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.List;

/**
 * Miscellaneous utility constants and methods.
 */
public final class Utilities {
    /** The no args. */
    @NonNull
    public static final Object[] NO_ARGS = {};
    /** The java8. */
    public static final boolean JAVA8;
    /** The hotspot vm. */
    public static final boolean HOTSPOT_VM;

    static {
        float javaVersion = Float.parseFloat(System.getProperty("java.specification.version"));
        JAVA8 = javaVersion >= 1.8F;
        String vmName = System.getProperty("java.vm.name");
        HOTSPOT_VM = vmName.contains("HotSpot") || vmName.contains("OpenJDK");
    }

    /**
     * Instantiates a new utilities.
     */
    private Utilities() {
    }

    /**
     * Ensure that member is accessible.
     *
     * @param classMember
     *            the class member
     */
    public static void ensureThatMemberIsAccessible(@NonNull AccessibleObject classMember) {
        if (!classMember.trySetAccessible()) {
            Class<?> owner = ((Member) classMember).getDeclaringClass();
            Module caller = Utilities.class.getModule();
            throw new InaccessibleObjectException(
                    "Cannot access " + classMember + " from " + caller + " (" + Utilities.class.getName() + "): "
                            + owner.getModule() + " does not open package " + owner.getPackageName() + " to " + caller);
        }
    }

    /**
     * Get annotated method.
     *
     * @param cls
     *            the cls
     * @param annotation
     *            the annotation
     *
     * @return the method
     */
    public static Method getAnnotatedMethod(Class<?> cls, Class<? extends Annotation> annotation) {
        for (Method method : cls.getMethods()) {
            if (method.getAnnotation(annotation) != null) {
                return method;
            }
        }
        return null;
    }

    /**
     * Get annotated declared method.
     *
     * @param cls
     *            the cls
     * @param annotation
     *            the annotation
     *
     * @return the method
     */
    public static Method getAnnotatedDeclaredMethod(Class<?> cls, Class<? extends Annotation> annotation) {
        for (Method method : cls.getDeclaredMethods()) {
            if (method.getAnnotation(annotation) != null) {
                return method;
            }
        }
        return null;
    }

    /**
     * Get class type.
     *
     * @param declaredType
     *            the declared type
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getClassType(@NonNull Type declaredType) {
        while (true) {
            if (declaredType instanceof Class<?>) {
                return (Class<?>) declaredType;
            }

            if (declaredType instanceof ParameterizedType) {
                return (Class<?>) ((ParameterizedType) declaredType).getRawType();
            }

            if (declaredType instanceof GenericArrayType) {
                declaredType = ((GenericArrayType) declaredType).getGenericComponentType();
                continue;
            }

            if (declaredType instanceof TypeVariable) {
                declaredType = ((TypeVariable<?>) declaredType).getBounds()[0];
                continue;
            }

            if (declaredType instanceof WildcardType) {
                declaredType = ((WildcardType) declaredType).getUpperBounds()[0];
                continue;
            }

            throw new IllegalArgumentException("Type of unexpected kind: " + declaredType);
        }
    }

    /**
     * Compare by identity without calling a potentially mocked equals method.
     *
     * @param first
     *            the first
     * @param second
     *            the second
     *
     * @return true, if successful
     */
    @SuppressWarnings("ReferenceEquality")
    public static boolean sameInstance(@Nullable Object first, @Nullable Object second) {
        return first == second;
    }

    /**
     * Contains reference.
     *
     * @param references
     *            the references
     * @param toBeFound
     *            the to be found
     *
     * @return true, if successful
     */
    public static boolean containsReference(@NonNull List<?> references, @Nullable Object toBeFound) {
        for (Object reference : references) {
            if (sameInstance(reference, toBeFound)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Get class file location path.
     *
     * @param aClass
     *            the a class
     *
     * @return the string
     */
    @NonNull
    public static String getClassFileLocationPath(@NonNull Class<?> aClass) {
        CodeSource codeSource = aClass.getProtectionDomain().getCodeSource();
        return getClassFileLocationPath(codeSource);
    }

    /**
     * Get class file location path.
     *
     * @param codeSource
     *            the code source
     *
     * @return the string
     */
    @NonNull
    public static String getClassFileLocationPath(@NonNull CodeSource codeSource) {
        return Path.of(URI.create(codeSource.getLocation().toString())).toString();
    }
}
