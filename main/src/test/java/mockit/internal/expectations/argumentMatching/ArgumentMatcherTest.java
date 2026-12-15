/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The Class ArgumentMatcherTest.
 */
final class ArgumentMatcherTest {

    /**
     * Instantiates a new argument matcher test.
     */
    ArgumentMatcherTest() {
    }

    /**
     * Nullity matcher instance not null.
     */
    @Test
    void nullityMatcherInstanceNotNull() {
        assertNotNull(NullityMatcher.INSTANCE);
    }

    /**
     * Nullity matcher matches null.
     */
    @Test
    void nullityMatcherMatchesNull() {
        assertTrue(NullityMatcher.INSTANCE.matches(null));
    }

    /**
     * Nullity matcher does not match non null.
     */
    @Test
    void nullityMatcherDoesNotMatchNonNull() {
        assertFalse(NullityMatcher.INSTANCE.matches("not null"));
    }

    /**
     * Nullity matcher writes mismatch phrase.
     */
    @Test
    void nullityMatcherWritesMismatchPhrase() {
        ArgumentMismatch mismatch = new ArgumentMismatch();
        ((NullityMatcher) NullityMatcher.INSTANCE).writeMismatchPhrase(mismatch);
        assertTrue(mismatch.toString().contains("null"));
    }

    /**
     * Non nullity matcher instance not null.
     */
    @Test
    void nonNullityMatcherInstanceNotNull() {
        assertNotNull(NonNullityMatcher.INSTANCE);
    }

    /**
     * Non nullity matcher matches non null.
     */
    @Test
    void nonNullityMatcherMatchesNonNull() {
        assertTrue(NonNullityMatcher.INSTANCE.matches("hello"));
    }

    /**
     * Non nullity matcher does not match null.
     */
    @Test
    void nonNullityMatcherDoesNotMatchNull() {
        assertFalse(NonNullityMatcher.INSTANCE.matches(null));
    }

    /**
     * Non nullity matcher writes mismatch phrase.
     */
    @Test
    void nonNullityMatcherWritesMismatchPhrase() {
        ArgumentMismatch mismatch = new ArgumentMismatch();
        ((NonNullityMatcher) NonNullityMatcher.INSTANCE).writeMismatchPhrase(mismatch);
        assertTrue(mismatch.toString().contains("not null"));
    }

    /**
     * Capture matcher captures value.
     */
    @Test
    void captureMatcherCapturesValue() {
        List<String> captured = new ArrayList<>();
        CaptureMatcher<String> matcher = new CaptureMatcher<>(captured);
        assertTrue(matcher.matches("test-value"));
        assertTrue(captured.contains("test-value"));
    }

    /**
     * Capture matcher with expected type captures.
     */
    @Test
    void captureMatcherWithExpectedTypeCaptures() {
        List<String> captured = new ArrayList<>();
        CaptureMatcher<String> matcher = new CaptureMatcher<>(captured);
        matcher.setExpectedType(String.class);
        assertTrue(matcher.matches("test-value"));
        assertTrue(captured.contains("test-value"));
    }

    /**
     * Capture matcher with expected type does not capture wrong type.
     */
    @Test
    void captureMatcherWithExpectedTypeDoesNotCaptureWrongType() {
        List<String> captured = new ArrayList<>();
        CaptureMatcher<String> matcher = new CaptureMatcher<>(captured);
        matcher.setExpectedType(String.class);
        // Integer doesn't match String type, but matches() still returns true
        assertTrue(matcher.matches(Integer.valueOf(42)));
        assertTrue(captured.isEmpty()); // Not captured because wrong type
    }

    /**
     * Capture matcher same returns false.
     */
    @Test
    void captureMatcherSameReturnsFalse() {
        List<String> captured1 = new ArrayList<>();
        List<String> captured2 = new ArrayList<>();
        CaptureMatcher<String> matcher1 = new CaptureMatcher<>(captured1);
        CaptureMatcher<String> matcher2 = new CaptureMatcher<>(captured2);
        assertFalse(matcher1.same(matcher2));
    }

    /**
     * String containment matcher matches containing string.
     */
    @Test
    void stringContainmentMatcherMatchesContainingString() {
        StringContainmentMatcher matcher = new StringContainmentMatcher("hello");
        assertTrue(matcher.matches("say hello world"));
    }

    /**
     * String containment matcher does not match non containing.
     */
    @Test
    void stringContainmentMatcherDoesNotMatchNonContaining() {
        StringContainmentMatcher matcher = new StringContainmentMatcher("hello");
        assertFalse(matcher.matches("goodbye"));
    }

    /**
     * String containment matcher writes mismatch phrase.
     */
    @Test
    void stringContainmentMatcherWritesMismatchPhrase() {
        StringContainmentMatcher matcher = new StringContainmentMatcher("hello");
        ArgumentMismatch mismatch = new ArgumentMismatch();
        matcher.writeMismatchPhrase(mismatch);
        assertTrue(mismatch.toString().contains("hello"));
    }

    /**
     * String suffix matcher matches suffix.
     */
    @Test
    void stringSuffixMatcherMatchesSuffix() {
        StringSuffixMatcher matcher = new StringSuffixMatcher("world");
        assertTrue(matcher.matches("hello world"));
    }

    /**
     * String suffix matcher does not match non suffix.
     */
    @Test
    void stringSuffixMatcherDoesNotMatchNonSuffix() {
        StringSuffixMatcher matcher = new StringSuffixMatcher("world");
        assertFalse(matcher.matches("world hello"));
    }

    /**
     * String suffix matcher writes mismatch phrase.
     */
    @Test
    void stringSuffixMatcherWritesMismatchPhrase() {
        StringSuffixMatcher matcher = new StringSuffixMatcher("world");
        ArgumentMismatch mismatch = new ArgumentMismatch();
        matcher.writeMismatchPhrase(mismatch);
        assertTrue(mismatch.toString().contains("world"));
    }
}
