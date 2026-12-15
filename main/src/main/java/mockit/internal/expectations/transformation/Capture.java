/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.transformation;

import static mockit.asm.jvmConstants.Opcodes.ACONST_NULL;
import static mockit.asm.jvmConstants.Opcodes.ALOAD;
import static mockit.asm.jvmConstants.Opcodes.SIPUSH;
import static mockit.internal.util.TypeConversionBytecode.generateCastOrUnboxing;
import static mockit.internal.util.TypeConversionBytecode.isPrimitiveWrapper;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.asm.methods.MethodWriter;
import mockit.asm.types.ArrayType;
import mockit.asm.types.JavaType;
import mockit.asm.types.ObjectType;
import mockit.asm.types.ReferenceType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class Capture.
 */
final class Capture {
    /** The invocation block modifier. */
    @NonNull
    private final InvocationBlockModifier invocationBlockModifier;
    /** The mw. */
    @NonNull
    private final MethodWriter mw;
    /** The opcode. */
    @NonNegative
    private final int opcode;
    /** The var index. */
    @NonNegative
    private final int varIndex;
    /** The type to capture. */
    @Nullable
    private String typeToCapture;
    /** The parameter index. */
    @NonNegative
    private int parameterIndex;
    /** The parameter index fixed. */
    @NonNegative
    private boolean parameterIndexFixed;

    /**
     * Instantiates a new capture.
     *
     * @param invocationBlockModifier
     *            the invocation block modifier
     * @param opcode
     *            the opcode
     * @param varIndex
     *            the var index
     * @param typeToCapture
     *            the type to capture
     * @param parameterIndex
     *            the parameter index
     */
    Capture(@NonNull InvocationBlockModifier invocationBlockModifier, @NonNegative int opcode,
            @NonNegative int varIndex, @Nullable String typeToCapture, @NonNegative int parameterIndex) {
        this.invocationBlockModifier = invocationBlockModifier;
        mw = invocationBlockModifier.getMethodWriter();
        this.opcode = opcode;
        this.varIndex = varIndex;
        this.typeToCapture = typeToCapture;
        this.parameterIndex = parameterIndex;
    }

    /**
     * Instantiates a new capture.
     *
     * @param invocationBlockModifier
     *            the invocation block modifier
     * @param varIndex
     *            the var index
     * @param parameterIndex
     *            the parameter index
     */
    Capture(@NonNull InvocationBlockModifier invocationBlockModifier, @NonNegative int varIndex,
            @NonNegative int parameterIndex) {
        this.invocationBlockModifier = invocationBlockModifier;
        mw = invocationBlockModifier.getMethodWriter();
        opcode = ALOAD;
        this.varIndex = varIndex;
        this.parameterIndex = parameterIndex;
    }

    /**
     * Generates bytecode that will be responsible for performing the following steps: 1. Get the argument value (an
     * Object) for the last matched invocation. 2. Cast to a reference type or unbox to a primitive type, as needed. 3.
     * Store the converted value in its local variable.
     */
    void generateCodeToStoreCapturedValue() {
        if (opcode != ALOAD) {
            mw.visitIntInsn(SIPUSH, parameterIndex);

            if (typeToCapture == null) {
                mw.visitInsn(ACONST_NULL);
            } else {
                mw.visitLdcInsn(typeToCapture);
            }

            invocationBlockModifier.generateCallToActiveInvocationsMethod("matchedArgument",
                    "(ILjava/lang/String;)Ljava/lang/Object;");

            JavaType argType = getArgumentType();
            generateCastOrUnboxing(mw, argType, opcode);

            mw.visitVarInsn(opcode, varIndex);
        }
    }

    /**
     * Gets the argument type.
     *
     * @return the argument type
     */
    @NonNull
    private JavaType getArgumentType() {
        if (typeToCapture == null) {
            return invocationBlockModifier.argumentMatching.getParameterType(parameterIndex);
        }

        if (typeToCapture.charAt(0) == '[') {
            return ArrayType.create(typeToCapture);
        }

        return ObjectType.create(typeToCapture);
    }

    /**
     * Fix parameter index.
     *
     * @param originalIndex
     *            the original index
     * @param newIndex
     *            the new index
     *
     * @return true, if successful
     */
    boolean fixParameterIndex(@NonNegative int originalIndex, @NonNegative int newIndex) {
        if (!parameterIndexFixed && parameterIndex == originalIndex) {
            parameterIndex = newIndex;
            parameterIndexFixed = true;
            return true;
        }

        return false;
    }

    /**
     * Generate call to set argument type if needed.
     */
    void generateCallToSetArgumentTypeIfNeeded() {
        if (opcode == ALOAD) {
            mw.visitIntInsn(SIPUSH, parameterIndex);
            mw.visitLdcInsn(varIndex);
            invocationBlockModifier.generateCallToActiveInvocationsMethod("setExpectedArgumentType", "(II)V");
        } else if (typeToCapture != null && !isTypeToCaptureSameAsParameterType(typeToCapture)) {
            mw.visitIntInsn(SIPUSH, parameterIndex);
            mw.visitLdcInsn(typeToCapture);
            invocationBlockModifier.generateCallToActiveInvocationsMethod("setExpectedArgumentType",
                    "(ILjava/lang/String;)V");
        }
    }

    /**
     * Is type to capture same as parameter type.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return true, if successful
     */
    private boolean isTypeToCaptureSameAsParameterType(@NonNull String typeDesc) {
        JavaType parameterType = invocationBlockModifier.argumentMatching.getParameterType(parameterIndex);

        if (parameterType instanceof ReferenceType) {
            String parameterTypeDesc = ((ReferenceType) parameterType).getInternalName();
            return typeDesc.equals(parameterTypeDesc);
        }

        return isPrimitiveWrapper(typeDesc);
    }
}
