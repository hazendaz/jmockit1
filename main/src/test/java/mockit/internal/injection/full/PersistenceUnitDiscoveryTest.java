/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * The Class PersistenceUnitDiscoveryTest.
 */
final class PersistenceUnitDiscoveryTest {
    /**
     * The Class Descriptor.
     */
    static final class Descriptor extends ByteArrayInputStream {
        /** The closed. */
        boolean closed;

        /**
         * Instantiates a new descriptor.
         *
         * @param xml
         *            the xml
         */
        Descriptor(String xml) {
            super(xml.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    /**
     * Instantiates a new persistence unit discovery test.
     */
    PersistenceUnitDiscoveryTest() {
    }

    /**
     * Reads one namespaced unit and closes descriptor.
     */
    @Test
    void readsOneNamespacedUnitAndClosesDescriptor() {
        Descriptor xml = new Descriptor(
                "<p:persistence xmlns:p='urn:jpa'>" + "<p:persistence-unit name='orders'/></p:persistence>");
        assertEquals("orders", PersistenceUnitDiscovery.read(xml));
        assertTrue(xml.closed);
    }

    /**
     * Reports ambiguity instead of selecting last unit.
     */
    @Test
    void reportsAmbiguityInsteadOfSelectingLastUnit() {
        Descriptor xml = new Descriptor(
                "<persistence><persistence-unit name='one'/>" + "<persistence-unit name='two'/></persistence>");
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> PersistenceUnitDiscovery.read(xml));
        assertTrue(failure.getMessage().contains("[one, two]"));
        assertTrue(xml.closed);
    }

    /**
     * Reports parse failure and closes descriptor.
     */
    @Test
    void reportsParseFailureAndClosesDescriptor() {
        Descriptor xml = new Descriptor("<persistence>");
        assertNotNull(assertThrows(IllegalStateException.class, () -> PersistenceUnitDiscovery.read(xml)).getCause());
        assertTrue(xml.closed);
    }
}
