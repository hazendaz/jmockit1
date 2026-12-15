/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.vets;

import edu.umd.cs.findbugs.annotations.Nullable;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.transaction.Transactional;

import java.util.List;

/**
 * An application service class that handles {@link Vet}-related operations from the vet screen.
 */
@Named
@Transactional
@ViewScoped
public class VetScreen {
    /** The vet maintenance. */
    @Inject
    private VetMaintenance vetMaintenance;
    /** The vets. */
    @Nullable
    private List<Vet> vets;

    /**
     * Instantiates a new vet screen.
     */
    public VetScreen() {
    }

    /**
     * Gets the vets.
     *
     * @return the vets
     */
    @Nullable
    public List<Vet> getVets() {
        return vets;
    }

    /**
     * Show vet list.
     */
    public void showVetList() {
        vets = vetMaintenance.findAll();
    }
}
