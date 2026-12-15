/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TypeTableItem.
 */
abstract class TypeTableItem extends Item {
    /**
     * Defines constants for {@link #NORMAL normal}, {@link #UNINIT uninitialized}, and {@link #MERGED merged} special
     * item types stored in the {@linkplain ConstantPoolGeneration#typeTable constant pool's type table}, instead of the
     * constant pool, in order to avoid clashes with normal constant pool items in the
     * {@linkplain ConstantPoolGeneration#items constant pool's hash table}.
     */
    interface SpecialType {
        /** The normal. */
        int NORMAL = 30;
        /** The uninit. */
        int UNINIT = 31;
        /** The merged. */
        int MERGED = 32;
    }

    /** The type desc. */
    @NonNull
    String typeDesc;

    /**
     * Instantiates a new type table item.
     */
    TypeTableItem() {
        super(0);
        typeDesc = "";
    }

    /**
     * Instantiates a new type table item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    TypeTableItem(@NonNegative int index, @NonNull TypeTableItem item) {
        super(index, item);
        typeDesc = item.typeDesc;
    }
}
