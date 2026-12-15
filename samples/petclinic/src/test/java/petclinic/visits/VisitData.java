/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.visits;

import edu.umd.cs.findbugs.annotations.NonNull;

import jakarta.inject.Inject;

import java.util.Date;

import petclinic.pets.Pet;
import petclinic.pets.PetData;
import petclinic.util.TestDatabase;

/**
 * Utility class for creation of {@link Visit} data in the test database, to be used in integration tests.
 */
public final class VisitData extends TestDatabase {
    /** The pet data. */
    @Inject
    private PetData petData;

    /**
     * Instantiates a new visit data.
     */
    public VisitData() {
    }

    /**
     * Create.
     *
     * @param description
     *            the description
     *
     * @return the visit
     */
    @NonNull
    public Visit create(@NonNull String description) {
        Pet pet = petData.findOrCreate("Test", null, "mouse");

        Visit visit = new Visit();
        visit.setPet(pet);
        visit.setDate(new Date());
        visit.setDescription(description);
        db.save(visit);
        return visit;
    }

    /**
     * Create.
     *
     * @return the visit
     */
    @NonNull
    public Visit create() {
        return create("Testing");
    }
}
