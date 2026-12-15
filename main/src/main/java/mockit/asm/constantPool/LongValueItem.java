/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class LongValueItem.
 */
public class LongValueItem extends Item {
    /**
     * Value of this item, for a long item.
     */
    long longVal;

    /**
     * Instantiates a new long value item.
     *
     * @param index
     *            the index
     */
    LongValueItem(@NonNegative int index) {
        super(index);
    }

    /**
     * Instantiates a new long value item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    LongValueItem(@NonNegative int index, @NonNull LongValueItem item) {
        super(index, item);
        longVal = item.longVal;
    }

    /**
     * Sets the value.
     *
     * @param value
     *            the value
     */
    public final void setValue(long value) {
        longVal = value;
        setHashCode((int) value);
    }

    @Override
    final boolean isEqualTo(@NonNull Item item) {
        return ((LongValueItem) item).longVal == longVal;
    }
}
