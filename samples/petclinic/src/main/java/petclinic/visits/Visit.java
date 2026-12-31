/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.visits;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.ZoneId;

import petclinic.pets.Pet;
import petclinic.util.BaseEntity;

/**
 * A visit from a pet and its owner to the clinic.
 */
@Entity
public class Visit extends BaseEntity {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /** The date. */
    @NotNull
    private LocalDateTime date;

    /** The description. */
    @NotNull
    private String description;

    /** The pet. */
    @NotNull
    @ManyToOne
    @JoinColumn(name = "petId")
    private Pet pet;

    /**
     * Creates a new instance of Visit for the current local date and time.
     */
    public Visit() {
        date = LocalDateTime.now(ZoneId.systemDefault());
    }

    /**
     * Gets the date.
     *
     * @return the date
     */
    public LocalDateTime getDate() {
        return date;
    }

    /**
     * Sets the date.
     *
     * @param date
     *            the date
     */
    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    /**
     * Gets the description.
     *
     * @return the description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Sets the description.
     *
     * @param description
     *            the description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Gets the pet.
     *
     * @return the pet
     */
    public Pet getPet() {
        return pet;
    }

    /**
     * Sets the pet.
     *
     * @param pet
     *            the pet
     */
    public void setPet(Pet pet) {
        this.pet = pet;
    }
}
