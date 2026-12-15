/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.vets;

import static java.util.Arrays.asList;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import petclinic.util.SUT;
import petclinic.util.TestUtil;

/**
 * Integration tests for {@link Vet}-related operations, at the application service level. Each test runs in a database
 * transaction that is rolled back at the end of the test.
 */
final class VetScreenTest {
    /** The vet data. */
    @TestUtil
    VetData vetData;
    /** The vet screen. */
    @SUT
    VetScreen vetScreen;

    /**
     * Instantiates a new vet screen test.
     */
    VetScreenTest() {
    }

    /**
     * Find vets.
     */
    @Test
    void findVets() {
        Vet vet2 = vetData.create("Helen Leary", "radiology");
        Vet vet0 = vetData.create("James Carter");
        Vet vet1 = vetData.create("Linda Douglas", "surgery", "dentistry");
        List<Vet> vetsInOrderOfLastName = asList(vet0, vet1, vet2);

        vetScreen.showVetList();
        List<Vet> vets = vetScreen.getVets();

        vets.retainAll(vetsInOrderOfLastName);
        assertEquals(vetsInOrderOfLastName, vets);

        Vet vetWithOneSpecialty = vets.get(2);
        assertEquals(1, vetWithOneSpecialty.getNrOfSpecialties());
        assertEquals("radiology", vetWithOneSpecialty.getSpecialties().get(0).getName());

        Vet vetWithSpecialties = vets.get(1);
        assertEquals(2, vetWithSpecialties.getNrOfSpecialties());

        vetData.refresh(vetWithSpecialties);
        List<Specialty> specialtiesInOrderOfName = vetWithSpecialties.getSpecialties();
        assertEquals("dentistry", specialtiesInOrderOfName.get(0).getName());
        assertEquals("surgery", specialtiesInOrderOfName.get(1).getName());
    }
}
