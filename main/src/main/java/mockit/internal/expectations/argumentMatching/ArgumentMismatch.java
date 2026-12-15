/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Array;
import java.lang.reflect.Method;

import mockit.internal.util.ObjectMethods;

/**
 * The Class ArgumentMismatch.
 */
public final class ArgumentMismatch {
    /** The out. */
    @NonNull
    private final StringBuilder out = new StringBuilder(50);
    /** The parameter type. */
    @Nullable
    private String parameterType;

    /**
     * Instantiates a new argument mismatch.
     */
    public ArgumentMismatch() {
    }

    /**
     * Gets the parameter type.
     *
     * @return the parameter type
     */
    @Nullable
    public String getParameterType() {
        return parameterType;
    }

    @Override
    public String toString() {
        return out.toString();
    }

    /**
     * Append.
     *
     * @param c
     *            the c
     *
     * @return the argument mismatch
     */
    @NonNull
    public ArgumentMismatch append(char c) {
        out.append(c);
        return this;
    }

    /**
     * Append.
     *
     * @param i
     *            the i
     *
     * @return the argument mismatch
     */
    @NonNull
    public ArgumentMismatch append(int i) {
        out.append(i);
        return this;
    }

    /**
     * Append.
     *
     * @param d
     *            the d
     *
     * @return the argument mismatch
     */
    @NonNull
    public ArgumentMismatch append(double d) {
        out.append(d);
        return this;
    }

    /**
     * Append.
     *
     * @param str
     *            the str
     *
     * @return the argument mismatch
     */
    @NonNull
    public ArgumentMismatch append(@Nullable CharSequence str) {
        out.append(str);
        return this;
    }

    /**
     * Append formatted.
     *
     * @param parameterTypeName
     *            the parameter type name
     * @param argumentValue
     *            the argument value
     * @param matcher
     *            the matcher
     */
    public void appendFormatted(@Nullable String parameterTypeName, @Nullable Object argumentValue,
            @Nullable ArgumentMatcher<?> matcher) {
        if (matcher == null) {
            appendFormatted(argumentValue);
        } else {
            parameterType = parameterTypeName;
            matcher.writeMismatchPhrase(this);
        }
    }

    /**
     * Append formatted.
     *
     * @param value
     *            the value
     */
    @SuppressWarnings("OverlyComplexMethod")
    void appendFormatted(@Nullable Object value) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof CharSequence) {
            appendCharacters((CharSequence) value);
        } else if (value instanceof Character) {
            out.append('\'');
            appendEscapedOrPlainCharacter('\'', (Character) value);
            out.append('\'');
        } else if (value instanceof Byte) {
            out.append(value).append('b');
        } else if (value instanceof Short) {
            out.append(value).append('s');
        } else if (value instanceof Long) {
            out.append(value).append('L');
        } else if (value instanceof Float) {
            out.append(value).append('F');
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value.getClass().isArray()) {
            appendArray(value);
        } else if (value instanceof ArgumentMatcher) {
            ((ArgumentMatcher<?>) value).writeMismatchPhrase(this);
        } else {
            appendArbitraryArgument(value);
        }
    }

    /**
     * Append array.
     *
     * @param array
     *            the array
     */
    private void appendArray(@NonNull Object array) {
        out.append('[');
        String separator = "";

        for (int i = 0, n = Array.getLength(array); i < n; i++) {
            Object nextValue = Array.get(array, i);
            out.append(separator);
            appendFormatted(nextValue);
            separator = ", ";
        }

        out.append(']');
    }

    /**
     * Append characters.
     *
     * @param characters
     *            the characters
     */
    private void appendCharacters(@NonNull CharSequence characters) {
        out.append('"');

        for (int i = 0, n = characters.length(); i < n; i++) {
            char c = characters.charAt(i);
            appendEscapedOrPlainCharacter('"', c);
        }

        out.append('"');
    }

    /**
     * Append escaped or plain character.
     *
     * @param quoteCharacter
     *            the quote character
     * @param c
     *            the c
     */
    private void appendEscapedOrPlainCharacter(char quoteCharacter, char c) {
        if (c == quoteCharacter) {
            out.append('\\').append(c);
        } else {
            switch (c) {
                case '\t':
                    out.append("\\t");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                default:
                    out.append(c);
            }
        }
    }

    /**
     * Append arbitrary argument.
     *
     * @param value
     *            the value
     */
    private void appendArbitraryArgument(@NonNull Object value) {
        Class<?> valueClass = value.getClass();

        Method toStringMethod;
        try {
            toStringMethod = valueClass.getMethod("toString");
        } catch (NoSuchMethodException ignored) {
            return;
        }

        if (toStringMethod.getDeclaringClass() == Object.class) {
            out.append(value);
        } else {
            String valueAsString = value.toString();

            if (valueAsString != null && !valueAsString.isEmpty()) {
                appendCharacters(valueAsString);
            } else {
                out.append(ObjectMethods.objectIdentity(value));
            }
        }
    }

    /**
     * Append formatted.
     *
     * @param values
     *            the values
     */
    public void appendFormatted(@NonNull Object[] values) {
        String separator = "";

        for (Object value : values) {
            append(separator).appendFormatted(value);
            separator = ", ";
        }
    }
}
