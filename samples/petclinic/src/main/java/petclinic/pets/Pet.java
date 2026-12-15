/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.pets;

import static jakarta.persistence.TemporalType.DATE;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Temporal;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import petclinic.owners.Owner;
import petclinic.util.BaseEntity;
import petclinic.visits.Visit;

/**
 * A pet.
 */
@Entity
public class Pet extends BaseEntity {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /** The owner. */
    @ManyToOne
    @JoinColumn(name = "ownerId")
    @NotNull
    private Owner owner;

    /** The name. */
    @NotNull
    private String name;

    /** The birth date. */
    @Temporal(DATE)
    private Date birthDate;

    /** The type. */
    @ManyToOne
    @JoinColumn(name = "typeId")
    @NotNull
    private PetType type;

    /** The visits. */
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "pet")
    @OrderBy("date desc")
    private final List<Visit> visits = new ArrayList<>();

    /**
     * Instantiates a new pet.
     */
    public Pet() {
    }

    /**
     * Gets the owner.
     *
     * @return the owner
     */
    public Owner getOwner() {
        return owner;
    }

    /**
     * Sets the owner.
     *
     * @param owner
     *            the owner
     */
    public void setOwner(Owner owner) {
        this.owner = owner;
    }

    /**
     * Gets the name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the name.
     *
     * @param name
     *            the name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Gets the birth date.
     *
     * @return the birth date
     */
    public Date getBirthDate() {
        return birthDate;
    }

    /**
     * Sets the birth date.
     *
     * @param birthDate
     *            the birth date
     */
    public void setBirthDate(Date birthDate) {
        this.birthDate = birthDate;
    }

    /**
     * Gets the type.
     *
     * @return the type
     */
    public PetType getType() {
        return type;
    }

    /**
     * Sets the type.
     *
     * @param type
     *            the type
     */
    public void setType(PetType type) {
        this.type = type;
    }

    /**
     * Gets the visits.
     *
     * @return the visits
     */
    public List<Visit> getVisits() {
        return visits;
    }

    /**
     * Add visit.
     *
     * @param visit
     *            the visit
     */
    public void addVisit(Visit visit) {
        visits.add(visit);
        visit.setPet(this);
    }
}
