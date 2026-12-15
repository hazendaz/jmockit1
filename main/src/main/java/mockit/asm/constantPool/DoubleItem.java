/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.jvmConstants.ConstantPoolTypes.DOUBLE;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class DoubleItem.
 */
public final class DoubleItem extends LongValueItem {
    /**
     * Instantiates a new double item.
     *
     * @param index
     *            the index
     */
    public DoubleItem(@NonNegative int index) {
        super(index);
        type = DOUBLE;
    }

    /**
     * Instantiates a new double item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    DoubleItem(@NonNegative int index, @NonNull DoubleItem item) {
        super(index, item);
    }

    /**
     * Sets the value of this item.
     *
     * @param value
     *            the value
     */
    public void set(double value) {
        long longValue = Double.doubleToRawLongBits(value);
        setValue(longValue);
    }
}
