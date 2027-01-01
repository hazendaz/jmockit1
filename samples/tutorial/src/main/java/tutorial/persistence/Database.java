/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package tutorial.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Query;

import java.sql.SQLException;
import java.util.List;

/**
 * This class is a <em>static facade</em> for persistence operations. All methods are <code>static</code>, so it can be
 * statically imported in client classes for maximum usability.
 * <p>
 * All of the persistence operations made available through this facade access a thread-bound <em>persistence
 * context</em>. In this particular implementation, the standard <strong>JPA</strong> API is used, where
 * <code>jakarta.persistence.EntityManager</code> represents a work unit. Typically, each work unit instance exists only
 * long enough to perform a single database transaction. Transaction demarcation is not a responsibility of this class,
 * however, which simply keeps the association between the current thread and a dedicated work unit object (an
 * <code>EntityManager</code> instance). (In a web app, the persistence context can be tied to the HTTP request/response
 * cycle, which normally runs entirely in a single thread for each request/response pair; a central action-dispatch
 * servlet can commit or rollback the current transaction, while a custom <code>jakarta.servlet.Filter</code> can close
 * the thread-bound <code>EntityManager</code>.)
 * <p>
 * Compared to direct use of an ORM API such as JPA, or to the use of <em>Data Access Objects</em> (the "DAO" pattern),
 * this <em>static persistence facade</em> pattern has several advantages. Mainly, client code which needs to perform
 * high-level persistence operations (such as persisting a new entity instance, deleting an already persisted entity, or
 * finding and loading persistent entities) tends to be simpler and shorter. In the case of entity-specific DAO classes,
 * potentially thousands of lines of code are saved, without any real loss in portability (the facade implementation can
 * adapt to new versions of the ORM API or even a different ORM API; and consider that switching between an ORM API and
 * plain use of JDBC is not viable anyway, since with JDBC the DAO classes need to expose methods for the execution of
 * "UPDATE" statements, which are not needed with modern ORM APIs).
 */
public final class Database {
    /** The work unit. */
    private static final ThreadLocal<EntityManager> workUnit = new ThreadLocal<>();
    /** The entity manager factory. */
    private static final EntityManagerFactory entityManagerFactory;

    static {
        EntityManagerFactory factory = null;

        try {
            factory = Persistence.createEntityManagerFactory("AppPersistenceUnit");
        } catch (PersistenceException e) {
            System.getLogger(Database.class.getName()).log(System.Logger.Level.ERROR, "Persistence setup failed", e);
        }

        entityManagerFactory = factory;
    }

    /**
     * Instantiates a new database.
     */
    private Database() {
    }

    /**
     * Find.
     *
     * @param <E>
     *            the e
     * @param entityClass
     *            the entity class
     * @param entityId
     *            the entity id
     *
     * @return the e
     */
    public static <E> E find(Class<E> entityClass, Object entityId) {
        return workUnit().find(entityClass, entityId);
    }

    /**
     * Find.
     *
     * @param <E>
     *            the e
     * @param ql
     *            the ql
     * @param args
     *            the args
     *
     * @return the list
     */
    public static <E> List<E> find(String ql, Object... args) {
        Query query = workUnit().createQuery(ql);
        int position = 1;

        for (Object arg : args) {
            query.setParameter(position, arg);
            position++;
        }

        try {
            return query.getResultList();
        } catch (PersistenceException e) {
            Throwable cause = e.getCause();
            throw cause instanceof SQLException ? new RuntimeException(cause) : e;
        }
    }

    /**
     * Persist.
     *
     * @param data
     *            the data
     */
    public static void persist(Object data) {
        workUnit().persist(data);
    }

    /**
     * Remove.
     *
     * @param persistentEntity
     *            the persistent entity
     */
    public static void remove(Object persistentEntity) {
        workUnit().remove(persistentEntity);
    }

    /**
     * Work unit.
     *
     * @return the entity manager
     */
    private static EntityManager workUnit() {
        EntityManager wu = workUnit.get();

        if (wu == null) {
            wu = entityManagerFactory.createEntityManager();
            workUnit.set(wu);
        }

        return wu;
    }
}
