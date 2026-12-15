/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.vets;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;

import java.util.ArrayList;
import java.util.List;

import petclinic.util.Person;

/**
 * A veterinarian.
 */
@Entity
public class Vet extends Person {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The specialties. */
    @ManyToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinTable(joinColumns = @JoinColumn(name = "vetId"), inverseJoinColumns = @JoinColumn(name = "specialtyId"))
    @OrderBy("name")
    private final List<Specialty> specialties = new ArrayList<>();

    /**
     * Instantiates a new vet.
     */
    public Vet() {
    }

    /**
     * Gets the specialties.
     *
     * @return the specialties
     */
    public List<Specialty> getSpecialties() {
        return specialties;
    }

    /**
     * Gets the nr of specialties.
     *
     * @return the nr of specialties
     */
    public int getNrOfSpecialties() {
        return specialties.size();
    }
}
