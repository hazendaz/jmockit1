/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.visits;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;

import java.util.Date;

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
    @Temporal(TemporalType.TIMESTAMP)
    private Date date;

    /** The description. */
    @NotNull
    private String description;

    /** The pet. */
    @NotNull
    @ManyToOne
    @JoinColumn(name = "petId")
    private Pet pet;

    /**
     * Creates a new instance of Visit for the current date.
     */
    public Visit() {
        date = new Date();
    }

    /**
     * Gets the date.
     *
     * @return the date
     */
    public Date getDate() {
        return date;
    }

    /**
     * Sets the date.
     *
     * @param date
     *            the date
     */
    public void setDate(Date date) {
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
