/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package tutorial.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import java.math.BigDecimal;

/**
 * The Class EntityX.
 */
@Entity
public class EntityX {
    /** The id. */
    @Id
    @GeneratedValue
    private int id;
    /** The some property. */
    @Column(length = 20, nullable = false)
    private String someProperty;
    /** The customer email. */
    @Column(length = 100)
    private String customerEmail;
    /** The total. */
    @Column(precision = 15, scale = 2)
    private BigDecimal total;

    /**
     * Instantiates a new entity x.
     */
    public EntityX() {
    }

    /**
     * Instantiates a new entity x.
     *
     * @param type
     *            the type
     * @param code
     *            the code
     * @param customerEmail
     *            the customer email
     */
    public EntityX(int type, String code, String customerEmail) {
        this.customerEmail = customerEmail;
        someProperty = "abc";
    }

    /**
     * Gets the id.
     *
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the some property.
     *
     * @return the some property
     */
    public String getSomeProperty() {
        return someProperty;
    }

    /**
     * Sets the some property.
     *
     * @param someProperty
     *            the some property
     */
    public void setSomeProperty(String someProperty) {
        this.someProperty = someProperty;
    }

    /**
     * Gets the customer email.
     *
     * @return the customer email
     */
    public String getCustomerEmail() {
        return customerEmail;
    }

    /**
     * Sets the customer email.
     *
     * @param customerEmail
     *            the customer email
     */
    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    /**
     * Gets the total.
     *
     * @return the total
     */
    public BigDecimal getTotal() {
        return total;
    }

    /**
     * Sets the total.
     *
     * @param total
     *            the total
     */
    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
