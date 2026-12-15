/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.jvmConstants.ConstantPoolTypes.LONG;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class LongItem.
 */
public final class LongItem extends LongValueItem {
    /**
     * Instantiates a new long item.
     *
     * @param index
     *            the index
     */
    public LongItem(@NonNegative int index) {
        super(index);
        type = LONG;
    }

    /**
     * Instantiates a new long item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    LongItem(@NonNegative int index, @NonNull LongItem item) {
        super(index, item);
    }
}
