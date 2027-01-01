/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package tutorial.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static tutorial.persistence.Database.find;
import static tutorial.persistence.Database.persist;
import static tutorial.persistence.Database.remove;

import java.math.BigDecimal;
import java.util.List;

import mockit.Expectations;
import mockit.Mocked;
import mockit.Tested;
import mockit.Verifications;

import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.SimpleEmail;
import org.junit.jupiter.api.Test;

import tutorial.persistence.Database;

/**
 * The Class MyBusinessServiceTest.
 */
public class MyBusinessServiceTest {

    /** The data. */
    @Tested
    EntityX data = new EntityX(1, "abc", "someone@somewhere.com");

    /** The business service. */
    @Tested(fullyInitialized = true)
    MyBusinessService businessService;

    /** The any email. */
    @Mocked
    SimpleEmail anyEmail;

    /**
     * Instantiates a new my business service test.
     */
    public MyBusinessServiceTest() {
    }

    /**
     * Do business operation xyz.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void doBusinessOperationXyz() throws Exception {
        EntityX existingItem = new EntityX(1, "AX5", "abc@xpta.net");
        existingItem.setSomeProperty(data.getSomeProperty());
        persist(existingItem);
        int existingId = existingItem.getId();
        try {
            assertSame(existingItem, find(EntityX.class, existingId));
            businessService.doBusinessOperationXyz();
        } finally {
            remove(existingItem);
        }
        assertNull(find(EntityX.class, existingId));
        assertNotEquals(0, data.getId());
        assertEquals(new BigDecimal("12.30"), data.getTotal());
        new Verifications() {
            {
                anyEmail.send();
                times = 1;
            }
        };
    }

    /**
     * Do business operation xyz with invalid email address.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void doBusinessOperationXyzWithInvalidEmailAddress() throws Exception {
        String email = "invalid address";
        data.setCustomerEmail(email);
        new Expectations() {
            {
                anyEmail.addTo(email);
                result = new EmailException();
            }
        };

        assertThrows(EmailException.class, () -> {
            businessService.doBusinessOperationXyz();
        });
    }

    /**
     * Notification includes the matching item total.
     *
     * @param database
     *            the database
     *
     * @throws EmailException
     *             the email exception
     */
    @Test
    void notificationIncludesTheMatchingItemTotal(@Mocked Database database) throws EmailException {
        EntityX item = new EntityX();
        item.setSomeProperty(data.getSomeProperty());
        item.setTotal(new BigDecimal("42.50"));
        new Expectations() {
            {
                find(anyString, data.getSomeProperty());
                result = List.of(item);
            }
        };

        businessService.doBusinessOperationXyz();

        new Verifications() {
            {
                anyEmail.setMsg("abc Total: 42.50");
                times = 1;
            }
        };
    }
}
