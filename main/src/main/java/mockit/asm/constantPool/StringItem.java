/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class StringItem.
 */
public final class StringItem extends Item {
    /** The str val. */
    @NonNull
    @SuppressWarnings("NullableProblems")
    String strVal;

    /**
     * Instantiates a new string item.
     */
    StringItem() {
        super(0);
        strVal = "";
    }

    /**
     * Instantiates a new string item.
     *
     * @param index
     *            the index
     * @param type
     *            the type
     * @param strVal
     *            the str val
     */
    public StringItem(@NonNegative int index, int type, @NonNull String strVal) {
        super(index);
        set(type, strVal);
    }

    /**
     * Instantiates a new string item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    StringItem(@NonNegative int index, @NonNull StringItem item) {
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
     * Sets this string item value.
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
        return ((StringItem) item).strVal.equals(strVal);
    }
}
