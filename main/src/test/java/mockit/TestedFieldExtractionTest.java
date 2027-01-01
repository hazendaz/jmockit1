/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class TestedFieldExtractionTest.
 */
@ExtendWith(JMockitExtension.class)
class TestedFieldExtractionTest {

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
     * The Class TestedClassWithMultipleFieldsOfSameType.
     */
    static class TestedClassWithMultipleFieldsOfSameType {

        /** The dep 1. */
        Dependency dep1;

        /** The dep 2. */
        Dependency dep2;

        /**
         * Instantiates a new tested class with multiple fields of same type.
         */
        TestedClassWithMultipleFieldsOfSameType() {
        }
    }

    /** The tested 1. */
    @Tested(fullyInitialized = true)
    TestedClassWithMultipleFieldsOfSameType tested1;

    /** The dep. */
    @Tested
    Dependency dep;

    /**
     * Extract multiple fields of same type into single tested field.
     */
    @Test
    void extractMultipleFieldsOfSameTypeIntoSingleTestedField() {
        assertNotNull(tested1.dep1);
        assertNotNull(tested1.dep2);
        assertSame(tested1.dep1, tested1.dep2); // unqualified fields of same type get the same created instance
        assertSame(tested1.dep1, dep);
    }

    /**
     * The Class TestedClassWithNamedFields.
     */
    static class TestedClassWithNamedFields {

        /** The dep 1. */
        @Inject
        @Named("first")
        Dependency dep1;

        /** The dep 2. */
        @Inject
        @Named("second")
        Dependency dep2;

        /**
         * Instantiates a new tested class with named fields.
         */
        TestedClassWithNamedFields() {
        }
    }

    /** The tested 2. */
    @Tested(fullyInitialized = true)
    TestedClassWithNamedFields tested2;

    /** The first. */
    @Tested
    Dependency first;

    /** The second. */
    @Tested
    Dependency second;

    /**
     * Extract multiple qualified fields of same type into separate tested fields.
     */
    @Test
    void extractMultipleQualifiedFieldsOfSameTypeIntoSeparateTestedFields() {
        assertNotNull(tested2.dep1);
        assertNotNull(tested2.dep2);
        assertNotSame(tested2.dep1, tested2.dep2);
        assertSame(tested2.dep1, first);
        assertSame(tested2.dep2, second);
    }

    /**
     * The Class TestedClassWithInitializedFieldsOfVariousTypes.
     */
    static class TestedClassWithInitializedFieldsOfVariousTypes {

        /** The name. */
        final String name = "test";

        /** The number. */
        int number = 123;

        /** The names. */
        @SuppressWarnings("UnnecessaryAssignment")
        @Inject
        @Named("test")
        final List<String> names = new ArrayList<>();

        /** The numbers and names. */
        Map<Integer, String> numbersAndNames = new HashMap<>();

        /**
         * Instantiates a new tested class with initialized fields of various types.
         */
        TestedClassWithInitializedFieldsOfVariousTypes() {
        }
    }

    /** The tested 3. */
    @Tested
    TestedClassWithInitializedFieldsOfVariousTypes tested3;

    /** The name. */
    @Tested
    String name;

    /** The test. */
    @Tested
    List<String> test;

    /** The numbers and names. */
    @Tested
    Map<Integer, String> numbersAndNames;

    /** The number. */
    @Tested
    int number;

    /**
     * Instantiates a new tested field extraction test.
     */
    TestedFieldExtractionTest() {
    }

    /**
     * Extract fields initialized by constructor of tested class.
     */
    @Test
    void extractFieldsInitializedByConstructorOfTestedClass() {
        assertEquals(tested3.name, name);
        assertEquals(tested3.number, number);
        assertSame(tested3.names, test);
        assertSame(tested3.numbersAndNames, numbersAndNames);
    }
}
