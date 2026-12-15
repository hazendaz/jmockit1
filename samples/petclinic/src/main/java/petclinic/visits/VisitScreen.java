/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.visits;

import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.transaction.Transactional;

import java.util.List;

import petclinic.pets.Pet;
import petclinic.pets.PetMaintenance;

/**
 * An application service class that handles {@link Visit}-related operations from the visit screen.
 */
@Named
@Transactional
@ViewScoped
public class VisitScreen {
    /** The visit maintenance. */
    @Inject
    private VisitMaintenance visitMaintenance;
    /** The pet maintenance. */
    @Inject
    private PetMaintenance petMaintenance;
    /** The pet. */
    @Nullable
    private Pet pet;
    /** The visit. */
    @Nullable
    private Visit visit;
    /** The visits. */
    @Nullable
    private List<Visit> visits;

    /**
     * Instantiates a new visit screen.
     */
    public VisitScreen() {
    }

    /**
     * Gets the pet.
     *
     * @return the pet
     */
    @Nullable
    public Pet getPet() {
        return pet;
    }

    /**
     * Gets the visit.
     *
     * @return the visit
     */
    @Nullable
    public Visit getVisit() {
        return visit;
    }

    /**
     * Gets the visits.
     *
     * @return the visits
     */
    @Nullable
    public List<Visit> getVisits() {
        return visits;
    }

    /**
     * Select pet.
     *
     * @param petId
     *            the pet id
     */
    public void selectPet(int petId) {
        pet = petMaintenance.findById(petId);
    }

    /**
     * Select visit.
     *
     * @param visitId
     *            the visit id
     */
    public void selectVisit(int visitId) {
        visit = visitMaintenance.findById(visitId);
        pet = visit == null ? null : visit.getPet();
    }

    /**
     * Request new visit.
     */
    public void requestNewVisit() {
        visit = new Visit();
    }

    /**
     * Create or update visit.
     */
    public void createOrUpdateVisit() {
        if (pet != null && visit != null) {
            visitMaintenance.create(pet, visit);
        }
    }

    /**
     * Show visits.
     */
    public void showVisits() {
        if (pet != null) {
            visits = visitMaintenance.findByPetId(pet.getId());
        }
    }
}
