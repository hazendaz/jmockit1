/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

/**
 * The Class Invoice.
 */
public sealed class Invoice permits Invoice.Special {
    /**
     * The Class Special.
     */
    public static final class Special extends Invoice {

        /**
         * Instantiates a new special.
         */
        public Special() {
        }}

    /** The amount. */
    private final int amount;
    /** The completed. */
    public boolean completed;

    /**
     * Instantiates a new invoice.
     */
    public Invoice() {
        this(12);
        completed = true;
    }

    /**
     * Instantiates a new invoice.
     *
     * @param amount the amount
     */
    public Invoice(int amount) {
        this.amount = amount;
    }

    /**
     * Divide.
     *
     * @param divisor the divisor
     * @return the int
     */
    public int divide(int divisor) {
        try {
            return divisor < 0 ? -1 : amount / divisor;
        } catch (ArithmeticException ignored) {
            return 0;
        }
    }
}
