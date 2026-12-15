/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class PackageItem.
 */
public final class PackageItem extends Item {
    /** The str val. */
    @NonNull
    @SuppressWarnings("NullableProblems")
    String strVal;

    /**
     * Instantiates a new package item.
     */
    PackageItem() {
        super(0);
        strVal = "";
    }

    /**
     * Instantiates a new package item.
     *
     * @param index
     *            the index
     * @param type
     *            the type
     * @param strVal
     *            the str val
     */
    public PackageItem(@NonNegative int index, int type, @NonNull String strVal) {
        super(index);
        set(type, strVal);
    }

    /**
     * Instantiates a new package item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    PackageItem(@NonNegative int index, @NonNull PackageItem item) {
        super(index, item);
        strVal = item.strVal;
    }

    /**
     * Gets the value.
     *
     * @return the value
     */
    @NonNull
    public String getValue() {
        return strVal;
    }

    /**
     * Sets this package name value.
     *
     * @param type
     *            the type
     * @param strVal
     *            the str val
     */
    void set(int type, @NonNull String strVal) {
        this.type = type;
        this.strVal = strVal;
        setHashCode(strVal.hashCode());
    }

    @Override
    boolean isEqualTo(@NonNull Item item) {
        return ((PackageItem) item).strVal.equals(strVal);
    }
}
