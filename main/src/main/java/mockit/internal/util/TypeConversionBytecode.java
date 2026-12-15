/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static mockit.asm.jvmConstants.Opcodes.ASTORE;
import static mockit.asm.jvmConstants.Opcodes.CHECKCAST;
import static mockit.asm.jvmConstants.Opcodes.INVOKESTATIC;
import static mockit.asm.jvmConstants.Opcodes.INVOKEVIRTUAL;
import static mockit.asm.jvmConstants.Opcodes.POP;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.methods.MethodVisitor;
import mockit.asm.types.JavaType;
import mockit.asm.types.PrimitiveType;
import mockit.asm.types.ReferenceType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class TypeConversionBytecode.
 */
public final class TypeConversionBytecode {
    /**
     * Instantiates a new type conversion bytecode.
     */
    private TypeConversionBytecode() {
    }

    /**
     * Generate cast to object.
     *
     * @param mv
     *            the mv
     * @param type
     *            the type
     */
    public static void generateCastToObject(@NonNull MethodVisitor mv, @NonNull JavaType type) {
        if (type instanceof PrimitiveType) {
            String wrapperTypeDesc = ((PrimitiveType) type).getWrapperTypeDesc();
            String desc = '(' + type.getDescriptor() + ")L" + wrapperTypeDesc + ';';

            mv.visitMethodInsn(INVOKESTATIC, wrapperTypeDesc, "valueOf", desc, false);
        }
    }

    /**
     * Generate cast from object.
     *
     * @param mv
     *            the mv
     * @param toType
     *            the to type
     */
    public static void generateCastFromObject(@NonNull MethodVisitor mv, @NonNull JavaType toType) {
        if (toType instanceof PrimitiveType) {
            PrimitiveType primitiveType = (PrimitiveType) toType;

            if (primitiveType.getType() == void.class) {
                mv.visitInsn(POP);
            } else {
                generateTypeCheck(mv, primitiveType);
                generateUnboxing(mv, primitiveType);
            }
        } else {
            generateTypeCheck(mv, toType);
        }
    }

    /**
     * Generate type check.
     *
     * @param mv
     *            the mv
     * @param toType
     *            the to type
     */
    private static void generateTypeCheck(@NonNull MethodVisitor mv, @NonNull JavaType toType) {
        String typeDesc;

        if (toType instanceof ReferenceType) {
            typeDesc = ((ReferenceType) toType).getInternalName();
        } else {
            typeDesc = ((PrimitiveType) toType).getWrapperTypeDesc();
        }

        mv.visitTypeInsn(CHECKCAST, typeDesc);
    }

    /**
     * Generate unboxing.
     *
     * @param mv
     *            the mv
     * @param primitiveType
     *            the primitive type
     */
    private static void generateUnboxing(@NonNull MethodVisitor mv, @NonNull PrimitiveType primitiveType) {
        String owner = primitiveType.getWrapperTypeDesc();
        String methodName = primitiveType.getClassName() + "Value";
        String methodDesc = "()" + primitiveType.getTypeCode();

        mv.visitMethodInsn(INVOKEVIRTUAL, owner, methodName, methodDesc, false);
    }

    /**
     * Generate cast or unboxing.
     *
     * @param mv
     *            the mv
     * @param parameterType
     *            the parameter type
     * @param opcode
     *            the opcode
     */
    public static void generateCastOrUnboxing(@NonNull MethodVisitor mv, @NonNull JavaType parameterType,
            @NonNegative int opcode) {
        if (opcode == ASTORE) {
            generateTypeCheck(mv, parameterType);
            return;
        }

        String typeDesc = ((ReferenceType) parameterType).getInternalName();
        mv.visitTypeInsn(CHECKCAST, typeDesc);

        PrimitiveType primitiveType = PrimitiveType.getCorrespondingPrimitiveTypeIfWrapperType(typeDesc);
        assert primitiveType != null;

        generateUnboxing(mv, primitiveType);
    }

    /**
     * Is primitive wrapper.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return true, if successful
     */
    public static boolean isPrimitiveWrapper(@NonNull String typeDesc) {
        return PrimitiveType.getCorrespondingPrimitiveTypeIfWrapperType(typeDesc) != null;
    }

    /**
     * Is boxing.
     *
     * @param owner
     *            the owner
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    public static boolean isBoxing(@NonNull String owner, @NonNull String name, @NonNull String desc) {
        return desc.charAt(2) == ')' && "valueOf".equals(name) && isPrimitiveWrapper(owner);
    }

    /**
     * Is unboxing.
     *
     * @param opcode
     *            the opcode
     * @param owner
     *            the owner
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    public static boolean isUnboxing(@NonNegative int opcode, @NonNull String owner, @NonNull String desc) {
        return opcode == INVOKEVIRTUAL && desc.charAt(1) == ')' && isPrimitiveWrapper(owner);
    }
}
