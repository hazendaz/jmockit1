/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The Class ClassMatcher.
 */
public final class ClassMatcher implements ArgumentMatcher<ClassMatcher> {
    /** The primitive matchers. */
    private static final Map<Class<?>, ClassMatcher> PRIMITIVE_MATCHERS;
    static {
        PRIMITIVE_MATCHERS = new IdentityHashMap<>(16);

        PRIMITIVE_MATCHERS.put(Boolean.class, new ClassMatcher(Boolean.class));
        PRIMITIVE_MATCHERS.put(Character.class, new ClassMatcher(Character.class));
        PRIMITIVE_MATCHERS.put(Byte.class, new ClassMatcher(Byte.class));
        PRIMITIVE_MATCHERS.put(Short.class, new ClassMatcher(Short.class));
        PRIMITIVE_MATCHERS.put(Integer.class, new ClassMatcher(Integer.class));
        PRIMITIVE_MATCHERS.put(Float.class, new ClassMatcher(Float.class));
        PRIMITIVE_MATCHERS.put(Long.class, new ClassMatcher(Long.class));
        PRIMITIVE_MATCHERS.put(Double.class, new ClassMatcher(Double.class));

        PRIMITIVE_MATCHERS.put(boolean.class, new ClassMatcher(boolean.class, Boolean.class));
        PRIMITIVE_MATCHERS.put(char.class, new ClassMatcher(char.class, Character.class));
        PRIMITIVE_MATCHERS.put(byte.class, new ClassMatcher(byte.class, Byte.class));
        PRIMITIVE_MATCHERS.put(short.class, new ClassMatcher(short.class, Short.class));
        PRIMITIVE_MATCHERS.put(int.class, new ClassMatcher(int.class, Integer.class));
        PRIMITIVE_MATCHERS.put(float.class, new ClassMatcher(float.class, Float.class));
        PRIMITIVE_MATCHERS.put(long.class, new ClassMatcher(long.class, Long.class));
        PRIMITIVE_MATCHERS.put(double.class, new ClassMatcher(double.class, Double.class));
    }

    /**
     * Create.
     *
     * @param expectedClass
     *            the expected class
     *
     * @return the class matcher
     */
    @NonNull
    public static ClassMatcher create(@NonNull Class<?> expectedClass) {
        ClassMatcher matcher = PRIMITIVE_MATCHERS.get(expectedClass);

        if (matcher == null) {
            matcher = new ClassMatcher(expectedClass);
        }

        return matcher;
    }

    /** The name of expected class. */
    @NonNull
    private final String nameOfExpectedClass;
    /** The matchable class. */
    @NonNull
    private final Class<?> matchableClass;

    /**
     * Instantiates a new class matcher.
     *
     * @param expectedClass
     *            the expected class
     */
    private ClassMatcher(@NonNull Class<?> expectedClass) {
        nameOfExpectedClass = expectedClass.getName();
        matchableClass = expectedClass;
    }

    /**
     * Instantiates a new class matcher.
     *
     * @param primitiveClass
     *            the primitive class
     * @param primitiveWrapperClass
     *            the primitive wrapper class
     */
    private ClassMatcher(@NonNull Class<?> primitiveClass, @NonNull Class<?> primitiveWrapperClass) {
        nameOfExpectedClass = primitiveClass.getName();
        matchableClass = primitiveWrapperClass;
    }

    @Override
    public boolean same(@NonNull ClassMatcher other) {
        return matchableClass == other.matchableClass;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return matchableClass.isInstance(argValue);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("an instance of ").append(nameOfExpectedClass);
    }
}
