/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;

/**
 * Provides type, name, and value(s) for an injection point, which is either a field to be injected or a parameter in
 * the chosen constructor of a tested class.
 */
public abstract class InjectionProvider {
    /** The null. */
    public static final Object NULL = Void.class;

    /** The declared type. */
    @NonNull
    protected final Type declaredType;
    /** The name. */
    @NonNull
    protected final String name;
    /** The parent. */
    @Nullable
    public InjectionProvider parent;

    /**
     * Instantiates a new injection provider.
     *
     * @param declaredType
     *            the declared type
     * @param name
     *            the name
     */
    protected InjectionProvider(@NonNull Type declaredType, @NonNull String name) {
        this.declaredType = declaredType;
        this.name = name;
    }

    /**
     * Gets the declared type.
     *
     * @return the declared type
     */
    @NonNull
    public final Type getDeclaredType() {
        return declaredType;
    }

    /**
     * Gets the class of declared type.
     *
     * @return the class of declared type
     */
    @NonNull
    public abstract Class<?> getClassOfDeclaredType();

    /**
     * Gets the name.
     *
     * @return the name
     */
    @NonNull
    public final String getName() {
        return name;
    }

    /**
     * Gets the annotations.
     *
     * @return the annotations
     */
    @NonNull
    public Annotation[] getAnnotations() {
        throw new UnsupportedOperationException("No annotations");
    }

    /**
     * Get value.
     *
     * @param owner
     *            the owner
     *
     * @return the object
     */
    @Nullable
    public Object getValue(@Nullable Object owner) {
        return null;
    }

    /**
     * Checks if is required.
     *
     * @return true, if successful
     */
    public boolean isRequired() {
        return false;
    }

    /**
     * Has annotation.
     *
     * @param annotationOfInterest
     *            the annotation of interest
     *
     * @return true, if successful
     */
    public boolean hasAnnotation(@NonNull Class<? extends Annotation> annotationOfInterest) {
        for (Annotation annotation : getAnnotations()) {
            if (annotationOfInterest.isInstance(annotation)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public String toString() {
        Class<?> type = getClassOfDeclaredType();
        StringBuilder description = new StringBuilder().append('"').append(type.getSimpleName()).append(' ')
                .append(name).append('"');

        if (parent != null) {
            description.append("\r\n  when initializing ").append(parent);
        }

        return description.toString();
    }
}
