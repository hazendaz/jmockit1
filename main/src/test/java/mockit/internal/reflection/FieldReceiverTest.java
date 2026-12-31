/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.Injectable;
import mockit.Tested;

import org.junit.jupiter.api.Test;

/**
 * The Class FieldReceiverTest.
 */
class FieldReceiverTest {
    /** The value. */
    private int value = 1;

    /**
     * The Class Values.
     */
    static class Values {
        /** The fixed. */
        final Integer fixed = 12;
        /** The writable. */
        final Integer writable = 34;

        /**
         * Instantiates a new values.
         */
        Values() {
        }
    }

    /** The values. */
    @Tested
    final Values values = new Values();

    /** The fixed. */
    @Tested
    final Integer fixed = null;

    /** The writable. */
    @Tested
    Integer writable;

    /**
     * Instantiates a new field receiver test.
     */
    FieldReceiverTest() {
    }

    /**
     * Reuses values only for writable tested fields.
     */
    @Test
    void reusesValuesOnlyForWritableTestedFields() {
        assertSame(values.writable, writable);
        assertNull(fixed);
    }

    /**
     * The Class Inner.
     */
    class Inner {
        /**
         * The Class Nested.
         */
        class Nested {
            /**
             * Instantiates a new nested.
             */
            Nested() {
            }

            /**
             * Read.
             *
             * @return the int
             */
            int read() {
                return value;
            }
        }

        /**
         * Instantiates a new inner.
         */
        Inner() {
        }
    }

    /**
     * The Class Unrelated.
     */
    static class Unrelated {
        /** The this 0. */
        final FieldReceiverTest this$0 = new FieldReceiverTest();

        /**
         * Instantiates a new unrelated.
         */
        Unrelated() {
        }
    }

    /**
     * Follows enclosing instances for reads and writes.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void followsEnclosingInstancesForReadsAndWrites() throws Exception {
        var field = FieldReceiverTest.class.getDeclaredField("value");
        var nested = new Inner().new Nested();
        assertEquals(1, (int) FieldReflection.getFieldValue(field, nested));
        FieldReflection.setFieldValue(field, nested, 2);
        assertEquals(2, nested.read());
    }

    /**
     * Never treats a user field as an enclosing instance.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void neverTreatsAUserFieldAsAnEnclosingInstance() throws Exception {
        var field = FieldReceiverTest.class.getDeclaredField("value");
        var target = new Unrelated();
        var failure = assertThrows(IllegalArgumentException.class,
                () -> FieldReflection.setFieldValue(field, target, 3));
        assertTrue(failure.getMessage().contains(Unrelated.class.getName()));
        assertTrue(failure.getMessage().contains("value"));
        assertEquals(1, target.this$0.value);
    }

    /**
     * The Class Dependency.
     */
    static class Dependency {

        /**
         * Instantiates a new dependency.
         */
        Dependency() {
        }
    }

    /**
     * The Class Subject.
     */
    static class Subject {
        /** The dependency. */
        final Dependency dependency;
        /** The original. */
        final Dependency original = new Dependency();
        /** The mutable. */
        Dependency mutable;

        /**
         * Instantiates a new subject.
         *
         * @param dependency
         *            the dependency
         */
        Subject(Dependency dependency) {
            this.dependency = dependency;
        }
    }

    /**
     * Supplies final dependencies through the constructor.
     *
     * @param dependency
     *            the dependency
     * @param mutable
     *            the mutable
     * @param subject
     *            the subject
     */
    @Test
    void suppliesFinalDependenciesThroughTheConstructor(@Injectable Dependency dependency,
            @Injectable Dependency mutable, @Tested Subject subject) {
        assertSame(dependency, subject.dependency);
        assertSame(mutable, subject.mutable);
        assertNotSame(dependency, subject.original);
        assertNotSame(mutable, subject.original);
    }
}
