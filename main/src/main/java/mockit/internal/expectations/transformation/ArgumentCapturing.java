/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.transformation;

import static mockit.asm.jvmConstants.Opcodes.ASTORE;
import static mockit.asm.jvmConstants.Opcodes.CHECKCAST;
import static mockit.asm.jvmConstants.Opcodes.ISTORE;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.asm.types.ReferenceType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ArgumentCapturing.
 */
public final class ArgumentCapturing {
    /** The var index to type desc. */
    private static final Map<Integer, String> varIndexToTypeDesc = new HashMap<>();

    /** The modifier. */
    @NonNull
    private final InvocationBlockModifier modifier;
    /** The captures. */
    @Nullable
    private List<Capture> captures;
    /** The parameter for capture. */
    private boolean parameterForCapture;
    /** The captured type desc. */
    @Nullable
    private String capturedTypeDesc;

    /**
     * Instantiates a new argument capturing.
     *
     * @param modifier
     *            the modifier
     */
    ArgumentCapturing(@NonNull InvocationBlockModifier modifier) {
        this.modifier = modifier;
    }

    /**
     * Register matcher.
     *
     * @param withCaptureMethod
     *            the with capture method
     * @param methodDesc
     *            the method desc
     * @param lastLoadedVarIndex
     *            the last loaded var index
     *
     * @return true, if successful
     */
    boolean registerMatcher(boolean withCaptureMethod, @NonNull String methodDesc,
            @NonNegative int lastLoadedVarIndex) {
        if (withCaptureMethod && "(Ljava/lang/Object;)Ljava/util/List;".equals(methodDesc)) {
            return false;
        }

        if (withCaptureMethod) {
            if (methodDesc.contains("List")) {
                if (lastLoadedVarIndex > 0) {
                    int parameterIndex = modifier.argumentMatching.getMatcherCount();
                    Capture capture = new Capture(modifier, lastLoadedVarIndex, parameterIndex);
                    addCapture(capture);
                }

                parameterForCapture = false;
            } else {
                parameterForCapture = true;
            }
        } else {
            parameterForCapture = false;
        }

        return true;
    }

    /**
     * Register type to capture if applicable.
     *
     * @param opcode
     *            the opcode
     * @param typeDesc
     *            the type desc
     */
    void registerTypeToCaptureIfApplicable(@NonNegative int opcode, @NonNull String typeDesc) {
        if (opcode == CHECKCAST && parameterForCapture) {
            capturedTypeDesc = typeDesc;
        }
    }

    /**
     * Register type to capture into list if applicable.
     *
     * @param varIndex
     *            the var index
     * @param signature
     *            the signature
     */
    static void registerTypeToCaptureIntoListIfApplicable(@NonNegative int varIndex, @NonNull String signature) {
        if (signature.startsWith("Ljava/util/List<")) {
            String typeDesc = signature.substring(16, signature.length() - 2);
            int p = typeDesc.indexOf('<');

            if (p > 0) {
                typeDesc = typeDesc.substring(0, p) + ';';
            }

            ReferenceType type = ReferenceType.createFromTypeDescriptor(typeDesc);
            varIndexToTypeDesc.put(varIndex, type.getInternalName());
        }
    }

    /**
     * Register assignment to capture variable if applicable.
     *
     * @param opcode
     *            the opcode
     * @param varIndex
     *            the var index
     */
    void registerAssignmentToCaptureVariableIfApplicable(@NonNegative int opcode, @NonNegative int varIndex) {
        if (opcode >= ISTORE && opcode <= ASTORE && parameterForCapture) {
            int parameterIndex = modifier.argumentMatching.getMatcherCount() - 1;
            Capture capture = new Capture(modifier, opcode, varIndex, capturedTypeDesc, parameterIndex);
            addCapture(capture);
            parameterForCapture = false;
            capturedTypeDesc = null;
        }
    }

    /**
     * Add capture.
     *
     * @param capture
     *            the capture
     */
    private void addCapture(@NonNull Capture capture) {
        if (captures == null) {
            captures = new ArrayList<>();
        }

        captures.add(capture);
    }

    /**
     * Update capture if any.
     *
     * @param originalIndex
     *            the original index
     * @param newIndex
     *            the new index
     */
    void updateCaptureIfAny(@NonNegative int originalIndex, @NonNegative int newIndex) {
        if (captures != null) {
            for (int i = captures.size() - 1; i >= 0; i--) {
                Capture capture = captures.get(i);

                if (capture.fixParameterIndex(originalIndex, newIndex)) {
                    break;
                }
            }
        }
    }

    /**
     * Generate calls to set argument types to capture if any.
     */
    void generateCallsToSetArgumentTypesToCaptureIfAny() {
        if (captures != null) {
            for (Capture capture : captures) {
                capture.generateCallToSetArgumentTypeIfNeeded();
            }
        }
    }

    /**
     * Generate calls to capture matched arguments if pending.
     */
    void generateCallsToCaptureMatchedArgumentsIfPending() {
        if (captures != null) {
            for (Capture capture : captures) {
                capture.generateCodeToStoreCapturedValue();
            }

            captures = null;
        }
    }

    /**
     * Extract argument type.
     *
     * @param varIndex
     *            the var index
     *
     * @return the string
     */
    @Nullable
    public static String extractArgumentType(@NonNegative int varIndex) {
        return varIndexToTypeDesc.remove(varIndex);
    }
}
