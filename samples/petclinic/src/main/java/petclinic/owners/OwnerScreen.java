/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.owners;

import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.transaction.Transactional;

import java.util.List;

/**
 * An application service class that handles {@link Owner}-related operations from the owner screen.
 */
@Named
@Transactional
@ViewScoped
public class OwnerScreen {
    /** The owner maintenance. */
    @Inject
    private OwnerMaintenance ownerMaintenance;
    /** The last name. */
    @Nullable
    private String lastName;
    /** The owners. */
    @Nullable
    private List<Owner> owners;
    /** The owner. */
    @Nullable
    private Owner owner;

    /**
     * Instantiates a new owner screen.
     */
    public OwnerScreen() {
    }

    /**
     * Gets the last name.
     *
     * @return the last name
     */
    @Nullable
    public String getLastName() {
        return lastName;
    }

    /**
     * Sets the last name.
     *
     * @param lastName
     *            the last name
     */
    public void setLastName(@Nullable String lastName) {
        this.lastName = lastName;
    }

    /**
     * Gets the owner.
     *
     * @return the owner
     */
    @Nullable
    public Owner getOwner() {
        return owner;
    }

    /**
     * Gets the owners.
     *
     * @return the owners
     */
    @Nullable
    public List<Owner> getOwners() {
        return owners;
    }

    /**
     * Find owners.
     */
    public void findOwners() {
        if (lastName == null) {
            lastName = "";
        }

        owners = ownerMaintenance.findByLastName(lastName);
    }

    /**
     * Request new owner.
     */
    public void requestNewOwner() {
        owner = new Owner();
    }

    /**
     * Select owner.
     *
     * @param ownerId
     *            the owner id
     */
    public void selectOwner(int ownerId) {
        owner = ownerMaintenance.findById(ownerId);
    }

    /**
     * Create or update owner.
     */
    public void createOrUpdateOwner() {
        assert owner != null;
        ownerMaintenance.createOrUpdate(owner);
    }
}
