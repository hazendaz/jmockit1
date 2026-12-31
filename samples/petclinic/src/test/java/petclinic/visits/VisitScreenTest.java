/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.visits;

import static java.util.Arrays.asList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import petclinic.pets.Pet;
import petclinic.pets.PetData;
import petclinic.util.SUT;
import petclinic.util.TestUtil;

/**
 * Integration tests for {@link Visit}-related operations, at the application service level. Each test runs in a
 * database transaction that is rolled back at the end of the test.
 */
final class VisitScreenTest {
    /** The pet data. */
    @TestUtil
    PetData petData;
    /** The visit data. */
    @TestUtil
    VisitData visitData;
    /** The visit screen. */
    @SUT
    VisitScreen visitScreen;

    /**
     * Instantiates a new visit screen test.
     */
    VisitScreenTest() {
    }

    /**
     * Show visits for selected pet.
     */
    @Test
    void showVisitsForSelectedPet() {
        Visit v1 = visitData.create("Visit 1 for pet");
        Visit v2 = visitData.create("Visit 2 for pet");
        visitScreen.selectPet(v1.getPet().getId());

        visitScreen.showVisits();
        List<Visit> visits = visitScreen.getVisits();

        assertEquals(asList(v1, v2), visits);
    }

    /**
     * Attempt to show visits without first selecting a pet.
     */
    @Test
    void attemptToShowVisitsWithoutFirstSelectingAPet() {
        visitScreen.showVisits();

        assertNull(visitScreen.getVisits());
    }

    /**
     * Attempt to select visit with non existing id.
     */
    @Test
    void attemptToSelectVisitWithNonExistingId() {
        Visit visit = visitData.create("Visit 1 for pet");
        visitScreen.selectVisit(visit.getId());

        visitScreen.selectVisit(95234232);

        assertNull(visitScreen.getVisit());
        assertNull(visitScreen.getPet());
    }

    /**
     * Add new visit for pet.
     */
    @Test
    void addNewVisitForPet() {
        Pet pet = petData.create("Samantha", null, "hamster");

        visitScreen.requestNewVisit();
        Visit visit = visitScreen.getVisit();
        visit.setDescription("test");

        visitScreen.selectPet(pet.getId());
        assertSame(pet, visitScreen.getPet());

        visitScreen.createOrUpdateVisit();

        petData.refresh(pet);
        assertSame(pet, visit.getPet());
        assertEquals(1, pet.getVisits().size());
        assertNotNull(visit.getId());
        assertNotNull(visit.getDate());
    }

    /**
     * Update existing visit.
     */
    @Test
    void updateExistingVisit() {
        Visit visit = visitData.create();
        visitScreen.selectVisit(visit.getId());

        Visit editedVisited = visitScreen.getVisit();
        String modifiedDescription = editedVisited.getDescription() + " - modified";
        editedVisited.setDescription(modifiedDescription);
        LocalDateTime visitTime = LocalDateTime.of(2024, 2, 29, 14, 35, 12);
        editedVisited.setDate(visitTime);

        visitScreen.createOrUpdateVisit();

        Visit modifiedVisit = visitScreen.getVisit();
        visitData.refresh(modifiedVisit);
        assertEquals(modifiedDescription, modifiedVisit.getDescription());
        assertEquals(visitTime, modifiedVisit.getDate());
    }

    /**
     * Attempt to create or update visit without first selecting a pet.
     */
    @Test
    void attemptToCreateOrUpdateVisitWithoutFirstSelectingAPet() {
        visitScreen.createOrUpdateVisit();

        assertNull(visitScreen.getVisit());
    }

    /**
     * Attempt to update visit without first selecting a visit.
     */
    @Test
    void attemptToUpdateVisitWithoutFirstSelectingAVisit() {
        Pet pet = petData.create("Samantha", null, "hamster");
        visitScreen.selectPet(pet.getId());

        visitScreen.createOrUpdateVisit();

        assertNull(visitScreen.getVisit());
    }
}
