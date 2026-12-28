/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The Class InjectionPointIdentityTest.
 */
final class InjectionPointIdentityTest {
    /** The strings. */
    List<String> strings;
    /** The numbers. */
    List<Integer> numbers;

    /**
     * Instantiates a new injection point identity test.
     */
    InjectionPointIdentityTest() {
    }

    /**
     * Exact keys are symmetric and normalize terminal separators.
     */
    @Test
    void exactKeysAreSymmetricAndNormalizeTerminalSeparators() {
        InjectionPoint unnamed = new InjectionPoint(String.class);
        InjectionPoint named = new InjectionPoint(String.class, "a-");
        assertNotEquals(unnamed, named);
        assertNotEquals(named, unnamed);
        assertFalse(named.equals(null));
        assertFalse(named.equals("a"));
        InjectionPoint normalized = new InjectionPoint(String.class, "a");
        assertEquals(normalized, named);
        assertEquals(normalized.hashCode(), named.hashCode());
        assertEquals("AB", InjectionPoint.convertToLegalJavaIdentifierIfNeeded(".a--b.-"));
        assertEquals("", InjectionPoint.convertToLegalJavaIdentifierIfNeeded("-."));
        assertEquals(named, new InjectionPoint(String.class, "ignored", "a."));
    }

    /**
     * Wildcard lookup requires one best candidate in either order.
     */
    @Test
    void wildcardLookupRequiresOneBestCandidateInEitherOrder() {
        for (boolean reverse : new boolean[] { true, false }) {
            InjectionState state = new InjectionState();
            InjectionPoint a = new InjectionPoint(String.class, "a");
            InjectionPoint b = new InjectionPoint(String.class, "b");
            InjectionPoint unnamed = new InjectionPoint(String.class);
            state.saveInstantiatedDependency(reverse ? b : a, reverse ? "B" : "A");
            assertSame(reverse ? "B" : "A", state.getInstantiatedDependency(null, unnamed));
            state.saveInstantiatedDependency(reverse ? a : b, reverse ? "A" : "B");
            assertNull(state.getInstantiatedDependency(null, unnamed));
            assertSame("A", state.getInstantiatedDependency(null, new InjectionPoint(String.class, "a", true)));
            assertNull(state.getInstantiatedDependency(null, new InjectionPoint(String.class, "c", true)));
            state.saveInstantiatedDependency(unnamed, "default");
            assertSame("default", state.getInstantiatedDependency(null, unnamed));
            assertSame("B", state.getInstantiatedDependency(null, b));
        }
    }

    /**
     * Matching names never override incompatible generic types.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void matchingNamesNeverOverrideIncompatibleGenericTypes() throws Exception {
        InjectionState state = new InjectionState();
        InjectionPoint a = new InjectionPoint(getClass().getDeclaredField("strings").getGenericType(), "list");
        InjectionPoint b = new InjectionPoint(getClass().getDeclaredField("numbers").getGenericType(), "list");
        state.saveInstantiatedDependency(a, List.of("text"));
        assertNull(state.getInstantiatedDependency(null, b));
    }
}
