/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.types.JavaType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TypeOrMemberItem.
 */
public class TypeOrMemberItem extends Item {
    /** The name. */
    @NonNull
    String name;
    /** The desc. */
    @NonNull
    String desc;
    /** The arg size. */
    @NonNegative
    private int argSize;

    /**
     * Instantiates a new type or member item.
     *
     * @param index
     *            the index
     */
    TypeOrMemberItem(@NonNegative int index) {
        super(index);
        name = desc = "";
    }

    /**
     * Instantiates a new type or member item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    TypeOrMemberItem(@NonNegative int index, @NonNull TypeOrMemberItem item) {
        super(index, item);
        name = item.name;
        desc = item.desc;
    }

    /**
     * Gets the name.
     *
     * @return the name
     */
    @NonNull
    public String getName() {
        return name;
    }

    /**
     * Gets the desc.
     *
     * @return the desc
     */
    @NonNull
    public String getDesc() {
        return desc;
    }

    /**
     * Sets the name and type descriptor of this item, and computes its hashcode.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     * @param hashCodeMultiplier
     *            the hash code multiplier
     */
    final void setValuesAndHashcode(@NonNull String name, @NonNull String desc, @NonNegative int hashCodeMultiplier) {
        this.name = name;
        this.desc = desc;
        setHashCode(hashCodeMultiplier * name.hashCode() * desc.hashCode());
    }

    @Override
    boolean isEqualTo(@NonNull Item item) {
        return isEqualTo((TypeOrMemberItem) item);
    }

    /**
     * Is equal to.
     *
     * @param item
     *            the item
     *
     * @return true, if successful
     */
    final boolean isEqualTo(@NonNull TypeOrMemberItem item) {
        return item.name.equals(name) && item.desc.equals(desc);
    }

    /**
     * Recovers the stack size variation from this constant pool item, computing and storing it if needed. The
     * {@link #argSize} field stores the sizes of the arguments and of the return value corresponding to
     * <code>desc</code>.
     *
     * @param methodDesc
     *            the method desc
     *
     * @return the int
     */
    @NonNegative
    public final int getArgSizeComputingIfNeeded(@NonNull String methodDesc) {
        int thisArgSize = argSize;

        if (thisArgSize == 0) {
            thisArgSize = JavaType.getArgumentsAndReturnSizes(methodDesc);
            argSize = thisArgSize;
        }

        return thisArgSize;
    }
}
