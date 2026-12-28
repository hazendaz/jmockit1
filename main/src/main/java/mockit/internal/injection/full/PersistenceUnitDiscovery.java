/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * The Class PersistenceUnitDiscovery.
 */
final class PersistenceUnitDiscovery {
    /**
     * Instantiates a new persistence unit discovery.
     */
    private PersistenceUnitDiscovery() {
    }

    /**
     * Default unit.
     *
     * @return the string
     */
    static String defaultUnit() {
        return read(PersistenceUnitDiscovery.class.getResourceAsStream("/META-INF/persistence.xml"));
    }

    /**
     * Read.
     *
     * @param descriptor
     *            the descriptor
     *
     * @return the string
     */
    static String read(InputStream descriptor) {
        if (descriptor == null) {
            // Preserve provider-specific discovery when there is no descriptor.
            return "<unknown>";
        }

        List<String> units = new ArrayList<>();
        try (InputStream xml = descriptor) {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.newSAXParser().parse(xml, new DefaultHandler() {
                @Override
                public void startElement(String uri, String localName, String qName, Attributes attributes)
                        throws SAXException {
                    if ("persistence-unit".equals(localName)) {
                        String name = attributes.getValue("name");
                        if (name == null || name.isBlank()) {
                            throw new SAXException("Missing persistence-unit name");
                        }
                        units.add(name);
                    }
                }
            });
        } catch (ParserConfigurationException | SAXException | IOException failure) {
            throw new IllegalStateException("Cannot read META-INF/persistence.xml", failure);
        }

        if (units.size() != 1) {
            throw new IllegalStateException("Specify unitName explicitly. Expected one persistence unit in "
                    + "META-INF/persistence.xml but found " + units);
        }
        return units.get(0);
    }
}
