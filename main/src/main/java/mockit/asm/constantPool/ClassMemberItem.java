/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ClassMemberItem.
 */
public final class ClassMemberItem extends TypeOrMemberItem {
    /** The owner. */
    @NonNull
    String owner;

    /**
     * Instantiates a new class member item.
     *
     * @param index
     *            the index
     */
    public ClassMemberItem(@NonNegative int index) {
        super(index);
        owner = "";
    }

    /**
     * Instantiates a new class member item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    ClassMemberItem(@NonNegative int index, @NonNull ClassMemberItem item) {
        super(index, item);
        owner = item.owner;
    }

    /**
     * Sets the values of this field/method item.
     *
     * @param type
     *            the type
     * @param owner
     *            the owner
     * @param name
     *            the name
     * @param desc
     *            the desc
     */
    public void set(int type, @NonNull String owner, @NonNull String name, @NonNull String desc) {
        this.type = type;
        this.owner = owner;
        setValuesAndHashcode(name, desc, owner.hashCode());
    }

    @Override
    boolean isEqualTo(@NonNull Item item) {
        ClassMemberItem other = (ClassMemberItem) item;
        return other.owner.equals(owner) && isEqualTo(other);
    }
}
