/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.owners;

import edu.umd.cs.findbugs.annotations.NonNull;

import petclinic.util.TestDatabase;

/**
 * Utility class for creation of {@link Owner} data in the test database, to be used in integration tests.
 */
public final class OwnerData extends TestDatabase {
    /**
     * Instantiates a new owner data.
     */
    public OwnerData() {
    }

    /**
     * Create.
     *
     * @param fullName
     *            the full name
     *
     * @return the owner
     */
    @NonNull
    public Owner create(@NonNull String fullName) {
        String[] names = fullName.split(" ", 0);

        Owner owner = new Owner();
        owner.setFirstName(names[0]);
        owner.setLastName(names[names.length - 1]);
        owner.setTelephone("01234-5678");

        db.save(owner);
        return owner;
    }
}
