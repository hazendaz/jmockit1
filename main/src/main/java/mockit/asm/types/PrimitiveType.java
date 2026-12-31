/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import static mockit.asm.jvmConstants.Opcodes.DCONST_0;
import static mockit.asm.jvmConstants.Opcodes.DLOAD;
import static mockit.asm.jvmConstants.Opcodes.FCONST_0;
import static mockit.asm.jvmConstants.Opcodes.FLOAD;
import static mockit.asm.jvmConstants.Opcodes.IALOAD;
import static mockit.asm.jvmConstants.Opcodes.IASTORE;
import static mockit.asm.jvmConstants.Opcodes.ICONST_0;
import static mockit.asm.jvmConstants.Opcodes.ILOAD;
import static mockit.asm.jvmConstants.Opcodes.LCONST_0;
import static mockit.asm.jvmConstants.Opcodes.LLOAD;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.asm.jvmConstants.ArrayElementType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class PrimitiveType.
 */
public final class PrimitiveType extends JavaType {
    /** The types. */
    private static final Class<?>[] TYPES = { void.class, boolean.class, char.class, byte.class, short.class, int.class,
            float.class, long.class, double.class };
    /** The wrapper type descs. */
    private static final String[] WRAPPER_TYPE_DESCS = { "java/lang/Void", "java/lang/Boolean", "java/lang/Character",
            "java/lang/Byte", "java/lang/Short", "java/lang/Integer", "java/lang/Float", "java/lang/Long",
            "java/lang/Double" };
    /** The type codes. */
    private static final char[] TYPE_CODES = { 'V', 'Z', 'C', 'B', 'S', 'I', 'F', 'J', 'D' };
    /** The type codes str. */
    private static final String TYPE_CODES_STR = "VZCBSIFJD";
    /** The array element types. */
    private static final int[] ARRAY_ELEMENT_TYPES = { 0, ArrayElementType.BOOLEAN, ArrayElementType.CHAR,
            ArrayElementType.BYTE, ArrayElementType.SHORT, ArrayElementType.INT, ArrayElementType.FLOAT,
            ArrayElementType.LONG, ArrayElementType.DOUBLE };
    /** The void. */
    private static final PrimitiveType VOID = new PrimitiveType(0, 0);
    /** The boolean. */
    private static final PrimitiveType BOOLEAN = new PrimitiveType(1, 5);
    /** The char. */
    private static final PrimitiveType CHAR = new PrimitiveType(2, 6);
    /** The byte. */
    private static final PrimitiveType BYTE = new PrimitiveType(3, 5);
    /** The short. */
    private static final PrimitiveType SHORT = new PrimitiveType(4, 7);
    /** The int. */
    private static final PrimitiveType INT = new PrimitiveType(5, 0);
    /** The float. */
    private static final PrimitiveType FLOAT = new PrimitiveType(6, 2);
    /** The long. */
    private static final PrimitiveType LONG = new PrimitiveType(7, 1);
    /** The double. */
    private static final PrimitiveType DOUBLE = new PrimitiveType(8, 3);
    /** The java types. */
    private static final PrimitiveType[] JAVA_TYPES = { VOID, BOOLEAN, CHAR, BYTE, SHORT, INT, FLOAT, LONG, DOUBLE };

    /** The index. */
    @NonNegative
    private final int index; // index of the type for lookup in several data type arrays
    /** The load or store offset. */
    @NonNegative
    private final int loadOrStoreOffset; // instruction offset for IALOAD or IASTORE
    /** The other offset. */
    @NonNegative
    private final int otherOffset; // offset for all other instructions
    /** The size. */
    @NonNegative
    private final int size; // the size in words of the primitive type
    /** The load opcode. */
    @NonNegative
    private final int loadOpcode; // the xLOAD instruction for this primitive type
    /** The const opcode. */
    @NonNegative
    private final int constOpcode; // the xCONST_0 value for this primitive type
    /** The wrapper type desc. */
    @NonNull
    private final String wrapperTypeDesc; // internal name of the corresponding "java.lang" wrapper class

    /**
     * Instantiates a new primitive type.
     *
     * @param index
     *            the index
     * @param otherOffset
     *            the other offset
     */
    private PrimitiveType(@NonNegative int index, @NonNegative int otherOffset) {
        super(1);
        this.index = index;
        this.otherOffset = otherOffset;
        wrapperTypeDesc = WRAPPER_TYPE_DESCS[index];

        Class<?> type = TYPES[index];

        if (type == void.class) {
            loadOrStoreOffset = 5;
            size = 0;
            loadOpcode = 0;
            constOpcode = 0;
        } else if (type == float.class) {
            loadOrStoreOffset = 2;
            size = 1;
            loadOpcode = FLOAD;
            constOpcode = FCONST_0;
        } else if (type == long.class) {
            loadOrStoreOffset = 1;
            size = 2;
            loadOpcode = LLOAD;
            constOpcode = LCONST_0;
        } else if (type == double.class) {
            loadOrStoreOffset = 3;
            size = 2;
            loadOpcode = DLOAD;
            constOpcode = DCONST_0;
        } else {
            loadOrStoreOffset = 0;
            size = 1;
            loadOpcode = ILOAD;
            constOpcode = ICONST_0;
        }
    }

    /**
     * Get primitive type.
     *
     * @param aClass
     *            the a class
     *
     * @return the primitive type
     */
    @NonNull
    static PrimitiveType getPrimitiveType(@NonNull Class<?> aClass) {
        for (int i = 0; i < 9; i++) {
            if (aClass == TYPES[i]) {
                return JAVA_TYPES[i];
            }
        }

        throw new IllegalArgumentException("Not a primitive type: " + aClass);
    }

    /**
     * Get primitive type.
     *
     * @param typeCode
     *            the type code
     *
     * @return the primitive type
     */
    @Nullable
    public static PrimitiveType getPrimitiveType(int typeCode) {
        int i = TYPE_CODES_STR.indexOf(typeCode);
        return i < 0 ? null : JAVA_TYPES[i];
    }

    /**
     * Get corresponding primitive type if wrapper type.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return the primitive type
     */
    @Nullable
    public static PrimitiveType getCorrespondingPrimitiveTypeIfWrapperType(@NonNull String typeDesc) {
        for (int i = 0; i < 9; i++) {
            if (typeDesc.equals(WRAPPER_TYPE_DESCS[i])) {
                return JAVA_TYPES[i];
            }
        }

        return null;
    }

    /**
     * Get type.
     *
     * @param typeCode
     *            the type code
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getType(int typeCode) {
        int i = TYPE_CODES_STR.indexOf((char) typeCode);
        return TYPES[i];
    }

    /**
     * Maps a <code>PrimitiveType</code> to the corresponding {@link ArrayElementType}.
     *
     * @param elementType
     *            the element type
     *
     * @return the int
     */
    public static int getArrayElementType(@NonNull PrimitiveType elementType) {
        return ARRAY_ELEMENT_TYPES[elementType.index];
    }

    /**
     * Gets the type code.
     *
     * @return the type code
     */
    public char getTypeCode() {
        return TYPE_CODES[index];
    }

    /**
     * Gets the type.
     *
     * @return the type
     */
    @NonNull
    public Class<?> getType() {
        return TYPES[index];
    }

    /**
     * Gets the wrapper type desc.
     *
     * @return the wrapper type desc
     */
    @NonNull
    public String getWrapperTypeDesc() {
        return wrapperTypeDesc;
    }

    @Override
    void getDescriptor(@NonNull StringBuilder typeDesc) {
        typeDesc.append(getTypeCode());
    }

    @NonNull
    @Override
    public String getClassName() {
        return getType().getName();
    }

    @NonNegative
    @Override
    public int getSize() {
        return size;
    }

    @Override
    public int getOpcode(int opcode) {
        int offset = opcode == IALOAD || opcode == IASTORE ? otherOffset : loadOrStoreOffset;
        return opcode + offset;
    }

    @Override
    public int getLoadOpcode() {
        return loadOpcode;
    }

    @Override
    public int getConstOpcode() {
        return constOpcode;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof PrimitiveType && index == ((PrimitiveType) o).index);
    }

    @Override
    public int hashCode() {
        return 13 * index;
    }
}
