/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.vets;

import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;

import petclinic.util.BaseEntity;

/**
 * A {@linkplain Vet Vet's} specialty (for example, "Dentistry").
 */
@Entity
public class Specialty extends BaseEntity {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The name. */
    @NotNull
    private String name;

    /**
     * Instantiates a new specialty.
     */
    public Specialty() {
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
}
