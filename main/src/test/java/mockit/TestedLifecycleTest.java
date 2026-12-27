/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Destruction belongs to each initialized object, including inherited callbacks. */
class TestedLifecycleTest {
    /**
     * The Class BaseResource.
     */
    static class BaseResource {
        /** The callbacks. */
        String callbacks = "";

        /**
         * Instantiates a new base resource.
         */
        BaseResource() {
        }

        /**
         * Close base.
         */
        @javax.annotation.PreDestroy
        void closeBase() {
            callbacks += "base";
        }
    }

    /**
     * The Class Resource.
     */
    static class Resource extends BaseResource {
        /**
         * Instantiates a new resource.
         */
        Resource() {
        }

        /**
         * Close resource.
         */
        @jakarta.annotation.PreDestroy
        void closeResource() {
            callbacks += "resource ";
        }
    }

    /** The first. */
    @Tested(fullyInitialized = true)
    Resource first;
    /** The second. */
    @Tested(fullyInitialized = true)
    Resource second;

    /** The first instance. */
    private Resource firstInstance;
    /** The second instance. */
    private Resource secondInstance;

    /**
     * Instantiates a new tested lifecycle test.
     */
    TestedLifecycleTest() {
    }

    /**
     * Initializes two resources of the same type.
     */
    @Test
    void initializesTwoResourcesOfTheSameType() {
        assertNotSame(first, second);
        firstInstance = first;
        secondInstance = second;
        assertEquals("", first.callbacks);
        assertEquals("", second.callbacks);
    }

    /**
     * Destroys both resources once in subclass first order.
     */
    @AfterEach
    void destroysBothResourcesOnceInSubclassFirstOrder() {
        assertEquals("resource base", firstInstance.callbacks);
        assertEquals("resource base", secondInstance.callbacks);
    }
}
