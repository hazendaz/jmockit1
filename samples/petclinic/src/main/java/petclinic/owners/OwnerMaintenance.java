/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.owners;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

import petclinic.util.Database;

/**
 * A domain service class for {@link Owner}-related business operations.
 */
@Transactional
public class OwnerMaintenance {
    /** The db. */
    @Inject
    private Database db;

    /**
     * Instantiates a new owner maintenance.
     */
    public OwnerMaintenance() {
    }

    /**
     * Find by id.
     *
     * @param ownerId
     *            the owner id
     *
     * @return the owner
     */
    @Nullable
    public Owner findById(int ownerId) {
        return db.findById(Owner.class, ownerId);
    }

    /**
     * Finds the owners whose last name <em>starts</em> with the given name.
     *
     * @param lastName
     *            a prefix of the owner's last name to search for
     *
     * @return list of matching owners (empty if none found)
     */
    @NonNull
    public List<Owner> findByLastName(@NonNull String lastName) {
        return db.find("select o from Owner o where o.lastName like ?1", lastName + '%');
    }

    /**
     * Create or update.
     *
     * @param newData
     *            the new data
     */
    public void createOrUpdate(@NonNull Owner newData) {
        db.save(newData);
    }
}
