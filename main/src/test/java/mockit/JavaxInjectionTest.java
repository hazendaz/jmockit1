/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.annotation.sql.DataSourceDefinition;
import javax.annotation.sql.DataSourceDefinitions;
import javax.enterprise.context.Conversation;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import javax.sql.DataSource;

import mockit.TestedClassWithFullAnnotatedDITest.DummyDataSource;

import org.junit.jupiter.api.Test;

/**
 * The Class JavaxInjectionTest.
 */
final class JavaxInjectionTest {
    /**
     * The Class Shared.
     */
    @Singleton
    static class Shared {

        /**
         * Instantiates a new shared.
         */
        Shared() {
        }
    }

    /**
     * The Class Request.
     */
    static class Request {

        /**
         * Instantiates a new request.
         */
        Request() {
        }
    }

    /**
     * The Class Repository.
     */
    @DataSourceDefinitions({ @DataSourceDefinition(name = "unused", className = "unavailable.Driver"),
            @DataSourceDefinition(name = "java:global/jdbc/orders", className = "mockit.TestedClassWithFullAnnotatedDITest$DummyDataSource", url = "jdbc:test:orders", user = "orders") })
    static class Repository {
        /** The database. */
        @Resource(lookup = "java:global/jdbc/orders")
        DataSource database;

        /**
         * Initialize.
         */
        @PostConstruct
        void initialize() {
            initializedWith = database;
        }

        /** The initialized with. */
        DataSource initializedWith;

        /**
         * Instantiates a new repository.
         */
        Repository() {
        }
    }

    /**
     * The Class Service.
     */
    static class Service {
        /** The shared. */
        @Inject
        Provider<Shared> shared;
        /** The requests. */
        @Inject
        Provider<Request> requests;
        /** The conversation. */
        @Inject
        Conversation conversation;

        /**
         * Instantiates a new service.
         */
        Service() {
        }
    }

    /**
     * Instantiates a new javax injection test.
     */
    JavaxInjectionTest() {
    }

    /**
     * Named definition is resolved by lookup before initialization.
     *
     * @param repository
     *            the repository
     */
    @Test
    void namedDefinitionIsResolvedByLookupBeforeInitialization(@Tested(fullyInitialized = true) Repository repository) {
        assertSame(repository.database, repository.initializedWith);
        DummyDataSource database = (DummyDataSource) repository.database;
        assertEquals("jdbc:test:orders", database.getUrl());
        assertEquals("orders", database.getUser());
    }

    /**
     * Provider honors singleton scope.
     *
     * @param service
     *            the service
     */
    @Test
    void providerHonorsSingletonScope(@Tested(fullyInitialized = true) Service service) {
        assertSame(service.shared.get(), service.shared.get());
        assertNotSame(service.requests.get(), service.requests.get());
    }

    /**
     * Conversation can restart with explicit identifier.
     *
     * @param service
     *            the service
     */
    @Test
    void conversationCanRestartWithExplicitIdentifier(@Tested(fullyInitialized = true) Service service) {
        Conversation conversation = service.conversation;
        assertTrue(conversation.isTransient());
        conversation.begin();
        assertEquals("1", conversation.getId());
        conversation.end();
        assertNull(conversation.getId());
        conversation.begin("order");
        assertFalse(conversation.isTransient());
        assertEquals("order", conversation.getId());
        conversation.setTimeout(5000);
        assertEquals(5000, conversation.getTimeout());
        conversation.end();
        assertTrue(conversation.isTransient());
    }
}
