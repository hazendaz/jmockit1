/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class AlwaysTrueMatcher.
 */
public final class AlwaysTrueMatcher implements ArgumentMatcher<AlwaysTrueMatcher> {
    /** The any string. */
    public static final ArgumentMatcher<?> ANY_STRING = new AlwaysTrueMatcher(String.class, "String");
    /** The any boolean. */
    public static final ArgumentMatcher<?> ANY_BOOLEAN = new AlwaysTrueMatcher(Boolean.class, "boolean");
    /** The any char. */
    public static final ArgumentMatcher<?> ANY_CHAR = new AlwaysTrueMatcher(Character.class, "char");
    /** The any byte. */
    public static final ArgumentMatcher<?> ANY_BYTE = new AlwaysTrueMatcher(Byte.class, "byte");
    /** The any short. */
    public static final ArgumentMatcher<?> ANY_SHORT = new AlwaysTrueMatcher(Short.class, "short");
    /** The any int. */
    public static final ArgumentMatcher<?> ANY_INT = new AlwaysTrueMatcher(Integer.class, "int");
    /** The any float. */
    public static final ArgumentMatcher<?> ANY_FLOAT = new AlwaysTrueMatcher(Float.class, "float");
    /** The any long. */
    public static final ArgumentMatcher<?> ANY_LONG = new AlwaysTrueMatcher(Long.class, "long");
    /** The any double. */
    public static final ArgumentMatcher<?> ANY_DOUBLE = new AlwaysTrueMatcher(Double.class, "double");
    /** The any value. */
    public static final ArgumentMatcher<?> ANY_VALUE = new AlwaysTrueMatcher(Object.class, null);

    /** The expected type. */
    @NonNull
    private final Class<?> expectedType;
    /** The type name. */
    @Nullable
    private final String typeName;

    /**
     * Instantiates a new always true matcher.
     *
     * @param expectedType
     *            the expected type
     * @param typeName
     *            the type name
     */
    private AlwaysTrueMatcher(@NonNull Class<?> expectedType, @Nullable String typeName) {
        this.expectedType = expectedType;
        this.typeName = typeName;
    }

    @Override
    public boolean same(@NonNull AlwaysTrueMatcher other) {
        return expectedType == other.expectedType;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        return argValue == null || expectedType.isInstance(argValue);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        String parameterTypeName = typeName != null ? typeName : argumentMismatch.getParameterType();
        argumentMismatch.append("any ").append(parameterTypeName);
    }
}
