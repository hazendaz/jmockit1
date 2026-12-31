/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

import java.io.IOException;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Sealed fixture with a record implementation.
 */
public sealed interface Pricing permits Rate {
    /**
     * Evaluates a rate in the caller's class loader.
     *
     * @param option the selected rate
     * @return the quoted amount
     * @throws IOException if the selected rate is unavailable
     */
    static int quote(int option) throws IOException {
        return new Rate(List.of(10, 20, 30)).amount(option);
    }
}

/**
 * A generic record component captured through a lambda.
 *
 * @param rates the available amounts
 */
record Rate(List<Integer> rates) implements Pricing {
    /**
     * Exercises switch targets, a local handler and an escaping checked exception.
     *
     * @param option the selected rate
     * @return the selected amount or a fallback for an invalid option
     * @throws IOException if the rate is unavailable
     */
    int amount(int option) throws IOException {
        IntUnaryOperator select = index -> rates.get(index);
        try {
            return switch (option) {
                case 0 -> select.applyAsInt(0);
                case 1 -> select.applyAsInt(1);
                case 2 -> select.applyAsInt(2);
                case 3 -> throw new IOException("unavailable");
                default -> throw new IllegalArgumentException();
            };
        } catch (IllegalArgumentException invalid) {
            return -1;
        }
    }
}
