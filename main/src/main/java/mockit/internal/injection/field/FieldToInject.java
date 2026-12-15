/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.field;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;

import mockit.internal.injection.InjectionPoint;
import mockit.internal.injection.InjectionPoint.KindOfInjectionPoint;
import mockit.internal.injection.InjectionProvider;

/**
 * The Class FieldToInject.
 */
public final class FieldToInject extends InjectionProvider {
    /** The target field. */
    @NonNull
    private final Field targetField;
    /** The kind of injection point. */
    @NonNull
    private final KindOfInjectionPoint kindOfInjectionPoint;

    /**
     * Instantiates a new field to inject.
     *
     * @param targetField
     *            the target field
     */
    public FieldToInject(@NonNull Field targetField) {
        super(targetField.getGenericType(), targetField.getName());
        this.targetField = targetField;
        kindOfInjectionPoint = InjectionPoint.kindOfInjectionPoint(targetField);
    }

    @NonNull
    @Override
    public Class<?> getClassOfDeclaredType() {
        return targetField.getType();
    }

    @NonNull
    @Override
    public Annotation[] getAnnotations() {
        return targetField.getDeclaredAnnotations();
    }

    @Override
    public boolean isRequired() {
        return kindOfInjectionPoint == KindOfInjectionPoint.Required;
    }

    @Override
    public String toString() {
        return "field " + super.toString();
    }
}
