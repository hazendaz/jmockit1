/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.util;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A person having a first and a last name.
 */
@MappedSuperclass
public class Person extends BaseEntity {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /** The first name. */
    @NotNull
    @Size(min = 1)
    protected String firstName;

    /** The last name. */
    @NotNull
    @Size(min = 1)
    protected String lastName;

    /**
     * Instantiates a new person.
     */
    public Person() {
    }

    /**
     * Gets the first name.
     *
     * @return the first name
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Sets the first name.
     *
     * @param firstName
     *            the first name
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /**
     * Gets the last name.
     *
     * @return the last name
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Sets the last name.
     *
     * @param lastName
     *            the last name
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }
}
