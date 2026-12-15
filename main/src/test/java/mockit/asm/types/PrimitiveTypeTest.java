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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import mockit.asm.jvmConstants.ArrayElementType;

import org.junit.jupiter.api.Test;

/**
 * The Class PrimitiveTypeTest.
 */
final class PrimitiveTypeTest {

    /**
     * Instantiates a new primitive type test.
     */
    PrimitiveTypeTest() {
    }

    /**
     * Gets the primitive type by type code for int.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals('I', type.getTypeCode());
        assertEquals(int.class, type.getType());
        assertEquals("int", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for boolean.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForBoolean() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('Z');
        assertNotNull(type);
        assertEquals('Z', type.getTypeCode());
        assertEquals(boolean.class, type.getType());
        assertEquals("boolean", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for char.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForChar() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('C');
        assertNotNull(type);
        assertEquals('C', type.getTypeCode());
        assertEquals(char.class, type.getType());
        assertEquals("char", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for byte.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForByte() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('B');
        assertNotNull(type);
        assertEquals('B', type.getTypeCode());
        assertEquals(byte.class, type.getType());
        assertEquals("byte", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for short.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForShort() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('S');
        assertNotNull(type);
        assertEquals('S', type.getTypeCode());
        assertEquals(short.class, type.getType());
        assertEquals("short", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for float.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForFloat() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('F');
        assertNotNull(type);
        assertEquals('F', type.getTypeCode());
        assertEquals(float.class, type.getType());
        assertEquals("float", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for long.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForLong() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('J');
        assertNotNull(type);
        assertEquals('J', type.getTypeCode());
        assertEquals(long.class, type.getType());
        assertEquals("long", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for double.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForDouble() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('D');
        assertNotNull(type);
        assertEquals('D', type.getTypeCode());
        assertEquals(double.class, type.getType());
        assertEquals("double", type.getClassName());
    }

    /**
     * Gets the primitive type by type code for void.
     */
    @Test
    void getPrimitiveTypeByTypeCodeForVoid() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('V');
        assertNotNull(type);
        assertEquals('V', type.getTypeCode());
        assertEquals(void.class, type.getType());
        assertEquals("void", type.getClassName());
    }

    /**
     * Gets the primitive type by type code returns null for invalid code.
     */
    @Test
    void getPrimitiveTypeByTypeCodeReturnsNullForInvalidCode() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('X');
        assertNull(type);
    }

    /**
     * Gets the primitive type by class for int.
     */
    @Test
    void getPrimitiveTypeByClassForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType(int.class);
        assertNotNull(type);
        assertEquals('I', type.getTypeCode());
    }

    /**
     * Gets the primitive type by class for boolean.
     */
    @Test
    void getPrimitiveTypeByClassForBoolean() {
        PrimitiveType type = PrimitiveType.getPrimitiveType(boolean.class);
        assertNotNull(type);
        assertEquals('Z', type.getTypeCode());
    }

    /**
     * Gets the primitive type by class for long.
     */
    @Test
    void getPrimitiveTypeByClassForLong() {
        PrimitiveType type = PrimitiveType.getPrimitiveType(long.class);
        assertNotNull(type);
        assertEquals('J', type.getTypeCode());
    }

    /**
     * Gets the primitive type by class for double.
     */
    @Test
    void getPrimitiveTypeByClassForDouble() {
        PrimitiveType type = PrimitiveType.getPrimitiveType(double.class);
        assertNotNull(type);
        assertEquals('D', type.getTypeCode());
    }

    /**
     * Gets the wrapper type desc for int.
     */
    @Test
    void getWrapperTypeDescForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals("java/lang/Integer", type.getWrapperTypeDesc());
    }

    /**
     * Gets the wrapper type desc for boolean.
     */
    @Test
    void getWrapperTypeDescForBoolean() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('Z');
        assertNotNull(type);
        assertEquals("java/lang/Boolean", type.getWrapperTypeDesc());
    }

    /**
     * Gets the wrapper type desc for void.
     */
    @Test
    void getWrapperTypeDescForVoid() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('V');
        assertNotNull(type);
        assertEquals("java/lang/Void", type.getWrapperTypeDesc());
    }

    /**
     * Gets the corresponding primitive type if wrapper type for integer.
     */
    @Test
    void getCorrespondingPrimitiveTypeIfWrapperTypeForInteger() {
        PrimitiveType type = PrimitiveType.getCorrespondingPrimitiveTypeIfWrapperType("java/lang/Integer");
        assertNotNull(type);
        assertEquals('I', type.getTypeCode());
    }

    /**
     * Gets the corresponding primitive type if wrapper type for boolean.
     */
    @Test
    void getCorrespondingPrimitiveTypeIfWrapperTypeForBoolean() {
        PrimitiveType type = PrimitiveType.getCorrespondingPrimitiveTypeIfWrapperType("java/lang/Boolean");
        assertNotNull(type);
        assertEquals('Z', type.getTypeCode());
    }

    /**
     * Gets the corresponding primitive type if wrapper type returns null for non wrapper.
     */
    @Test
    void getCorrespondingPrimitiveTypeIfWrapperTypeReturnsNullForNonWrapper() {
        PrimitiveType type = PrimitiveType.getCorrespondingPrimitiveTypeIfWrapperType("java/lang/String");
        assertNull(type);
    }

    /**
     * Gets the type by type code for int.
     */
    @Test
    void getTypeByTypeCodeForInt() {
        Class<?> type = PrimitiveType.getType('I');
        assertEquals(int.class, type);
    }

    /**
     * Gets the array element type for boolean.
     */
    @Test
    void getArrayElementTypeForBoolean() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('Z');
        assertNotNull(type);
        assertEquals(ArrayElementType.BOOLEAN, PrimitiveType.getArrayElementType(type));
    }

    /**
     * Gets the array element type for int.
     */
    @Test
    void getArrayElementTypeForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals(ArrayElementType.INT, PrimitiveType.getArrayElementType(type));
    }

    /**
     * Gets the size for int is one.
     */
    @Test
    void getSizeForIntIsOne() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals(1, type.getSize());
    }

    /**
     * Gets the size for long is two.
     */
    @Test
    void getSizeForLongIsTwo() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('J');
        assertNotNull(type);
        assertEquals(2, type.getSize());
    }

    /**
     * Gets the size for double is two.
     */
    @Test
    void getSizeForDoubleIsTwo() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('D');
        assertNotNull(type);
        assertEquals(2, type.getSize());
    }

    /**
     * Gets the size for void is zero.
     */
    @Test
    void getSizeForVoidIsZero() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('V');
        assertNotNull(type);
        assertEquals(0, type.getSize());
    }

    /**
     * Gets the load opcode for int.
     */
    @Test
    void getLoadOpcodeForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals(ILOAD, type.getLoadOpcode());
    }

    /**
     * Gets the load opcode for float.
     */
    @Test
    void getLoadOpcodeForFloat() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('F');
        assertNotNull(type);
        assertEquals(FLOAD, type.getLoadOpcode());
    }

    /**
     * Gets the load opcode for long.
     */
    @Test
    void getLoadOpcodeForLong() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('J');
        assertNotNull(type);
        assertEquals(LLOAD, type.getLoadOpcode());
    }

    /**
     * Gets the load opcode for double.
     */
    @Test
    void getLoadOpcodeForDouble() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('D');
        assertNotNull(type);
        assertEquals(DLOAD, type.getLoadOpcode());
    }

    /**
     * Gets the load opcode for void is zero.
     */
    @Test
    void getLoadOpcodeForVoidIsZero() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('V');
        assertNotNull(type);
        assertEquals(0, type.getLoadOpcode());
    }

    /**
     * Gets the const opcode for int.
     */
    @Test
    void getConstOpcodeForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals(ICONST_0, type.getConstOpcode());
    }

    /**
     * Gets the const opcode for float.
     */
    @Test
    void getConstOpcodeForFloat() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('F');
        assertNotNull(type);
        assertEquals(FCONST_0, type.getConstOpcode());
    }

    /**
     * Gets the const opcode for long.
     */
    @Test
    void getConstOpcodeForLong() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('J');
        assertNotNull(type);
        assertEquals(LCONST_0, type.getConstOpcode());
    }

    /**
     * Gets the const opcode for double.
     */
    @Test
    void getConstOpcodeForDouble() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('D');
        assertNotNull(type);
        assertEquals(DCONST_0, type.getConstOpcode());
    }

    /**
     * Equals same instance.
     */
    @Test
    void equalsSameInstance() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertEquals(type, type);
    }

    /**
     * Equals null returns false.
     */
    @Test
    void equalsNullReturnsFalse() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertFalse(type.equals(null));
    }

    /**
     * Equals non primitive type returns false.
     */
    @Test
    void equalsNonPrimitiveTypeReturnsFalse() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertFalse(type.equals("not a PrimitiveType"));
    }

    /**
     * Equals same primitive type.
     */
    @Test
    void equalsSamePrimitiveType() {
        PrimitiveType type1 = PrimitiveType.getPrimitiveType('I');
        PrimitiveType type2 = PrimitiveType.getPrimitiveType('I');
        assertEquals(type1, type2);
    }

    /**
     * Equals different primitive type.
     */
    @Test
    void equalsDifferentPrimitiveType() {
        PrimitiveType type1 = PrimitiveType.getPrimitiveType('I');
        PrimitiveType type2 = PrimitiveType.getPrimitiveType('J');
        assertNotEquals(type1, type2);
    }

    /**
     * Hash code consistent with equals.
     */
    @Test
    void hashCodeConsistentWithEquals() {
        PrimitiveType type1 = PrimitiveType.getPrimitiveType('I');
        PrimitiveType type2 = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type1);
        assertNotNull(type2);
        assertEquals(type1.hashCode(), type2.hashCode());
    }

    /**
     * Hash code different for different types.
     */
    @Test
    void hashCodeDifferentForDifferentTypes() {
        PrimitiveType type1 = PrimitiveType.getPrimitiveType('I');
        PrimitiveType type2 = PrimitiveType.getPrimitiveType('J');
        assertNotNull(type1);
        assertNotNull(type2);
        assertNotEquals(type1.hashCode(), type2.hashCode());
    }

    /**
     * Gets the descriptor for int.
     */
    @Test
    void getDescriptorForInt() {
        PrimitiveType type = PrimitiveType.getPrimitiveType('I');
        assertNotNull(type);
        assertEquals("I", type.getDescriptor());
    }

    /**
     * Gets the opcode with iaload.
     */
    @Test
    void getOpcodeWithIALOAD() {
        PrimitiveType intType = PrimitiveType.getPrimitiveType('I');
        assertNotNull(intType);
        assertEquals(IALOAD, intType.getOpcode(IALOAD));
    }

    /**
     * Gets the opcode with iastore.
     */
    @Test
    void getOpcodeWithIASTORE() {
        PrimitiveType intType = PrimitiveType.getPrimitiveType('I');
        assertNotNull(intType);
        assertEquals(IASTORE, intType.getOpcode(IASTORE));
    }
}
