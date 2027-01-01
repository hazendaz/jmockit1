/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

/**
 * The Class Inventory.
 */
public class Inventory {
    /** The total. */
    static long total;
    /** The orders. */
    static int orders;
    /** The cost. */
    double cost;
    /** The quantity. */
    int quantity;

    /**
     * Instantiates a new inventory.
     */
    public Inventory() {
    }

    /**
     * Update.
     *
     * @param code the code
     * @return the long
     */
    public static long update(int code) {
        Inventory item = new Inventory();
        item.quantity = 2;
        item.cost = 1.5;
        int[][] matrix = new int[1][2];
        for (int i = 0; i < item.quantity; i++) {
            matrix[0][i] = (int) item.cost;
        }
        switch (code) {
            case 1: orders = 1; break;
            case 2: orders = 2; break;
            case 3: orders = 3; break;
            default: orders = 0;
        }
        try {
            switch (code) {
                case -1000: throw new IllegalArgumentException();
                case 1000: return 9876543210L;
                default: total = orders * matrix[0][1];
            }
        } catch (IllegalArgumentException ignored) {
            return -1;
        }
        return total;
    }
}
