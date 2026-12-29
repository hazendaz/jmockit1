/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

public sealed class Invoice permits Invoice.Special {
    public static final class Special extends Invoice {}

    private final int amount;
    public boolean completed;

    public Invoice() {
        this(12);
        completed = true;
    }

    public Invoice(int amount) {
        this.amount = amount;
    }

    public int divide(int divisor) {
        try {
            return divisor < 0 ? -1 : amount / divisor;
        } catch (ArithmeticException ignored) {
            return 0;
        }
    }
}
