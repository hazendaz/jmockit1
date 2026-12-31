/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.constructor;

import static mockit.internal.util.Utilities.getClassType;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;

import mockit.internal.injection.InjectionProvider;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ConstructorParameter.
 */
final class ConstructorParameter extends InjectionProvider {
    /** The class of declared type. */
    @NonNull
    private final Class<?> classOfDeclaredType;
    /** The annotations. */
    private final Annotation @NonNull [] annotations;
    /** The value. */
    @Nullable
    private final Object value;

    /**
     * Instantiates a new constructor parameter.
     *
     * @param declaredType
     *            the declared type
     * @param annotations
     *            the annotations
     * @param name
     *            the name
     * @param value
     *            the value
     */
    ConstructorParameter(@NonNull Type declaredType, Annotation @NonNull [] annotations, @NonNull String name,
            @Nullable Object value) {
        super(declaredType, name);
        classOfDeclaredType = getClassType(declaredType);
        this.annotations = annotations;
        this.value = value;
    }

    @NonNull
    @Override
    public Class<?> getClassOfDeclaredType() {
        return classOfDeclaredType;
    }

    @Override
    public Annotation @NonNull [] getAnnotations() {
        return annotations;
    }

    @Nullable
    @Override
    public Object getValue(@Nullable Object owner) {
        return value;
    }

    @Override
    public String toString() {
        return "parameter " + super.toString();
    }
}
