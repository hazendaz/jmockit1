/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static mockit.internal.reflection.ParameterReflection.NO_PARAMETERS;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * The Class AnnotationReflection.
 */
public final class AnnotationReflection {
    /**
     * Instantiates a new annotation reflection.
     */
    private AnnotationReflection() {
    }

    /**
     * Read annotation attribute.
     *
     * @param annotationInstance
     *            the annotation instance
     * @param attributeName
     *            the attribute name
     *
     * @return the string
     */
    @NonNull
    public static String readAnnotationAttribute(@NonNull Object annotationInstance, @NonNull String attributeName) {
        try {
            return readAttribute(annotationInstance, attributeName);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Read annotation attribute if available.
     *
     * @param annotationInstance
     *            the annotation instance
     * @param attributeName
     *            the attribute name
     *
     * @return the string
     */
    @Nullable
    public static String readAnnotationAttributeIfAvailable(@NonNull Object annotationInstance,
            @NonNull String attributeName) {
        try {
            return readAttribute(annotationInstance, attributeName);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * Read attribute.
     *
     * @param annotationInstance
     *            the annotation instance
     * @param attributeName
     *            the attribute name
     *
     * @return the string
     *
     * @throws NoSuchMethodException
     *             the no such method exception
     */
    @NonNull
    private static String readAttribute(@NonNull Object annotationInstance, @NonNull String attributeName)
            throws NoSuchMethodException {
        try {
            Method publicMethod = annotationInstance.getClass().getMethod(attributeName, NO_PARAMETERS);
            return (String) publicMethod.invoke(annotationInstance);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e instanceof InvocationTargetException ? e.getCause() : e);
        }
    }
}
