/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

/**
 * The Class BranchProgram.
 */
public class BranchProgram {
    /** The left. */
    private static int left;
    /** The right. */
    private static int right;

    /**
     * Instantiates a new branch program.
     */
    public BranchProgram() {
    }

    /**
     * Main.
     *
     * @param args the args
     */
    public static void main(String[] args) {
        if (Boolean.getBoolean("enabled") && Boolean.getBoolean("left")) {
            left = 1;
            System.out.println(left);
        } else {
            right = 2;
            System.out.println(right);
        }
    }
}
