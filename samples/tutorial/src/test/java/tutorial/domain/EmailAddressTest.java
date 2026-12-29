/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package tutorial.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.SimpleEmail;
import org.junit.jupiter.api.Test;

/** Exercise the real mail provider without sending a message. */
class EmailAddressTest {
    /**
     * Instantiates a new email address test.
     */
    EmailAddressTest() {
    }

    /**
     * Validates recipients before sending.
     *
     * @throws EmailException
     *             the email exception
     */
    @Test
    void validatesRecipientsBeforeSending() throws EmailException {
        SimpleEmail email = new SimpleEmail();
        email.addTo("customer@example.org");
        assertEquals("customer@example.org", email.getToAddresses().get(0).getAddress());
        assertThrows(EmailException.class, () -> email.addTo("invalid address"));
        assertEquals(1, email.getToAddresses().size());
    }
}
