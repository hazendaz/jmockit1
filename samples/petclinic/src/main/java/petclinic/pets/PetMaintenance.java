/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.pets;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;

import java.util.List;

import petclinic.owners.Owner;
import petclinic.util.Database;

/**
 * A domain service class for {@link Pet}-related business operations.
 */
@Transactional
public class PetMaintenance {
    /** The db. */
    @Inject
    private Database db;

    /**
     * Instantiates a new pet maintenance.
     */
    public PetMaintenance() {
    }

    /**
     * Find by id.
     *
     * @param id
     *            the id
     *
     * @return the pet
     */
    @Nullable
    public Pet findById(int id) {
        return db.findById(Pet.class, id);
    }

    /**
     * Finds all pet types.
     *
     * @return the types found, in order of name
     */
    @NonNull
    public List<PetType> findPetTypes() {
        return db.find("select t from PetType t order by t.name");
    }

    /**
     * Create pet.
     *
     * @param owner
     *            the owner
     * @param data
     *            the data
     */
    public void createPet(@NonNull Owner owner, @NonNull Pet data) {
        validate(owner, data);

        data.setOwner(owner);
        owner.addPet(data);
        db.save(data);
    }

    /**
     * Validate.
     *
     * @param owner
     *            the owner
     * @param pet
     *            the pet
     */
    private void validate(@NonNull Owner owner, @NonNull Pet pet) {
        Pet existingPetOfSameName = owner.getPet(pet.getName());

        if (existingPetOfSameName != null) {
            throw new ValidationException("The owner already has a pet with this name.");
        }
    }

    /**
     * Update pet.
     *
     * @param data
     *            the data
     */
    public void updatePet(@NonNull Pet data) {
        db.save(data);
    }
}
