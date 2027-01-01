/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.pets;

import jakarta.inject.Inject;

import java.time.LocalDate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import petclinic.owners.Owner;
import petclinic.owners.OwnerData;
import petclinic.util.TestDatabase;

/**
 * Utility class for creation of {@link Pet} data in the test database, to be used in integration tests.
 */
public final class PetData extends TestDatabase {
    /** The owner data. */
    @Inject
    private OwnerData ownerData;

    /**
     * Instantiates a new pet data.
     */
    public PetData() {
    }

    /**
     * Find or create.
     *
     * @param name
     *            the name
     * @param birthDate
     *            the birth date
     * @param petType
     *            the pet type
     *
     * @return the pet
     */
    @NonNull
    public Pet findOrCreate(@NonNull String name, @Nullable LocalDate birthDate, @NonNull String petType) {
        Pet pet = findOne(Pet.class, "select p from Pet p where p.name = ?1", name);

        if (pet == null) {
            pet = create(name, birthDate, petType);
        }

        return pet;
    }

    /**
     * Create.
     *
     * @param name
     *            the name
     * @param birthDate
     *            the birth date
     * @param petType
     *            the pet type
     *
     * @return the pet
     */
    @NonNull
    public Pet create(@NonNull String name, @Nullable LocalDate birthDate, @NonNull String petType) {
        Owner owner = ownerData.create("Pet Owner");
        return create(owner, name, birthDate, petType);
    }

    /**
     * Create.
     *
     * @param owner
     *            the owner
     * @param name
     *            the name
     * @param birthDate
     *            the birth date
     * @param petType
     *            the pet type
     *
     * @return the pet
     */
    @NonNull
    public Pet create(@NonNull Owner owner, @NonNull String name, @Nullable LocalDate birthDate,
            @NonNull String petType) {
        PetType type = findOrCreatePetType(petType);

        Pet pet = new Pet();
        owner.addPet(pet);
        pet.setName(name);
        pet.setBirthDate(birthDate);
        pet.setType(type);

        db.save(pet);
        return pet;
    }

    /**
     * Find or create pet type.
     *
     * @param petType
     *            the pet type
     *
     * @return the pet type
     */
    @NonNull
    PetType findOrCreatePetType(@NonNull String petType) {
        PetType type = findOne(PetType.class, "select t from PetType t where t.name = ?1", petType);

        if (type == null) {
            type = createType(petType);
        }

        return type;
    }

    /**
     * Create type.
     *
     * @param name
     *            the name
     *
     * @return the pet type
     */
    @NonNull
    PetType createType(@NonNull String name) {
        PetType type = new PetType();
        type.setName(name);
        db.save(type);
        return type;
    }
}
