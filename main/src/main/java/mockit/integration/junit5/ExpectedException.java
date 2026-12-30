/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit5;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares an exception expected from a Jupiter test body or JMockit's end-of-test verification. The declared type also
 * matches subclasses. Completing normally without a match fails the test. An abort remains an abort. A matching failure
 * while JMockit prepares tested objects or test arguments before the body aborts the invocation and preserves the
 * original cause. This annotation does not handle exceptions thrown by user lifecycle methods.
 * <p>
 * Either message fragment satisfies this test.
 *
 * <pre>
 * &#64;Test
 * &#64;ExpectedException(value = IllegalArgumentException.class, expectedMessages = { "first", "second" })
 * void matchingBody() {
 *     throw new IllegalArgumentException("the second option");
 * }
 * </pre>
 *
 * For an exception from one specific call, use Jupiter's {@code assertThrows}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ExpectedException {

    /**
     * Specifies the type required from the test body or verification.
     *
     * @return the expected exception class
     */
    Class<? extends Throwable> value();

    /**
     * Specifies one or more expected message fragments or exact messages for the exception.
     * <p>
     * An empty array accepts any message, including {@code null}. Otherwise the message must be non-null and match at
     * least one alternative according to {@link #messageContains()}.
     *
     * @return array of expected message fragments or exact messages
     */
    String[] expectedMessages() default {};

    /**
     * If true, matches exception messages using {@code String.contains}; if false, uses {@code String.equals}.
     * <p>
     * Default is true for compatibility with JUnit 4's contains-style matching.
     *
     * @return true for contains matching; false for exact matching
     */
    boolean messageContains() default true;

}
