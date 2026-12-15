/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import edu.umd.cs.findbugs.annotations.NonNull;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ArrayType.
 */
public final class ArrayType extends ReferenceType {
    /**
     * Create.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return the array type
     */
    @NonNull
    public static ArrayType create(@NonNull String typeDesc) {
        return new ArrayType(typeDesc.toCharArray());
    }

    /**
     * Initializes an array type.
     *
     * @param typeDesc
     *            a buffer containing the descriptor of the array type
     * @param off
     *            the offset of the descriptor in the buffer
     *
     * @return the array type
     */
    @NonNull
    static ArrayType create(@NonNull char[] typeDesc, @NonNegative int off) {
        int len = findNumberOfDimensions(typeDesc, off);

        if (typeDesc[off + len] == 'L') {
            len = findTypeNameLength(typeDesc, off, len);
        }

        return new ArrayType(typeDesc, off, len + 1);
    }

    /**
     * Find number of dimensions.
     *
     * @param typeDesc
     *            the type desc
     * @param off
     *            the off
     *
     * @return the int
     */
    @NonNegative
    private static int findNumberOfDimensions(@NonNull char[] typeDesc, @NonNegative int off) {
        int dimensions = 1;

        while (typeDesc[off + dimensions] == '[') {
            dimensions++;
        }

        return dimensions;
    }

    /**
     * Instantiates a new array type.
     *
     * @param typeDesc
     *            the type desc
     * @param off
     *            the off
     * @param len
     *            the len
     */
    private ArrayType(@NonNull char[] typeDesc, @NonNegative int off, @NonNegative int len) {
        super(typeDesc, off, len);
    }

    /**
     * Instantiates a new array type.
     *
     * @param typeDesc
     *            the type desc
     */
    ArrayType(@NonNull char[] typeDesc) {
        super(typeDesc);
    }

    /**
     * Returns the number of dimensions of this array type.
     *
     * @return the dimensions
     */
    @NonNegative
    public int getDimensions() {
        return findNumberOfDimensions(typeDescChars, off);
    }

    /**
     * Returns the type of the elements of this array type.
     *
     * @return the element type
     */
    @NonNull
    public JavaType getElementType() {
        int dimensions = getDimensions();
        return getType(typeDescChars, off + dimensions);
    }

    @NonNull
    @Override
    public String getClassName() {
        String className = getElementType().getClassName();
        StringBuilder sb = new StringBuilder(className);
        int dimensions = getDimensions();

        for (int i = dimensions; i > 0; i--) {
            sb.append("[]");
        }

        return sb.toString();
    }
}
