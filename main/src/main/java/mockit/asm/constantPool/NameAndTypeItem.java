/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.jvmConstants.ConstantPoolTypes.NAME_TYPE;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class NameAndTypeItem.
 */
public final class NameAndTypeItem extends TypeOrMemberItem {
    /**
     * Instantiates a new name and type item.
     *
     * @param index
     *            the index
     */
    public NameAndTypeItem(@NonNegative int index) {
        super(index);
        type = NAME_TYPE;
    }

    /**
     * Instantiates a new name and type item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    NameAndTypeItem(@NonNegative int index, @NonNull NameAndTypeItem item) {
        super(index, item);
    }

    /**
     * Sets the name and type descriptor of this item.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     */
    public void set(@NonNull String name, @NonNull String desc) {
        setValuesAndHashcode(name, desc, 1);
    }
}
