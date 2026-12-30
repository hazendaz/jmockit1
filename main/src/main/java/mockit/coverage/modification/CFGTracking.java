/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static mockit.asm.jvmConstants.Opcodes.ICONST_0;
import static mockit.asm.jvmConstants.Opcodes.ICONST_1;
import static mockit.asm.jvmConstants.Opcodes.INVOKEVIRTUAL;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

import mockit.asm.controlFlow.Label;
import mockit.coverage.lines.BranchCoverageData;
import mockit.coverage.lines.LineCoverageData;
import mockit.coverage.lines.PerFileLineCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class CFGTracking.
 */
final class CFGTracking {
    /** The line coverage info. */
    @NonNull
    private final PerFileLineCoverage lineCoverageInfo;
    /** The visited labels. */
    @NonNull
    private final List<Label> visitedLabels;
    /** The jump targets for current line. */
    @NonNull
    private final List<Label> jumpTargetsForCurrentLine;
    /** The pending branches. */
    @NonNull
    private final List<Integer> pendingBranches;
    /** The line expecting instruction after jump. */
    @NonNegative
    private int lineExpectingInstructionAfterJump;
    /** The assert found in current line. */
    private boolean assertFoundInCurrentLine;
    /** The ignore until next label. */
    private boolean ignoreUntilNextLabel;
    /** The found potential boolean expression value. */
    @NonNegative
    private int foundPotentialBooleanExpressionValue;
    /** The ignore until next switch. */
    @NonNegative
    private int ignoreUntilNextSwitch;

    /**
     * Instantiates a new cfg tracking.
     *
     * @param lineCoverageInfo
     *            the line coverage info
     */
    CFGTracking(@NonNull PerFileLineCoverage lineCoverageInfo) {
        this.lineCoverageInfo = lineCoverageInfo;
        visitedLabels = new ArrayList<>();
        jumpTargetsForCurrentLine = new ArrayList<>(4);
        pendingBranches = new ArrayList<>(6);
    }

    /**
     * Start new line.
     */
    void startNewLine() {
        if (!pendingBranches.isEmpty()) {
            pendingBranches.clear();
        }

        jumpTargetsForCurrentLine.clear();
    }

    /**
     * After new label.
     *
     * @param currentLine
     *            the current line
     * @param label
     *            the label
     */
    void afterNewLabel(@NonNegative int currentLine, @NonNull Label label) {
        if (ignoreUntilNextLabel || ignoreUntilNextSwitch > 0) {
            ignoreUntilNextLabel = false;
            return;
        }

        visitedLabels.add(label);

        int jumpTargetIndex = jumpTargetsForCurrentLine.indexOf(label);

        if (jumpTargetIndex >= 0) {
            label.jumpTargetLine = label.line > 0 ? label.line : currentLine;
            int targetBranchIndex = 2 * jumpTargetIndex + 1;
            pendingBranches.add(targetBranchIndex);
            assertFoundInCurrentLine = false;
        }

        foundPotentialBooleanExpressionValue = 0;
    }

    /**
     * After goto.
     */
    void afterGoto() {
        assertFoundInCurrentLine = false;

        if (foundPotentialBooleanExpressionValue == 1) {
            foundPotentialBooleanExpressionValue = 2;
        }
    }

    /**
     * Register both edges before emitting the jump.
     *
     * @param methodModifier
     *            the method modifier
     * @param jumpSource
     *            the jump source
     * @param jumpTarget
     *            the jump target
     *
     * @return the int
     */
    int registerConditionalJump(@NonNull MethodModifier methodModifier, @NonNull Label jumpSource,
            @NonNull Label jumpTarget) {
        int currentLine = methodModifier.currentLine;

        if (currentLine == 0 || ignoreUntilNextLabel || ignoreUntilNextSwitch > 0
                || visitedLabels.contains(jumpTarget)) {
            assertFoundInCurrentLine = false;
            return -1;
        }

        jumpSource.jumpTargetLine = currentLine;

        LineCoverageData lineData = lineCoverageInfo.getOrCreateLineData(currentLine);
        int sourceBranchIndex = lineData.addBranchingPoint(jumpSource, jumpTarget);
        jumpTargetsForCurrentLine.add(jumpTarget);
        pendingBranches.add(sourceBranchIndex);

        if (assertFoundInCurrentLine) {
            BranchCoverageData branchData = lineCoverageInfo.getBranchData(currentLine, sourceBranchIndex + 1);
            branchData.markAsUnreachable();
        }

        return sourceBranchIndex;
    }

    /**
     * After conditional jump.
     *
     * @param methodModifier
     *            the method modifier
     */
    void afterConditionalJump(@NonNull MethodModifier methodModifier) {
        lineExpectingInstructionAfterJump = 0;
        generateCallToRegisterBranchTargetExecutionIfPending(methodModifier);
        lineExpectingInstructionAfterJump = methodModifier.currentLine;
    }

    /**
     * Generate call to register branch target execution if pending.
     *
     * @param methodModifier
     *            the method modifier
     */
    void generateCallToRegisterBranchTargetExecutionIfPending(@NonNull MethodModifier methodModifier) {
        if (ignoreUntilNextLabel || ignoreUntilNextSwitch > 0) {
            return;
        }

        foundPotentialBooleanExpressionValue = 0;

        if (!pendingBranches.isEmpty()) {
            for (Integer pendingBranchIndex : pendingBranches) {
                methodModifier.generateCallToRegisterBranchTargetExecution(pendingBranchIndex);
            }

            pendingBranches.clear();
        }

        if (lineExpectingInstructionAfterJump > 0) {
            if (methodModifier.currentLine > lineExpectingInstructionAfterJump) {
                lineCoverageInfo.markLastLineSegmentAsEmpty(lineExpectingInstructionAfterJump);
            }

            lineExpectingInstructionAfterJump = 0;
        }
    }

    /**
     * Has only one label being visited.
     *
     * @return true, if successful
     */
    boolean hasOnlyOneLabelBeingVisited() {
        return visitedLabels.size() == 1;
    }

    /**
     * Register assert found in current line.
     */
    void registerAssertFoundInCurrentLine() {
        assertFoundInCurrentLine = true;
        ignoreUntilNextLabel = true;
    }

    /**
     * Before no operand instruction.
     *
     * @param methodModifier
     *            the method modifier
     * @param opcode
     *            the opcode
     */
    void beforeNoOperandInstruction(@NonNull MethodModifier methodModifier, @NonNegative int opcode) {
        if ((opcode == ICONST_0 || opcode == ICONST_1) && foundPotentialBooleanExpressionValue == 0) {
            generateCallToRegisterBranchTargetExecutionIfPending(methodModifier);
            foundPotentialBooleanExpressionValue = 1;
        } else {
            generateCallToRegisterBranchTargetExecutionIfPending(methodModifier);
        }
    }

    /**
     * After method instruction.
     *
     * @param opcode
     *            the opcode
     * @param owner
     *            the owner
     * @param name
     *            the name
     */
    void afterMethodInstruction(@NonNegative int opcode, @NonNull String owner, @NonNull String name) {
        if (opcode == INVOKEVIRTUAL && "hashCode".equals(name) && "java/lang/String".equals(owner)
                && ignoreUntilNextSwitch == 0) {
            ignoreUntilNextSwitch = 1;
        }
    }

    /**
     * Before lookup switch instruction.
     */
    void beforeLookupSwitchInstruction() {
        if (ignoreUntilNextSwitch == 1) {
            ignoreUntilNextSwitch = 2;
        }
    }
}
