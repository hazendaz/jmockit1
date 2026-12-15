/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.exceptionHandling;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.controlFlow.Edge;
import mockit.asm.controlFlow.FrameTypeMask;
import mockit.asm.controlFlow.Label;
import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ExceptionHandling.
 */
public final class ExceptionHandling {
    /** The handlers. */
    @NonNull
    private final List<ExceptionHandler> handlers;
    /** The cp. */
    @NonNull
    private final ConstantPoolGeneration cp;

    /**
     * Instantiates a new exception handling.
     *
     * @param cp
     *            the cp
     */
    public ExceptionHandling(@NonNull ConstantPoolGeneration cp) {
        handlers = new ArrayList<>();
        this.cp = cp;
    }

    /**
     * Add handler.
     *
     * @param start
     *            the start
     * @param end
     *            the end
     * @param handler
     *            the handler
     * @param type
     *            the type
     */
    public void addHandler(@NonNull Label start, @NonNull Label end, @NonNull Label handler, @Nullable String type) {
        int handlerType = type == null ? 0 : cp.newClass(type);
        handlers.add(new ExceptionHandler(start, end, handler, type, handlerType));
    }

    /**
     * Complete control flow graph with exception handler blocks from computed frames.
     */
    public void completeControlFlowGraphWithExceptionHandlerBlocksFromComputedFrames() {
        for (ExceptionHandler exceptionHandler : handlers) {
            Label handler = exceptionHandler.handler.getFirst();
            Label start = exceptionHandler.start.getFirst();
            Label end = exceptionHandler.end.getFirst();

            // Computes the kind of the edges to 'handler'.
            String catchType = exceptionHandler.getCatchTypeDesc();
            int kindOfEdge = FrameTypeMask.OBJECT | cp.addNormalType(catchType);

            // 'handler' is an exception handler.
            handler.markAsTarget();

            addHandlerLabelAsSuccessor(kindOfEdge, handler, start, end);
        }
    }

    /**
     * Complete control flow graph with exception handler blocks.
     */
    public void completeControlFlowGraphWithExceptionHandlerBlocks() {
        for (ExceptionHandler exceptionHandler : handlers) {
            addHandlerLabelAsSuccessor(Edge.EXCEPTION, exceptionHandler.handler, exceptionHandler.start,
                    exceptionHandler.end);
        }
    }

    // Adds 'handler' as a successor of labels between 'start' and 'end'.
    /**
     * Add handler label as successor.
     *
     * @param kindOfEdge
     *            the kind of edge
     * @param handler
     *            the handler
     * @param start
     *            the start
     * @param end
     *            the end
     */
    private static void addHandlerLabelAsSuccessor(int kindOfEdge, @NonNull Label handler, @NonNull Label start,
            @NonNull Label end) {
        while (start != end) {
            Edge edge = new Edge(kindOfEdge, handler);
            // noinspection ConstantConditions
            start = start.setSuccessors(edge);
        }
    }

    /**
     * Has handlers.
     *
     * @return true, if successful
     */
    public boolean hasHandlers() {
        return !handlers.isEmpty();
    }

    /**
     * Gets the size.
     *
     * @return the size
     */
    @NonNegative
    public int getSize() {
        return 8 * handlers.size();
    }

    /**
     * Put.
     *
     * @param out
     *            the out
     */
    public void put(@NonNull ByteVector out) {
        out.putShort(handlers.size());

        for (ExceptionHandler exceptionHandler : handlers) {
            exceptionHandler.put(out);
        }
    }
}
