/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.pets;

import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import petclinic.util.BaseEntity;

/**
 * The type of a {@link Pet} (for example, "Dog").
 */
@Entity
public class PetType extends BaseEntity {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The name. */
    @NotNull
    @Size(min = 1)
    private String name;

    /**
     * Instantiates a new pet type.
     */
    public PetType() {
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
