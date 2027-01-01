/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import mockit.integration.junit5.JMockitExtension;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class NaturalOrderingTest.
 */
@ExtendWith(JMockitExtension.class)
class NaturalOrderingTest {

    /**
     * Instantiates a new natural ordering test.
     */
    NaturalOrderingTest() {
    }

    /**
     * Verify standard comparable behavior in mocked class.
     *
     * @param a
     *            the a
     * @param b
     *            the b
     */
    @SuppressWarnings("SelfComparison")
    @Test
    void verifyStandardComparableBehaviorInMockedClass(@Mocked Instant a, @Mocked Instant b) {
        // noinspection EqualsWithItself
        assertEquals(0, a.compareTo(a));
        // noinspection EqualsWithItself
        assertEquals(0, b.compareTo(b));

        int aXb = a.compareTo(b);
        assertTrue(aXb != 0);

        int bXa = b.compareTo(a);
        assertTrue(bXa != 0);

        assertEquals(aXb, -bXa);
    }

    /**
     * The Class ComparableClass.
     */
    @SuppressWarnings({ "ComparableImplementedButEqualsNotOverridden", "ComparableType" })
    static final class ComparableClass implements Comparable<String> {

        /** The value. */
        final String value;

        /**
         * Instantiates a new comparable class.
         *
         * @param value
         *            the value
         */
        ComparableClass(String value) {
            this.value = value;
        }

        @Override
        public int compareTo(@NonNull String s) {
            return value.compareTo(s);
        }
    }

    /**
     * Mock override of compare to method.
     *
     * @param a
     *            the a
     * @param b
     *            the b
     */
    @Test
    void mockOverrideOfCompareToMethod(@Mocked final ComparableClass a, @Mocked final ComparableClass b) {
        new Expectations() {
            {
                a.compareTo(null);
                result = 5;
                a.compareTo(anyString);
                result = 123;
            }
        };

        new Expectations() {
            {
                b.compareTo("test");
                result = -50;
            }
        };

        assertEquals(5, a.compareTo(null));
        assertEquals(123, a.compareTo("test"));
        assertEquals(-50, b.compareTo("test"));
    }

    /**
     * Mock override of compare to method in JRE class.
     *
     * @param a
     *            the a
     * @param b
     *            the b
     */
    @SuppressWarnings("ReturnValueIgnored")
    @Test
    void mockOverrideOfCompareToMethodInJREClass(@Mocked final Instant a, @Mocked final Instant b) {
        new Expectations() {
            {
                a.compareTo(b);
                result = 5;
            }
        };

        assertEquals(5, a.compareTo(b));
        assertTrue(b.compareTo(a) != 0);

        new Verifications() {
            {
                a.compareTo((Instant) any);
                b.compareTo(a);
            }
        };
    }
}
