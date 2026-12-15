/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.owners;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

import petclinic.pets.Pet;
import petclinic.util.Person;

/**
 * A pet owner.
 */
@Entity
public class Owner extends Person {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The address. */
    private String address;
    /** The city. */
    private String city;
    /** The telephone. */
    @NotNull
    private String telephone;

    /** The pets. */
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "owner")
    @OrderBy("name")
    private final List<Pet> pets = new ArrayList<>();

    /**
     * Instantiates a new owner.
     */
    public Owner() {
    }

    /**
     * Gets the address.
     *
     * @return the address
     */
    public String getAddress() {
        return address;
    }

    /**
     * Sets the address.
     *
     * @param address
     *            the address
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * Gets the city.
     *
     * @return the city
     */
    public String getCity() {
        return city;
    }

    /**
     * Sets the city.
     *
     * @param city
     *            the city
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * Gets the telephone.
     *
     * @return the telephone
     */
    public String getTelephone() {
        return telephone;
    }

    /**
     * Sets the telephone.
     *
     * @param telephone
     *            the telephone
     */
    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    /**
     * Gets the pets.
     *
     * @return the pets
     */
    public List<Pet> getPets() {
        return pets;
    }

    /**
     * Add pet.
     *
     * @param pet
     *            the pet
     */
    public void addPet(@NonNull Pet pet) {
        pets.add(pet);
        pet.setOwner(this);
    }

    /**
     * Return the Pet with the given name, or null if none found for this Owner.
     *
     * @param name
     *            the name
     *
     * @return the pet
     */
    @Nullable
    public Pet getPet(@NonNull String name) {
        return pets.stream().filter(pet -> pet.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }
}
