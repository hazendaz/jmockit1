/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Type;

import mockit.asm.types.JavaType;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class TestMethod.
 */
public final class TestMethod {
    /** The test class. */
    @NonNull
    public final Class<?> testClass;
    /** The test class desc. */
    @NonNull
    public final String testClassDesc;
    /** The test method desc. */
    @NonNull
    public final String testMethodDesc;
    /** The parameter types. */
    private final Type @NonNull [] parameterTypes;
    /** The parameter classes. */
    private final Class<?> @NonNull [] parameterClasses;
    /** The parameter annotations. */
    private final Annotation @NonNull [][] parameterAnnotations;
    /** The parameter values. */
    private final Object @NonNull [] parameterValues;

    /**
     * Instantiates a new test method.
     *
     * @param testMethod
     *            the test method
     * @param parameterValues
     *            the parameter values
     */
    public TestMethod(@NonNull Method testMethod, Object @NonNull [] parameterValues) {
        testClass = testMethod.getDeclaringClass();
        testClassDesc = JavaType.getInternalName(testClass);
        testMethodDesc = testMethod.getName() + JavaType.getMethodDescriptor(testMethod);
        parameterTypes = testMethod.getGenericParameterTypes();
        parameterClasses = testMethod.getParameterTypes();
        parameterAnnotations = testMethod.getParameterAnnotations();
        this.parameterValues = parameterValues;
    }

    /**
     * Gets the parameter count.
     *
     * @return the parameter count
     */
    @NonNegative
    public int getParameterCount() {
        return parameterTypes.length;
    }

    /**
     * Get parameter type.
     *
     * @param index
     *            the index
     *
     * @return the type
     */
    @NonNull
    public Type getParameterType(@NonNegative int index) {
        return parameterTypes[index];
    }

    /**
     * Get parameter class.
     *
     * @param index
     *            the index
     *
     * @return the class
     */
    @NonNull
    public Class<?> getParameterClass(@NonNegative int index) {
        return parameterClasses[index];
    }

    /**
     * Get parameter annotations.
     *
     * @param index
     *            the index
     *
     * @return the annotation[]
     */
    public Annotation @NonNull [] getParameterAnnotations(@NonNegative int index) {
        return parameterAnnotations[index];
    }

    /**
     * Get parameter value.
     *
     * @param index
     *            the index
     *
     * @return the object
     */
    @Nullable
    public Object getParameterValue(@NonNegative int index) {
        return parameterValues[index];
    }

    /**
     * Set parameter value.
     *
     * @param index
     *            the index
     * @param value
     *            the value
     */
    public void setParameterValue(@NonNegative int index, @Nullable Object value) {
        if (value != null) {
            parameterValues[index] = value;
        }
    }
}
