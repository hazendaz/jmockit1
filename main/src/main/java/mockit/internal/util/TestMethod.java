/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Type;

import mockit.asm.types.JavaType;

import org.checkerframework.checker.index.qual.NonNegative;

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
    @NonNull
    private final Type[] parameterTypes;
    /** The parameter classes. */
    @NonNull
    private final Class<?>[] parameterClasses;
    /** The parameter annotations. */
    @NonNull
    private final Annotation[][] parameterAnnotations;
    /** The parameter values. */
    @NonNull
    private final Object[] parameterValues;

    /**
     * Instantiates a new test method.
     *
     * @param testMethod
     *            the test method
     * @param parameterValues
     *            the parameter values
     */
    public TestMethod(@NonNull Method testMethod, @NonNull Object[] parameterValues) {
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
    @NonNull
    public Annotation[] getParameterAnnotations(@NonNegative int index) {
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
