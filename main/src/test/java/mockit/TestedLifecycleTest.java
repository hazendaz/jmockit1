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
    static class BaseResource {
        String callbacks = "";

        @javax.annotation.PreDestroy
        void closeBase() {
            callbacks += "base";
        }
    }

    static class Resource extends BaseResource {
        @jakarta.annotation.PreDestroy
        void closeResource() {
            callbacks += "resource ";
        }
    }

    @Tested(fullyInitialized = true)
    Resource first;
    @Tested(fullyInitialized = true)
    Resource second;

    private Resource firstInstance;
    private Resource secondInstance;

    @Test
    void initializesTwoResourcesOfTheSameType() {
        assertNotSame(first, second);
        firstInstance = first;
        secondInstance = second;
        assertEquals("", first.callbacks);
        assertEquals("", second.callbacks);
    }

    @AfterEach
    void destroysBothResourcesOnceInSubclassFirstOrder() {
        assertEquals("resource base", firstInstance.callbacks);
        assertEquals("resource base", secondInstance.callbacks);
    }
}
