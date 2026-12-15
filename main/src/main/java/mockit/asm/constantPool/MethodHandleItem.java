/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import static mockit.asm.jvmConstants.ConstantPoolTypes.HANDLE_BASE;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.util.MethodHandle;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class MethodHandleItem.
 */
public final class MethodHandleItem extends Item {
    /** The method handle. */
    private MethodHandle methodHandle;

    /**
     * Instantiates a new method handle item.
     *
     * @param index
     *            the index
     */
    public MethodHandleItem(@NonNegative int index) {
        super(index);
        type = HANDLE_BASE;
    }

    /**
     * Instantiates a new method handle item.
     *
     * @param index
     *            the index
     * @param item
     *            the item
     */
    MethodHandleItem(@NonNegative int index, @NonNull MethodHandleItem item) {
        super(index, item);
        methodHandle = item.methodHandle;
    }

    /**
     * Sets the type and hash code of this method handle item.
     *
     * @param methodHandle
     *            the method handle
     */
    public void set(@NonNull MethodHandle methodHandle) {
        this.methodHandle = methodHandle;
        type = HANDLE_BASE;
        setHashCode(methodHandle.hashCode());
        type = HANDLE_BASE + methodHandle.tag;
    }

    @Override
    boolean isEqualTo(@NonNull Item item) {
        return ((MethodHandleItem) item).methodHandle.equals(methodHandle);
    }
}
