/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.coverage;

/**
 * The Class StandaloneProgram.
 */
public final class StandaloneProgram {
    /**
     * Instantiates a new standalone program.
     */
    private StandaloneProgram() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Main.
     *
     * @param args
     *            the args
     */
    public static void main(String[] args) {
        if (args.length > 0) {
            System.out.println(args[0]);
        }
        System.out.println("ran");
    }
}
