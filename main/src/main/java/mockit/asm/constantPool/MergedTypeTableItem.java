/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.constantPool.TypeTableItem.SpecialType.MERGED;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class MergedTypeTableItem.
 */
final class MergedTypeTableItem extends TypeTableItem {
    /** The type1. */
    private int type1;
    /** The type2. */
    private int type2;
    /** The common super type index. */
    @NonNegative
    int commonSuperTypeIndex;

    /**
     * Instantiates a new merged type table item.
     */
    MergedTypeTableItem() {
        type = MERGED;
    }

    /**
     * Instantiates a new merged type table item.
     *
     * @param item
     *            the item
     */
    MergedTypeTableItem(@NonNull MergedTypeTableItem item) {
        super(0, item);
        type1 = item.type1;
        type2 = item.type2;
        commonSuperTypeIndex = item.commonSuperTypeIndex;
    }

    /**
     * Sets the types of this merged type table item.
     *
     * @param type1
     *            index of an internal name in the type table.
     * @param type2
     *            index of an internal name in the type table.
     */
    void set(@NonNegative int type1, @NonNegative int type2) {
        this.type1 = type1;
        this.type2 = type2;
        setHashCode(type1 + type2);
    }

    @Override
    boolean isEqualTo(@NonNull Item item) {
        MergedTypeTableItem other = (MergedTypeTableItem) item;
        return other.type1 == type1 && other.type2 == type2;
    }
}
