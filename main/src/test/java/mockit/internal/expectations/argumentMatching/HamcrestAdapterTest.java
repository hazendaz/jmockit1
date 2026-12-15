/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hamcrest.core.Is;
import org.hamcrest.core.IsEqual;
import org.hamcrest.core.IsNot;
import org.hamcrest.core.IsSame;
import org.junit.jupiter.api.Test;

/**
 * The Class HamcrestAdapterTest.
 */
final class HamcrestAdapterTest {

    /**
     * Instantiates a new hamcrest adapter test.
     */
    HamcrestAdapterTest() {
    }

    /**
     * Matches returns true when matcher matches.
     */
    @Test
    void matchesReturnsTrueWhenMatcherMatches() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsEqual.equalTo("hello"));
        assertTrue(adapter.matches("hello"));
    }

    /**
     * Matches returns false when matcher does not match.
     */
    @Test
    void matchesReturnsFalseWhenMatcherDoesNotMatch() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsEqual.equalTo("hello"));
        assertFalse(adapter.matches("world"));
    }

    /**
     * Same returns true for same matcher.
     */
    @Test
    void sameReturnsTrueForSameMatcher() {
        org.hamcrest.Matcher<String> matcher = IsEqual.equalTo("hello");
        HamcrestAdapter adapter1 = new HamcrestAdapter(matcher);
        HamcrestAdapter adapter2 = new HamcrestAdapter(matcher);
        assertTrue(adapter1.same(adapter2));
    }

    /**
     * Same returns false for different matcher.
     */
    @Test
    void sameReturnsFalseForDifferentMatcher() {
        HamcrestAdapter adapter1 = new HamcrestAdapter(IsEqual.equalTo("hello"));
        HamcrestAdapter adapter2 = new HamcrestAdapter(IsEqual.equalTo("hello"));
        assertFalse(adapter1.same(adapter2));
    }

    /**
     * Write mismatch phrase appends matcher description.
     */
    @Test
    void writeMismatchPhraseAppendsMatcherDescription() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsEqual.equalTo("hello"));
        ArgumentMismatch mismatch = new ArgumentMismatch();
        adapter.writeMismatchPhrase(mismatch);
        String result = mismatch.toString();
        assertNotNull(result);
        assertTrue(result.contains("hello"));
    }

    /**
     * Write mismatch phrase with not matcher.
     */
    @Test
    void writeMismatchPhraseWithNotMatcher() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsNot.not("hello"));
        ArgumentMismatch mismatch = new ArgumentMismatch();
        adapter.writeMismatchPhrase(mismatch);
        String result = mismatch.toString();
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    /**
     * Gets the inner value from is equal matcher.
     */
    @Test
    void getInnerValueFromIsEqualMatcher() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsEqual.equalTo("hello"));
        Object innerValue = adapter.getInnerValue();
        assertEquals("hello", innerValue);
    }

    /**
     * Gets the inner value from is same matcher.
     */
    @Test
    void getInnerValueFromIsSameMatcher() {
        String target = "hello";
        HamcrestAdapter adapter = new HamcrestAdapter(IsSame.sameInstance(target));
        Object innerValue = adapter.getInnerValue();
        assertEquals(target, innerValue);
    }

    /**
     * Gets the inner value from is wrapper extracts inner value.
     */
    @Test
    void getInnerValueFromIsWrapperExtractsInnerValue() {
        HamcrestAdapter adapter = new HamcrestAdapter(Is.is("hello"));
        Object innerValue = adapter.getInnerValue();
        assertEquals("hello", innerValue);
    }

    /**
     * Gets the inner value from is not wrapper unwraps inner matcher.
     */
    @Test
    void getInnerValueFromIsNotWrapperUnwrapsInnerMatcher() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsNot.not("hello"));
        Object innerValue = adapter.getInnerValue();
        assertEquals("hello", innerValue);
    }

    /**
     * Gets the inner value from nested is wrappers extracts inner value.
     */
    @Test
    void getInnerValueFromNestedIsWrappersExtractsInnerValue() {
        HamcrestAdapter adapter = new HamcrestAdapter(Is.is(Is.is("hello")));
        Object innerValue = adapter.getInnerValue();
        assertEquals("hello", innerValue);
    }

    /**
     * Matches null argument.
     */
    @Test
    void matchesNullArgument() {
        HamcrestAdapter adapter = new HamcrestAdapter(IsEqual.equalTo(null));
        assertTrue(adapter.matches(null));
    }
}
