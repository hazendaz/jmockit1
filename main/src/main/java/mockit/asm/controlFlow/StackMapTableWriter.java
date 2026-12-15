/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.controlFlow;

import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.APPEND_FRAME;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.CHOP_FRAME;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.FULL_FRAME;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.SAME_FRAME;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.SAME_FRAME_EXTENDED;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.SAME_LOCALS_1_STACK_ITEM_FRAME;
import static mockit.asm.controlFlow.StackMapTableWriter.LocalsAndStackItemsDiff.SAME_LOCALS_1_STACK_ITEM_FRAME_EXTENDED;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.constantPool.AttributeWriter;
import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.constantPool.UninitializedTypeTableItem;
import mockit.asm.jvmConstants.Access;
import mockit.asm.types.JavaType;
import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Writes the "StackMapTable" method attribute (or "StackMap" for classfiles older than Java 6).
 */
public final class StackMapTableWriter extends AttributeWriter {
    /**
     * Constants that identify how many locals and stack items a frame has, with respect to its previous frame.
     */
    interface LocalsAndStackItemsDiff {
        /**
         * Same locals as the previous frame, number of stack items is zero.
         */
        int SAME_FRAME = 0; // to 63 (0-3f)

        /**
         * Same locals as the previous frame, number of stack items is 1.
         */
        int SAME_LOCALS_1_STACK_ITEM_FRAME = 64; // to 127 (40-7f)

        /**
         * Same locals as the previous frame, number of stack items is 1. Offset is bigger then 63.
         */
        int SAME_LOCALS_1_STACK_ITEM_FRAME_EXTENDED = 247; // f7

        /**
         * Current locals are the same as the locals in the previous frame, except that the k last locals are absent.
         * The value of k is given by the formula 251-frame_type.
         */
        int CHOP_FRAME = 248; // to 250 (f8-fA)

        /**
         * Same locals as the previous frame, number of stack items is zero. Offset is bigger then 63.
         */
        int SAME_FRAME_EXTENDED = 251; // fb

        /**
         * Current locals are the same as the locals in the previous frame, except that k additional locals are defined.
         * The value of k is given by the formula frame_type-251.
         */
        int APPEND_FRAME = 252; // to 254 // fc-fe

        /**
         * Full frame.
         */
        int FULL_FRAME = 255; // ff
    }

    /** The java6 or newer. */
    private final boolean java6OrNewer;

    /**
     * Maximum stack size of this method.
     */
    @NonNegative
    private int maxStack;

    /**
     * Maximum number of local variables for this method.
     */
    @NonNegative
    private int maxLocals;

    /**
     * Number of stack map frames in the StackMapTable attribute.
     */
    @NonNegative
    private int frameCount;

    /**
     * The StackMapTable attribute.
     */
    private ByteVector stackMap;

    /**
     * The last frame that was written in the StackMapTable attribute.
     *
     * @see #frameDefinition
     */
    private int[] previousFrame;

    /**
     * The current stack map frame.
     * <p>
     * The first element contains the offset of the instruction to which the frame corresponds (frameDefinition[0] =
     * offset), the second element is the number of locals (frameDefinition[1] = nLocal), and the third one is the
     * number of stack elements (frameDefinition[2] = nStack). The local variables start at index 3 (frameDefinition[3
     * to 3+nLocal-1]) and are followed by the operand stack values (frameDefinition[3+nLocal...]).
     * <p>
     * All types are encoded as integers, with the same format as the one used in {@link Label}, but limited to BASE
     * types.
     */
    private int[] frameDefinition;

    /**
     * The current index in {@link #frameDefinition}, when writing new values into the array.
     */
    @NonNegative
    private int frameIndex;

    /**
     * Instantiates a new stack map table writer.
     *
     * @param cp
     *            the cp
     * @param java6OrNewer
     *            the java6 or newer
     * @param methodAccess
     *            the method access
     * @param methodDesc
     *            the method desc
     */
    public StackMapTableWriter(@NonNull ConstantPoolGeneration cp, boolean java6OrNewer, int methodAccess,
            @NonNull String methodDesc) {
        super(cp);
        this.java6OrNewer = java6OrNewer;

        int size = JavaType.getArgumentsAndReturnSizes(methodDesc) >> 2;

        if ((methodAccess & Access.STATIC) != 0) {
            size--;
        }

        maxLocals = size;
    }

    /**
     * Sets the max stack.
     *
     * @param maxStack
     *            the max stack
     */
    public void setMaxStack(@NonNegative int maxStack) {
        this.maxStack = maxStack;
    }

    /**
     * Update max locals.
     *
     * @param n
     *            the n
     */
    public void updateMaxLocals(@NonNegative int n) {
        if (n > maxLocals) {
            maxLocals = n;
        }
    }

    /**
     * Put max stack and locals.
     *
     * @param out
     *            the out
     */
    public void putMaxStackAndLocals(@NonNull ByteVector out) {
        out.putShort(maxStack).putShort(maxLocals);
    }

    /**
     * Gets the instruction offset.
     *
     * @return the instruction offset
     */
    @NonNegative
    private int getInstructionOffset() {
        return frameDefinition[0];
    }

    /**
     * Sets the instruction offset.
     *
     * @param offset
     *            the offset
     */
    private void setInstructionOffset(@NonNegative int offset) {
        frameDefinition[0] = offset;
    }

    /**
     * Gets the num locals.
     *
     * @return the num locals
     */
    @NonNegative
    private int getNumLocals() {
        return frameDefinition[1];
    }

    /**
     * Sets the num locals.
     *
     * @param numLocals
     *            the num locals
     */
    private void setNumLocals(@NonNegative int numLocals) {
        frameDefinition[1] = numLocals;
    }

    /**
     * Gets the stack size.
     *
     * @return the stack size
     */
    @NonNegative
    private int getStackSize() {
        return frameDefinition[2];
    }

    /**
     * Sets the stack size.
     *
     * @param stackSize
     *            the stack size
     */
    private void setStackSize(@NonNegative int stackSize) {
        frameDefinition[2] = stackSize;
    }

    /**
     * Write frame definition.
     *
     * @param value
     *            the value
     */
    private void writeFrameDefinition(@NonNegative int value) {
        frameDefinition[frameIndex++] = value;
    }

    /**
     * Has stack map.
     *
     * @return true, if successful
     */
    public boolean hasStackMap() {
        return stackMap != null;
    }

    /**
     * Starts the visit of a stack map frame. Sets {@link #frameIndex} to the index of the next element to be written in
     * this frame.
     *
     * @param offset
     *            the offset of the instruction to which the frame corresponds.
     * @param nLocals
     *            the number of local variables in the frame.
     * @param nStack
     *            the number of stack elements in the frame.
     */
    private void startFrame(@NonNegative int offset, @NonNegative int nLocals, @NonNegative int nStack) {
        int n = 3 + nLocals + nStack;

        if (frameDefinition == null || frameDefinition.length < n) {
            frameDefinition = new int[n];
        }

        setInstructionOffset(offset);
        setNumLocals(nLocals);
        setStackSize(nStack);
        frameIndex = 3;
    }

    /**
     * Checks if the visit of the current {@link #frameDefinition frame} is finished, and if yes, write it in the
     * StackMapTable attribute.
     */
    private void endFrame() {
        if (previousFrame != null) { // do not write the first frame
            if (stackMap == null) {
                setAttribute(java6OrNewer ? "StackMapTable" : "StackMap");
                stackMap = new ByteVector();
            }

            writeFrame();
            frameCount++;
        }

        previousFrame = frameDefinition;
        frameDefinition = null;
    }

    /**
     * Compress and writes the current {@link #frameDefinition frame} in the StackMapTable attribute.
     */
    private void writeFrame() {
        int currentLocalsSize = getNumLocals();
        int currentStackSize = getStackSize();

        if (java6OrNewer) {
            writeFrameForJava6OrNewer(currentLocalsSize, currentStackSize);
        } else {
            writeFrameForOldVersionOfJava(currentLocalsSize, currentStackSize);
        }
    }

    /**
     * Write frame for old version of java.
     *
     * @param localsSize
     *            the locals size
     * @param stackSize
     *            the stack size
     */
    private void writeFrameForOldVersionOfJava(@NonNegative int localsSize, @NonNegative int stackSize) {
        int instructionOffset = getInstructionOffset();
        writeFrame(instructionOffset, localsSize, stackSize);
    }

    /**
     * Write full frame.
     *
     * @param instructionOffset
     *            the instruction offset
     * @param localsSize
     *            the locals size
     * @param stackSize
     *            the stack size
     */
    private void writeFullFrame(@NonNegative int instructionOffset, @NonNegative int localsSize,
            @NonNegative int stackSize) {
        stackMap.putByte(FULL_FRAME);
        writeFrame(instructionOffset, localsSize, stackSize);
    }

    /**
     * Write frame.
     *
     * @param instructionOffset
     *            the instruction offset
     * @param localsSize
     *            the locals size
     * @param stackSize
     *            the stack size
     */
    private void writeFrame(@NonNegative int instructionOffset, @NonNegative int localsSize,
            @NonNegative int stackSize) {
        stackMap.putShort(instructionOffset);

        stackMap.putShort(localsSize);
        int lastTypeIndex = 3 + localsSize;
        writeFrameTypes(3, lastTypeIndex);

        stackMap.putShort(stackSize);
        writeFrameTypes(lastTypeIndex, lastTypeIndex + stackSize);
    }

    /**
     * Write frame for java6 or newer.
     *
     * @param currentLocalsSize
     *            the current locals size
     * @param currentStackSize
     *            the current stack size
     */
    private void writeFrameForJava6OrNewer(@NonNegative int currentLocalsSize, @NonNegative int currentStackSize) {
        @NonNegative
        int previousLocalsSize = previousFrame[1];
        int k = currentStackSize == 0 ? currentLocalsSize - previousLocalsSize : 0;
        @NonNegative
        int delta = getDelta();
        int type = selectFrameType(currentLocalsSize, currentStackSize, previousLocalsSize, k, delta);

        if (type == CHOP_FRAME) {
            previousLocalsSize = currentLocalsSize;
        }

        type = selectFullFrameIfLocalsAreNotTheSame(previousLocalsSize, type);

        switch (type) {
            case SAME_FRAME:
                stackMap.putByte(delta);
                break;
            case SAME_LOCALS_1_STACK_ITEM_FRAME:
                writeFrameWithSameLocalsAndOneStackItem(currentLocalsSize, delta);
                break;
            case SAME_LOCALS_1_STACK_ITEM_FRAME_EXTENDED:
                writeExtendedFrameWithSameLocalsAndOneStackItem(currentLocalsSize, delta);
                break;
            case SAME_FRAME_EXTENDED:
                writeFrameWithSameLocalsAndZeroStackItems(0, delta);
                break;
            case CHOP_FRAME:
                writeFrameWithSameLocalsAndZeroStackItems(k, delta);
                break;
            case APPEND_FRAME:
                writeAppendedFrame(currentLocalsSize, previousLocalsSize, k, delta);
                break;
            case FULL_FRAME:
                writeFullFrame(delta, currentLocalsSize, currentStackSize);
                break;
            default:
                throw new IllegalArgumentException("Unknown frame type: " + type);
        }
    }

    /**
     * Gets the delta.
     *
     * @return the delta
     */
    @NonNegative
    private int getDelta() {
        int offset = getInstructionOffset();
        return frameCount == 0 ? offset : offset - previousFrame[0] - 1;
    }

    /**
     * Select frame type.
     *
     * @param currentLocalsSize
     *            the current locals size
     * @param currentStackSize
     *            the current stack size
     * @param previousLocalsSize
     *            the previous locals size
     * @param k
     *            the k
     * @param delta
     *            the delta
     *
     * @return the int
     */
    @NonNegative
    private static int selectFrameType(@NonNegative int currentLocalsSize, @NonNegative int currentStackSize,
            @NonNegative int previousLocalsSize, int k, @NonNegative int delta) {
        int type = FULL_FRAME;

        if (currentStackSize == 0) {
            if (k == 0) {
                type = delta < 64 ? SAME_FRAME : SAME_FRAME_EXTENDED;
            } else if (k > 0) {
                if (k <= 3) {
                    type = APPEND_FRAME;
                }
            } else if (k >= -3) {
                type = CHOP_FRAME;
            }
        } else if (currentLocalsSize == previousLocalsSize && currentStackSize == 1) {
            type = delta < 63 ? SAME_LOCALS_1_STACK_ITEM_FRAME : SAME_LOCALS_1_STACK_ITEM_FRAME_EXTENDED;
        }

        return type;
    }

    /**
     * Select full frame if locals are not the same.
     *
     * @param previousLocalsSize
     *            the previous locals size
     * @param type
     *            the type
     *
     * @return the int
     */
    @NonNegative
    private int selectFullFrameIfLocalsAreNotTheSame(@NonNegative int previousLocalsSize, @NonNegative int type) {
        if (type != FULL_FRAME) {
            // Verify if locals are the same.
            int l = 3;

            for (int j = 0; j < previousLocalsSize; j++) {
                if (frameDefinition[l] != previousFrame[l]) {
                    return FULL_FRAME;
                }

                l++;
            }
        }

        return type;
    }

    /**
     * Write frame with same locals and one stack item.
     *
     * @param localsSize
     *            the locals size
     * @param delta
     *            the delta
     */
    private void writeFrameWithSameLocalsAndOneStackItem(@NonNegative int localsSize, @NonNegative int delta) {
        stackMap.putByte(SAME_LOCALS_1_STACK_ITEM_FRAME + delta);
        writeFrameTypes(3 + localsSize, 4 + localsSize);
    }

    /**
     * Write frame with same locals and zero stack items.
     *
     * @param k
     *            the k
     * @param delta
     *            the delta
     */
    private void writeFrameWithSameLocalsAndZeroStackItems(int k, @NonNegative int delta) {
        stackMap.putByte(SAME_FRAME_EXTENDED + k).putShort(delta);
    }

    /**
     * Write extended frame with same locals and one stack item.
     *
     * @param localsSize
     *            the locals size
     * @param delta
     *            the delta
     */
    private void writeExtendedFrameWithSameLocalsAndOneStackItem(@NonNegative int localsSize, @NonNegative int delta) {
        stackMap.putByte(SAME_LOCALS_1_STACK_ITEM_FRAME_EXTENDED).putShort(delta);
        writeFrameTypes(3 + localsSize, 4 + localsSize);
    }

    /**
     * Write appended frame.
     *
     * @param currentLocalsSize
     *            the current locals size
     * @param previousLocalsSize
     *            the previous locals size
     * @param k
     *            the k
     * @param delta
     *            the delta
     */
    private void writeAppendedFrame(@NonNegative int currentLocalsSize, @NonNegative int previousLocalsSize, int k,
            @NonNegative int delta) {
        stackMap.putByte(SAME_FRAME_EXTENDED + k).putShort(delta);
        writeFrameTypes(3 + previousLocalsSize, 3 + currentLocalsSize);
    }

    /**
     * Writes some types of the current {@link #frameDefinition frame} into the StackMapTable attribute. This method
     * converts types from the format used in {@link Label} to the format used in StackMapTable attributes. In
     * particular, it converts type table indexes to constant pool indexes.
     *
     * @param start
     *            index of the first type in {@link #frameDefinition} to write
     * @param end
     *            index of last type in {@link #frameDefinition} to write (exclusive)
     */
    private void writeFrameTypes(@NonNegative int start, @NonNegative int end) {
        for (int i = start; i < end; i++) {
            int type = frameDefinition[i];
            int dimensions = type & FrameTypeMask.DIM;

            if (dimensions == 0) {
                writeFrameOfRegularType(type);
            } else {
                writeFrameOfArrayType(dimensions, type);
            }
        }
    }

    /**
     * Write frame of regular type.
     *
     * @param type
     *            the type
     */
    private void writeFrameOfRegularType(@NonNegative int type) {
        int typeTableIndex = type & FrameTypeMask.BASE_VALUE;

        switch (type & FrameTypeMask.BASE_KIND) {
            case FrameTypeMask.OBJECT:
                String classDesc = cp.getInternalName(typeTableIndex);
                int classDescIndex = cp.newClass(classDesc);
                stackMap.putByte(7).putShort(classDescIndex);
                break;
            case FrameTypeMask.UNINITIALIZED:
                UninitializedTypeTableItem uninitializedItemValue = cp.getUninitializedItemValue(typeTableIndex);
                int typeDesc = uninitializedItemValue.getOffset();
                stackMap.putByte(8).putShort(typeDesc);
                break;
            default:
                stackMap.putByte(typeTableIndex);
        }
    }

    /**
     * Write frame of array type.
     *
     * @param arrayDimensions
     *            the array dimensions
     * @param arrayElementType
     *            the array element type
     */
    private void writeFrameOfArrayType(@NonNegative int arrayDimensions, @NonNegative int arrayElementType) {
        StringBuilder sb = new StringBuilder();
        writeDimensionsIntoArrayDescriptor(sb, arrayDimensions);

        if ((arrayElementType & FrameTypeMask.BASE_KIND) == FrameTypeMask.OBJECT) {
            String arrayElementTypeDesc = cp.getInternalName(arrayElementType & FrameTypeMask.BASE_VALUE);
            sb.append('L').append(arrayElementTypeDesc).append(';');
        } else {
            char typeCode = getTypeCodeForArrayElements(arrayElementType);
            sb.append(typeCode);
        }

        String arrayElementTypeDesc = sb.toString();
        int typeDescIndex = cp.newClass(arrayElementTypeDesc);
        stackMap.putByte(7).putShort(typeDescIndex);
    }

    /**
     * Write dimensions into array descriptor.
     *
     * @param sb
     *            the sb
     * @param arrayDimensions
     *            the array dimensions
     */
    private static void writeDimensionsIntoArrayDescriptor(@NonNull StringBuilder sb,
            @NonNegative int arrayDimensions) {
        arrayDimensions >>= 28;

        while (arrayDimensions-- > 0) {
            sb.append('[');
        }
    }

    /**
     * Get type code for array elements.
     *
     * @param arrayElementType
     *            the array element type
     *
     * @return the char
     */
    private static char getTypeCodeForArrayElements(@NonNegative int arrayElementType) {
        switch (arrayElementType & 0xF) {
            case 1:
                return 'I';
            case 2:
                return 'F';
            case 3:
                return 'D';
            case 9:
                return 'Z';
            case 10:
                return 'B';
            case 11:
                return 'C';
            case 12:
                return 'S';
            default:
                return 'J';
        }
    }

    /**
     * Creates and visits the first (implicit) frame.
     *
     * @param frame
     *            the frame
     * @param classDesc
     *            the class desc
     * @param methodDesc
     *            the method desc
     * @param methodAccess
     *            the method access
     */
    public void createAndVisitFirstFrame(@NonNull Frame frame, @NonNull String classDesc, @NonNull String methodDesc,
            int methodAccess) {
        JavaType[] args = JavaType.getArgumentTypes(methodDesc);
        frame.initInputFrame(classDesc, methodAccess, args, maxLocals);
        visitFrame(frame);
    }

    /**
     * Visits a frame that has been computed from scratch.
     *
     * @param frame
     *            the frame
     */
    public void visitFrame(@NonNull Frame frame) {
        int[] locals = frame.inputLocals;
        int nLocal = computeNumberOfLocals(locals);

        int[] stacks = frame.inputStack;
        int nStack = computeStackSize(stacks);

        startFrame(frame.owner.position, nLocal, nStack);
        putLocalsOrStackElements(locals, nLocal);
        putLocalsOrStackElements(stacks, nStack);
        endFrame();
    }

    /**
     * Computes the number of locals (ignores TOP types that are just after a LONG or a DOUBLE, and all trailing TOP
     * types).
     *
     * @param locals
     *            the locals
     *
     * @return the int
     */
    @NonNegative
    private static int computeNumberOfLocals(@NonNull int[] locals) {
        int nLocal = 0;
        int nTop = 0;

        for (int i = 0; i < locals.length; i++) {
            int t = locals[i];

            if (t == FrameTypeMask.TOP) {
                nTop++;
            } else {
                nLocal += nTop + 1;
                nTop = 0;
            }

            if (t == FrameTypeMask.LONG || t == FrameTypeMask.DOUBLE) {
                i++;
            }
        }

        return nLocal;
    }

    /**
     * Computes the stack size (ignores TOP types that are just after a LONG or a DOUBLE).
     *
     * @param stacks
     *            the stacks
     *
     * @return the int
     */
    @NonNegative
    private static int computeStackSize(@NonNull int[] stacks) {
        int nStack = 0;

        for (int i = 0; i < stacks.length; i++) {
            int t = stacks[i];
            nStack++;

            if (t == FrameTypeMask.LONG || t == FrameTypeMask.DOUBLE) {
                i++;
            }
        }

        return nStack;
    }

    /**
     * Put locals or stack elements.
     *
     * @param itemIndices
     *            the item indices
     * @param nItems
     *            the n items
     */
    private void putLocalsOrStackElements(@NonNull int[] itemIndices, @NonNegative int nItems) {
        for (int i = 0; nItems > 0; i++, nItems--) {
            int itemType = itemIndices[i];
            writeFrameDefinition(itemType);

            if (itemType == FrameTypeMask.LONG || itemType == FrameTypeMask.DOUBLE) {
                i++;
            }
        }
    }

    @NonNegative
    @Override
    public int getSize() {
        return stackMap == null ? 0 : 8 + stackMap.getLength();
    }

    @Override
    public void put(@NonNull ByteVector out) {
        if (stackMap != null) {
            put(out, 2 + stackMap.getLength());
            out.putShort(frameCount);
            out.putByteVector(stackMap);
        }
    }
}
