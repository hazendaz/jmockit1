/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.util.Utilities.sameInstance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import mockit.Tested;

import org.junit.jupiter.api.Test;

/**
 * The Class PersistenceOwnershipTest.
 */
final class PersistenceOwnershipTest {
    /**
     * The Class Services.
     */
    static final class Services {
        /** The orders. */
        @jakarta.persistence.PersistenceContext(unitName = "orders")
        jakarta.persistence.EntityManager orders;

        /** The legacy. */
        @javax.persistence.PersistenceContext(unitName = "legacy")
        javax.persistence.EntityManager legacy;

        /**
         * Instantiates a new services.
         */
        Services() {
        }
    }

    /**
     * The Class Fixture.
     */
    static final class Fixture {
        /** The services. */
        @Tested(fullyInitialized = true)
        Services services;

        /**
         * Instantiates a new fixture.
         */
        Fixture() {
        }
    }

    /**
     * The Class EarlyFixture.
     */
    static final class EarlyFixture {
        /** The services. */
        @Tested(fullyInitialized = true, availableDuringSetup = true)
        Services services;

        /**
         * Instantiates a new early fixture.
         */
        EarlyFixture() {
        }
    }

    /**
     * The Class BrokenFixture.
     */
    static final class BrokenFixture {
        /** The services. */
        @Tested(fullyInitialized = true)
        Services services;

        /** The broken. */
        @Tested
        Broken broken;

        /**
         * Instantiates a new broken fixture.
         */
        BrokenFixture() {
        }
    }

    /**
     * The Class Broken.
     */
    static final class Broken {
        /**
         * Instantiates a new broken.
         */
        Broken() {
            throw new IllegalStateException("setup failed");
        }
    }

    /** The managers closed. */
    private final AtomicInteger managersClosed = new AtomicInteger();
    /** The factories closed. */
    private final AtomicInteger factoriesClosed = new AtomicInteger();

    /**
     * Instantiates a new persistence ownership test.
     */
    PersistenceOwnershipTest() {
    }

    /**
     * Proxy.
     *
     * @param <T>
     *            the t
     * @param api
     *            the api
     * @param manager
     *            the manager
     * @param closes
     *            the closes
     *
     * @return the t
     */
    private <T> T proxy(Class<T> api, Object manager, AtomicInteger closes) {
        return api.cast(Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[] { api }, (p, method, args) -> {
            switch (method.getName()) {
                case "createEntityManager":
                    return manager;
                case "close":
                    closes.incrementAndGet();
                    return null;
                case "isOpen":
                    return true;
                case "hashCode":
                    return System.identityHashCode(p);
                case "equals":
                    return sameInstance(p, args[0]);
                default:
                    throw new AssertionError(method);
            }
        }));
    }

    /**
     * Prepare.
     *
     * @param fixture
     *            the fixture
     *
     * @return the tested class instantiations
     */
    private TestedClassInstantiations prepare(Class<?> fixture) {
        TestedClassInstantiations tested = new TestedClassInstantiations();
        tested.findTestedAndInjectableMembers(fixture);
        supplyFactory(tested.injectionState, "orders", jakarta.persistence.EntityManagerFactory.class,
                jakarta.persistence.EntityManager.class);
        supplyFactory(tested.injectionState, "legacy", javax.persistence.EntityManagerFactory.class,
                javax.persistence.EntityManager.class);
        return tested;
    }

    /**
     * Supply factory.
     *
     * @param state
     *            the state
     * @param unit
     *            the unit
     * @param factoryType
     *            the factory type
     * @param managerType
     *            the manager type
     */
    private void supplyFactory(InjectionState state, String unit, Class<?> factoryType, Class<?> managerType) {
        Object factory = proxy(factoryType, proxy(managerType, null, managersClosed), factoriesClosed);
        state.saveInstantiatedDependency(new InjectionPoint(factoryType, unit, true), factory);
    }

    /**
     * Closes created managers only once and leaves supplied factories open.
     */
    @Test
    void closesCreatedManagersOnlyOnceAndLeavesSuppliedFactoriesOpen() {
        TestedClassInstantiations tested = prepare(Fixture.class);
        tested.assignNewInstancesToTestedFields(new Fixture(), false, List.of());
        assertEquals(0, managersClosed.get());
        tested.clearTestedObjects();
        tested.clearTestedObjects();
        assertEquals(2, managersClosed.get());
        assertEquals(0, factoriesClosed.get());
    }

    /**
     * Early dependencies stay open through teardown.
     */
    @Test
    void earlyDependenciesStayOpenThroughTeardown() {
        TestedClassInstantiations tested = prepare(EarlyFixture.class);
        tested.assignNewInstancesToTestedFields(new EarlyFixture(), true, List.of());
        tested.clearTestedObjects();
        assertEquals(0, managersClosed.get());
        tested.finishPersistenceScope();
        assertEquals(2, managersClosed.get());
    }

    /**
     * Setup failure releases managers without waiting for teardown.
     */
    @Test
    void setupFailureReleasesManagersWithoutWaitingForTeardown() {
        TestedClassInstantiations tested = prepare(BrokenFixture.class);
        assertThrows(IllegalStateException.class,
                () -> tested.assignNewInstancesToTestedFields(new BrokenFixture(), false, List.of()));
        assertEquals(2, managersClosed.get());
        assertEquals(0, factoriesClosed.get());
    }

    /**
     * Supplied manager is not owned by the framework.
     */
    @Test
    void suppliedManagerIsNotOwnedByTheFramework() {
        TestedClassInstantiations tested = prepare(Fixture.class);
        Class<?> api = jakarta.persistence.EntityManager.class;
        Object manager = proxy(api, null, managersClosed);
        tested.injectionState.saveInstantiatedDependency(new InjectionPoint(api, "orders", true), manager);
        Fixture fixture = new Fixture();
        tested.assignNewInstancesToTestedFields(fixture, false, List.of());
        assertSame(manager, fixture.services.orders);
        tested.clearTestedObjects();
        assertEquals(1, managersClosed.get());
    }
}
