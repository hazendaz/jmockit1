/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.jvmConstants.ConstantPoolTypes.FLOAT;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class FloatItem.
 */
public final class FloatItem extends IntValueItem {
    /**
     * Instantiates a new float item.
     *
     * @param index
     *            the index
     */
    public FloatItem(@NonNegative int index) {
        super(index);
        type = FLOAT;
    }

    /**
     * Instantiates a new float item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    FloatItem(@NonNegative int index, @NonNull FloatItem item) {
        super(index, item);
    }

    /**
     * Sets the value of this item.
     *
     * @param value
     *            the value
     */
    public void set(float value) {
        int intValue = Float.floatToRawIntBits(value);
        setValue(intValue);
    }
}
