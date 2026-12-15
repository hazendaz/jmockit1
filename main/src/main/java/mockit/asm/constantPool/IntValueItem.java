/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class IntValueItem.
 */
class IntValueItem extends Item {
    /**
     * Value of this item, for an integer item.
     */
    int intVal;

    /**
     * Instantiates a new int value item.
     *
     * @param index
     *            the index
     */
    IntValueItem(@NonNegative int index) {
        super(index);
    }

    /**
     * Instantiates a new int value item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    IntValueItem(@NonNegative int index, @NonNull IntValueItem item) {
        super(index, item);
        intVal = item.intVal;
    }

    /**
     * Sets the value.
     *
     * @param value
     *            the value
     */
    public final void setValue(int value) {
        intVal = value;
        setHashCode(value);
    }

    @Override
    final boolean isEqualTo(@NonNull Item item) {
        return ((IntValueItem) item).intVal == intVal;
    }
}
