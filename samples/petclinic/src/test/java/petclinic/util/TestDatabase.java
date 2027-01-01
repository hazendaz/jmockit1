/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.util;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceContext;

import java.util.List;

/**
 * Base test utility class for domain-specific "EntityXData" classes, which allow each test to create the required data
 * in the test database.
 * <p>
 * Ensures that tests execute in a database transaction which is always rolled back at the end.
 */
public class TestDatabase {
    /** The em. */
    @PersistenceContext
    private EntityManager em;
    /** The db. */
    @Inject
    protected Database db;

    /**
     * Instantiates a new test database.
     */
    public TestDatabase() {
    }

    /**
     * Begin transaction if not yet.
     */
    @PostConstruct
    private void beginTransactionIfNotYet() {
        EntityTransaction transaction = em.getTransaction();

        if (!transaction.isActive()) {
            transaction.begin();
        }
    }

    /**
     * End transaction with rollback if still active.
     */
    @PreDestroy
    private void endTransactionWithRollbackIfStillActive() {
        EntityTransaction transaction = em.getTransaction();

        if (transaction.isActive()) {
            transaction.rollback();
        }
    }

    /**
     * Refreshes the persistent state of a given entity from the database, so that a test can verify that persistent
     * state was modified as expected.
     *
     * @param entity
     *            the entity
     */
    public final void refresh(BaseEntity entity) {
        em.refresh(entity);
    }

    /**
     * Finds one entity of the desired type.
     *
     * @param <E>
     *            specifies the desired entity type
     * @param entityType
     *            the expected result type
     * @param qlStatement
     *            a JPQL statement for finding a list of entities of which the first gets returned
     * @param qlArgs
     *            zero or more arguments for positional parameters in the JPQL statement
     *
     * @return the first entity found, if any, or <code>null</code> if none
     */
    public final <E extends BaseEntity> E findOne(Class<E> entityType, String qlStatement, Object... qlArgs) {
        List<BaseEntity> entities = db.find(1, qlStatement, qlArgs);
        return entities.isEmpty() ? null : entityType.cast(entities.get(0));
    }

    /**
     * Verifies that a given entity was properly inserted into the database, including the generation of its integer
     * identifier.
     *
     * @param newEntity
     *            an entity just persisted
     * @param qlStatement
     *            a JPQL statement for finding a set of entities which must contain the new entity
     * @param qlArgs
     *            zero or more arguments for positional parameters in the JPQL statement
     *
     * @throws AssertionError
     *             if the new entity has a null or negative id, or if it is not among the entities found by executing
     *             the given JPQL statement
     */
    public final void assertCreated(BaseEntity newEntity, String qlStatement, Object... qlArgs) {
        Integer newId = newEntity.getId();
        assertNotNull(newId, "id is still null");
        assertTrue(newId >= 0);

        List<? extends BaseEntity> found = db.find(qlStatement, qlArgs);

        if (found.stream().anyMatch(e -> e.getId().equals(newId))) {
            return;
        }

        fail("New entity with id " + newId + " not found in database");
    }
}
