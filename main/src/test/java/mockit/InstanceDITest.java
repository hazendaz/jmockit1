/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static java.util.Arrays.asList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class InstanceDITest.
 */
@ExtendWith(JMockitExtension.class)
class InstanceDITest {

    /**
     * The Class Collaborator.
     */
    static class Collaborator {

        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }
    }

    /**
     * The Class TestedClassWithInstanceInjectionPoints.
     */
    static final class TestedClassWithInstanceInjectionPoints {

        /** The names. */
        final Set<String> names;

        /** The collaborators. */
        @Inject
        Instance<Collaborator> collaborators;

        /**
         * Instantiates a new tested class with instance injection points.
         *
         * @param names
         *            the names
         */
        @Inject
        TestedClassWithInstanceInjectionPoints(Instance<String> names) {
            this.names = new HashSet<>();

            for (String name : names) {
                this.names.add(name);
            }
        }
    }

    /** The tested. */
    @Tested
    TestedClassWithInstanceInjectionPoints tested;

    /** The col 1. */
    @Injectable
    Collaborator col1;

    /** The col 2. */
    @Injectable
    Collaborator col2;

    /** The names. */
    @Injectable
    final Iterable<String> names = asList("Abc", "Test", "123");

    /**
     * Instantiates a new instance di test.
     */
    InstanceDITest() {
    }

    /**
     * Allow multiple injectables of same type to be obtained from instance injection point.
     */
    @Test
    void allowMultipleInjectablesOfSameTypeToBeObtainedFromInstanceInjectionPoint() {
        assertEquals(new HashSet<>(asList("Abc", "Test", "123")), tested.names);

        Instance<Collaborator> collaborators = tested.collaborators;
        assertTrue(collaborators.isAmbiguous());
        assertThrows(jakarta.enterprise.inject.AmbiguousResolutionException.class, collaborators::get);
        assertThrows(jakarta.enterprise.inject.AmbiguousResolutionException.class, collaborators::getHandle);
        assertEquals(asList(col1, col2),
                collaborators.handlesStream().map(Instance.Handle::get).collect(Collectors.toList()));
        assertFalse(collaborators.isUnsatisfied());

        List<Collaborator> collaboratorInstances = toList(collaborators);
        assertEquals(asList(col1, col2), collaboratorInstances);
    }

    /**
     * The Class Missing.
     */
    static class Missing {

        /**
         * Instantiates a new missing.
         */
        Missing() {
        }
    }

    /**
     * The Class JakartaTarget.
     */
    static class JakartaTarget {
        /** The missing. */
        final Instance<Missing> missing;

        /** The numbers. */
        @Inject
        Instance<Number> numbers;

        /**
         * Instantiates a new jakarta target.
         *
         * @param missing
         *            the missing
         */
        @Inject
        JakartaTarget(Instance<Missing> missing) {
            this.missing = missing;
        }
    }

    /**
     * The Class JavaxTarget.
     */
    static class JavaxTarget {
        /** The missing. */
        final javax.enterprise.inject.Instance<Missing> missing;

        /** The numbers. */
        @javax.inject.Inject
        javax.enterprise.inject.Instance<Number> numbers;

        /**
         * Instantiates a new javax target.
         *
         * @param missing
         *            the missing
         */
        @javax.inject.Inject
        JavaxTarget(javax.enterprise.inject.Instance<Missing> missing) {
            this.missing = missing;
        }
    }

    /** The numbers. */
    @Injectable
    final Iterable<Number> numbers = new LinkedHashSet<>(asList(42, 1.5));

    /**
     * Jakarta resolution and handles.
     *
     * @param target
     *            the target
     */
    @Test
    void jakartaResolutionAndHandles(@Tested JakartaTarget target) {
        Instance<Missing> empty = target.missing;
        assertTrue(empty.isUnsatisfied());
        assertFalse(empty.isAmbiguous());
        assertFalse(empty.isResolvable());
        assertThrows(jakarta.enterprise.inject.UnsatisfiedResolutionException.class, empty::get);
        assertThrows(jakarta.enterprise.inject.UnsatisfiedResolutionException.class, empty::getHandle);
        assertFalse(empty.handles().iterator().hasNext());

        Instance<Number> values = target.numbers;
        assertTrue(values.isAmbiguous());
        assertFalse(values.isResolvable());
        assertEquals(asList(42, 1.5), toList(values.select()));
        Instance<Integer> single = values.select(Integer.class);
        assertTrue(single.isResolvable());
        assertFalse(single.isUnsatisfied());
        assertFalse(single.isAmbiguous());
        assertEquals(42, single.get());
        assertEquals(1.5, values.select(new jakarta.enterprise.util.TypeLiteral<Double>() {
        }).get());
        assertTrue(values.select(Long.class).isUnsatisfied());
        try (Instance.Handle<Integer> handle = single.getHandle()) {
            assertSame(single.get(), handle.get());
            assertThrows(UnsupportedOperationException.class, handle::getBean);
        }
        assertEquals(42, single.get());
        assertThrows(UnsupportedOperationException.class,
                () -> values.select(jakarta.enterprise.inject.Any.Literal.INSTANCE));
    }

    /**
     * Javax resolution and selection.
     *
     * @param target
     *            the target
     */
    @Test
    void javaxResolutionAndSelection(@Tested JavaxTarget target) {
        javax.enterprise.inject.Instance<Missing> empty = target.missing;
        assertTrue(empty.isUnsatisfied());
        assertFalse(empty.isAmbiguous());
        assertFalse(empty.isResolvable());
        assertThrows(javax.enterprise.inject.UnsatisfiedResolutionException.class, empty::get);

        javax.enterprise.inject.Instance<Number> values = target.numbers;
        assertTrue(values.isAmbiguous());
        assertFalse(values.isUnsatisfied());
        assertFalse(values.isResolvable());
        assertThrows(javax.enterprise.inject.AmbiguousResolutionException.class, values::get);
        assertEquals(asList(42, 1.5), toList(values.select()));
        javax.enterprise.inject.Instance<Integer> single = values.select(Integer.class);
        assertTrue(single.isResolvable());
        assertFalse(single.isUnsatisfied());
        assertFalse(single.isAmbiguous());
        assertEquals(42, single.get());
        assertEquals(1.5, values.select(new javax.enterprise.util.TypeLiteral<Double>() {
        }).get());
        assertTrue(values.select(Long.class).isUnsatisfied());
        assertThrows(UnsupportedOperationException.class,
                () -> values.select(javax.enterprise.inject.Any.Literal.INSTANCE));
    }

    /**
     * To list.
     *
     * @param <T>
     *            the generic type
     * @param instances
     *            the instances
     *
     * @return the list
     */
    static <T> List<T> toList(Iterable<T> instances) {
        List<T> list = new ArrayList<>();

        for (T instance : instances) {
            list.add(instance);
        }

        return list;
    }
}
