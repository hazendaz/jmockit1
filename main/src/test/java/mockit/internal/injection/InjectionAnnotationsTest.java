/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;

import mockit.internal.injection.InjectionPoint.KindOfInjectionPoint;

import org.junit.jupiter.api.Test;

/**
 * The Class InjectionAnnotationsTest.
 */
class InjectionAnnotationsTest {
    /**
     * The Class Dependencies.
     */
    static class Dependencies {
        /** The mapped. */
        @javax.annotation.Resource(mappedName = "java:global/db/orders")
        Object mapped;
        /** The named. */
        @javax.ejb.EJB(name = "primary", lookup = "java:global/alternate")
        Object named;
        /** The secondary. */
        @jakarta.ejb.EJB(lookup = "java:global/secondary")
        Object secondary;
        /** The factory. */
        @javax.persistence.PersistenceUnit
        javax.persistence.EntityManagerFactory factory;
        /** The manager. */
        @javax.persistence.PersistenceContext
        javax.persistence.EntityManager manager;
        /** The modern factory. */
        @jakarta.persistence.PersistenceUnit
        jakarta.persistence.EntityManagerFactory modernFactory;
        /** The modern manager. */
        @jakarta.persistence.PersistenceContext
        jakarta.persistence.EntityManager modernManager;

        /**
         * Instantiates a new dependencies.
         */
        Dependencies() {
        }
    }

    /** The legacy. */
    javax.inject.Provider<String> legacy;
    /** The modern. */
    jakarta.inject.Provider<String> modern;

    /**
     * Instantiates a new injection annotations test.
     */
    InjectionAnnotationsTest() {
    }

    /**
     * Enterprise annotations require injection even without explicit names.
     */
    @Test
    void enterpriseAnnotationsRequireInjectionEvenWithoutExplicitNames() {
        for (Field field : Dependencies.class.getDeclaredFields()) {
            if (!field.isSynthetic()) {
                assertEquals(KindOfInjectionPoint.Required, InjectionPoint.kindOfInjectionPoint(field),
                        field.getName());
            }
        }
    }

    /**
     * Explicit names take priority over lookup and mapped names.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void explicitNamesTakePriorityOverLookupAndMappedNames() throws Exception {
        assertEquals("orders", qualifier("mapped"));
        assertEquals("primary", qualifier("named"));
        assertEquals("secondary", qualifier("secondary"));
    }

    /**
     * Qualifier.
     *
     * @param field
     *            the field
     *
     * @return the string
     *
     * @throws Exception
     *             the exception
     */
    private String qualifier(String field) throws Exception {
        return InjectionPoint.getQualifiedName(Dependencies.class.getDeclaredField(field).getAnnotations());
    }

    /**
     * Providers are wrapped exactly once for both namespaces.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void providersAreWrappedExactlyOnceForBothNamespaces() throws Exception {
        var legacyType = getClass().getDeclaredField("legacy").getGenericType();
        var modernType = getClass().getDeclaredField("modern").getGenericType();
        Object first = InjectionPoint.wrapInProviderIfNeeded(legacyType, "legacy");
        Object second = InjectionPoint.wrapInProviderIfNeeded(modernType, "modern");
        assertEquals("legacy", ((javax.inject.Provider<?>) first).get());
        assertEquals("modern", ((jakarta.inject.Provider<?>) second).get());
        assertSame(first, InjectionPoint.wrapInProviderIfNeeded(legacyType, first));
        assertSame(second, InjectionPoint.wrapInProviderIfNeeded(modernType, second));
    }
}
