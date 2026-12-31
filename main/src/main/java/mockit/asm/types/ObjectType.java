/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;

/**
 * The Class ObjectType.
 */
public final class ObjectType extends ReferenceType {
    /**
     * Create.
     *
     * @param internalName
     *            the internal name
     *
     * @return the object type
     */
    @NonNull
    public static ObjectType create(@NonNull String internalName) {
        return new ObjectType(internalName.toCharArray());
    }

    /**
     * Initializes an object reference type.
     *
     * @param typeDesc
     *            a buffer containing the descriptor of the type
     * @param off
     *            the offset of the descriptor in the buffer
     *
     * @return the object type
     */
    @NonNull
    static ObjectType create(char @NonNull [] typeDesc, @NonNegative int off) {
        int len = findTypeNameLength(typeDesc, off, 0);
        return new ObjectType(typeDesc, off + 1, len - 1);
    }

    /**
     * Instantiates a new object type.
     *
     * @param typeDesc
     *            the type desc
     * @param off
     *            the off
     * @param len
     *            the len
     */
    private ObjectType(char @NonNull [] typeDesc, @NonNegative int off, @NonNegative int len) {
        super(typeDesc, off, len);
    }

    /**
     * Instantiates a new object type.
     *
     * @param internalName
     *            the internal name
     */
    ObjectType(char @NonNull [] internalName) {
        super(internalName);
    }

    @Override
    void getDescriptor(@NonNull StringBuilder typeDesc) {
        typeDesc.append('L');
        super.getDescriptor(typeDesc);
        typeDesc.append(';');
    }

    @NonNull
    @Override
    public String getClassName() {
        return getInternalName().replace('/', '.');
    }
}
