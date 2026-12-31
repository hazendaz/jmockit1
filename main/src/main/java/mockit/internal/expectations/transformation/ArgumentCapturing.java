/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.transformation;

import static mockit.asm.jvmConstants.Opcodes.ALOAD;
import static mockit.asm.jvmConstants.Opcodes.ASTORE;
import static mockit.asm.jvmConstants.Opcodes.CHECKCAST;
import static mockit.asm.jvmConstants.Opcodes.ISTORE;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mockit.asm.controlFlow.Label;
import mockit.asm.types.ReferenceType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ArgumentCapturing.
 */
public final class ArgumentCapturing {
    /**
     * The Class ListLocal.
     */
    private static final class ListLocal {
        /** The index. */
        final int index;
        /** The element type. */
        final String elementType;
        /** The start. */
        final Label start;
        /** The end. */
        final Label end;

        /**
         * Instantiates a new list local.
         *
         * @param index
         *            the index
         * @param elementType
         *            the element type
         * @param start
         *            the start
         * @param end
         *            the end
         */
        ListLocal(int index, String elementType, Label start, Label end) {
            this.index = index;
            this.elementType = elementType;
            this.start = start;
            this.end = end;
        }
    }

    /** The lists. */
    private final List<ListLocal> lists = new ArrayList<>();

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
                registerListCapture(lastLoadedVarIndex);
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
     * Register list capture.
     *
     * @param index
     *            the index
     */
    private void registerListCapture(int index) {
        // The writer resolves labels as it emits instructions. Slots can be reused after the end label.
        for (ListLocal local : lists) {
            if (local.index == index && local.start.isResolved() && !local.end.isResolved()) {
                int parameterIndex = modifier.argumentMatching.getMatcherCount();
                addCapture(new Capture(modifier, ALOAD, index, local.elementType, parameterIndex));
                return;
            }
        }
    }

    /**
     * Register list.
     *
     * @param index
     *            the index
     * @param signature
     *            the signature
     * @param start
     *            the start
     * @param end
     *            the end
     */
    void registerList(int index, String signature, Label start, Label end) {
        String prefix = "Ljava/util/List<";
        if (!signature.startsWith(prefix)) {
            return;
        }
        String descriptor = signature.substring(prefix.length(), signature.length() - 2);
        int dimensions = 0;
        while (descriptor.charAt(dimensions) == '[') {
            dimensions++;
        }
        if ((dimensions == 0 && !descriptor.startsWith("L")) || descriptor.charAt(dimensions) == 'T') {
            return; // No concrete runtime element type.
        }
        int generic = descriptor.indexOf('<');
        if (generic > 0) {
            descriptor = descriptor.substring(0, generic) + ';';
        }
        String elementType = ReferenceType.createFromTypeDescriptor(descriptor).getInternalName();
        lists.add(new ListLocal(index, elementType, start, end));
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
}
