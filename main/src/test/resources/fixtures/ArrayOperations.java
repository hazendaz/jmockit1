/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The Annotation Dimensions.
 */
@Retention(RetentionPolicy.RUNTIME)
@interface Dimensions {
    /**
     * Offset.
     *
     * @return the byte
     */
    byte offset();
    /**
     * Limit.
     *
     * @return the short
     */
    short limit();
    /**
     * Enabled.
     *
     * @return true, if successful
     */
    boolean enabled();
    /**
     * Unit.
     *
     * @return the char
     */
    char unit();
    /**
     * Bytes.
     *
     * @return the byte[]
     */
    byte[] bytes();
    /**
     * Flags.
     *
     * @return the boolean[]
     */
    boolean[] flags();
    /**
     * Symbols.
     *
     * @return the char[]
     */
    char[] symbols();
    /**
     * Shorts.
     *
     * @return the short[]
     */
    short[] shorts();
    /**
     * Longs.
     *
     * @return the long[]
     */
    long[] longs();
    /**
     * Floats.
     *
     * @return the float[]
     */
    float[] floats();
    /**
     * Doubles.
     *
     * @return the double[]
     */
    double[] doubles();
}

/**
 * The Class ArrayOperations.
 */
@Dimensions(offset = -1, limit = 300, enabled = true, unit = 'm',
        bytes = { -1, 2 }, flags = { true, false }, symbols = { 'A', 'B' }, shorts = { 3, 4 },
        longs = { 5L, 6L }, floats = { 1.5f, 2.5f }, doubles = { 7.5, 8.5 })
public class ArrayOperations {
    /**
     * Instantiates a new array operations.
     */
    public ArrayOperations() {
    }

    /**
     * Calculate.
     *
     * @param forward the forward
     * @return the long
     */
    public static long calculate(boolean forward) {
        int[][] indices = new int[2][3];
        long[] totals = new long[2];
        int index = forward ? 1 : 0;
        long old = totals[index]++;
        int next = ++indices[index][1];
        Object[] values = forward ? new String[2] : new Number[3];
        Object[][] matrix = forward ? new String[2][2] : new Object[1][1];
        return old + totals[index] + next + values.length + matrix.length;
    }

    /**
     * Lengths.
     *
     * @param flags the flags
     * @param bytes the bytes
     * @param symbols the symbols
     * @param shorts the shorts
     * @param longs the longs
     * @param floats the floats
     * @param doubles the doubles
     * @return the int
     */
    public static int lengths(boolean[] flags, byte[] bytes, char[] symbols, short[] shorts,
            long[] longs, float[] floats, double[] doubles) {
        return flags.length + bytes.length + symbols.length + shorts.length + longs.length + floats.length
                + doubles.length;
    }

    /**
     * Primitive arrays.
     *
     * @return the int
     */
    public static int primitiveArrays() {
        return lengths(new boolean[1], new byte[2], new char[3], new short[4], new long[5], new float[6], new double[7]);
    }
}
