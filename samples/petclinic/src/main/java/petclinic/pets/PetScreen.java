/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.pets;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.transaction.Transactional;

import java.util.List;

import petclinic.owners.Owner;
import petclinic.owners.OwnerMaintenance;

/**
 * An application service class that handles {@link Pet}-related operations from the pet screen.
 */
@Named
@Transactional
@ViewScoped
public class PetScreen {
    /** The pet maintenance. */
    @Inject
    private PetMaintenance petMaintenance;
    /** The owner maintenance. */
    @Inject
    private OwnerMaintenance ownerMaintenance;
    /** The types. */
    @Nullable
    private List<PetType> types;
    /** The owner. */
    @Nullable
    private Owner owner;
    /** The pet. */
    @Nullable
    private Pet pet;

    /**
     * Instantiates a new pet screen.
     */
    public PetScreen() {
    }

    /**
     * Gets the types.
     *
     * @return the types
     */
    @NonNull
    public List<PetType> getTypes() {
        if (types == null) {
            types = petMaintenance.findPetTypes();
        }

        return types;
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
     * Request new pet.
     */
    public void requestNewPet() {
        pet = new Pet();
    }

    /**
     * Select owner.
     *
     * @param ownerId
     *            the owner id
     */
    public void selectOwner(int ownerId) {
        owner = ownerMaintenance.findById(ownerId);
        pet = new Pet();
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
     * Create or update pet.
     */
    public void createOrUpdatePet() {
        if (pet != null) {
            if (pet.isNew()) {
                // noinspection ConstantConditions
                petMaintenance.createPet(owner, pet);
            } else {
                petMaintenance.updatePet(pet);
            }
        }
    }
}
