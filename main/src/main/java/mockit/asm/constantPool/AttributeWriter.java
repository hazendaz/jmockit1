/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.constantPool;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class AttributeWriter.
 */
public abstract class AttributeWriter {
    /** The cp. */
    @NonNull
    protected final ConstantPoolGeneration cp;

    /**
     * The index of the constant pool item that contains the name of the associated attribute.
     */
    @NonNegative
    protected int attributeIndex;

    /**
     * Instantiates a new attribute writer.
     *
     * @param cp
     *            the cp
     */
    protected AttributeWriter(@NonNull ConstantPoolGeneration cp) {
        this.cp = cp;
    }

    /**
     * Instantiates a new attribute writer.
     *
     * @param cp
     *            the cp
     * @param attributeName
     *            the attribute name
     */
    protected AttributeWriter(@NonNull ConstantPoolGeneration cp, @NonNull String attributeName) {
        this.cp = cp;
        setAttribute(attributeName);
    }

    /**
     * Sets the attribute.
     *
     * @param attributeName
     *            the attribute name
     */
    protected final void setAttribute(@NonNull String attributeName) {
        attributeIndex = cp.newUTF8(attributeName);
    }

    /**
     * Gets the size.
     *
     * @return the size
     */
    @NonNegative
    public abstract int getSize();

    /**
     * Put.
     *
     * @param out
     *            the out
     */
    public void put(@NonNull ByteVector out) {
        put(out, 2);
    }

    /**
     * Put.
     *
     * @param out
     *            the out
     * @param size
     *            the size
     */
    protected final void put(@NonNull ByteVector out, @NonNegative int size) {
        out.putShort(attributeIndex).putInt(size);
    }
}
