/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import mockit.asm.controlFlow.Label;
import mockit.coverage.lines.LineCoverageData;
import mockit.coverage.lines.PerFileLineCoverage;

import org.junit.jupiter.api.Test;

/**
 * The Class CallPointSelectionTest.
 */
class CallPointSelectionTest {
    /**
     * Instantiates a new call point selection test.
     */
    CallPointSelectionTest() {
    }

    /**
     * Caller.
     *
     * @param method
     *            the method
     * @param line
     *            the line
     *
     * @return the stack trace element
     */
    private static StackTraceElement caller(String method, int line) {
        return new StackTraceElement("otherTests.coverage.CallPointProgram", method, "CallPointProgram.java", line);
    }

    /**
     * Find.
     *
     * @param callers
     *            the callers
     *
     * @return the call point
     */
    private static CallPoint find(StackTraceElement... callers) {
        Throwable failure = new Throwable();
        StackTraceElement[] stack = new StackTraceElement[callers.length + 2];
        stack[0] = stack[1] = new StackTraceElement("mockit.coverage.TestRun", "lineExecuted", "TestRun.java", 1);
        System.arraycopy(callers, 0, stack, 2, callers.length);
        failure.setStackTrace(stack);
        return CallPoint.create(failure);
    }

    /**
     * Skips framework and unresolved frames and recognizes legacy tests.
     */
    @Test
    void skipsFrameworkAndUnresolvedFramesAndRecognizesLegacyTests() {
        for (String name : List.of("java.lang.Thread", "javax.sql.DataSource", "jakarta.servlet.Servlet",
                "sun.io.Reader", "org.junit.Assert", "org.testng.Assert", "mockit.Mock", "missing.Example")) {
            assertNull(find(new StackTraceElement(name, "test", "Example.java", 2)));
        }
        StackTraceElement legacy = new StackTraceElement("otherTests.JUnit38StyleTest",
                "testUseClassMockedInPreviousJUnit4TestClass", "JUnit38StyleTest.java", 42);
        CallPoint found = find(caller("firstCaller", -1), caller("missing", 1), caller("main", 2), legacy);
        assertEquals(legacy, found.getStackTraceElement());
        assertFalse(found.isSameTestMethod(find(caller("firstCaller", 10))));
    }

    /**
     * Counts repeated calls without losing distinct lines or methods.
     */
    @Test
    void countsRepeatedCallsWithoutLosingDistinctLinesOrMethods() {
        PerFileLineCoverage file = new PerFileLineCoverage();
        file.addLine(7);
        LineCoverageData line = file.getOrCreateLineData(7);
        assertEquals(0, line.getNumberOfBranchingSourcesAndTargets());
        assertEquals(0, line.getNumberOfCoveredBranchingSourcesAndTargets());
        for (int number : new int[] { 10, 11, 10 }) {
            file.registerExecution(7, find(caller("firstCaller", number)));
        }
        file.registerExecution(7, find(caller("secondCaller", 10)));
        assertEquals(4, file.getExecutionCount(7));
        assertEquals(3, line.getCallPoints().size());
        assertEquals(1, line.getCallPoints().get(0).getRepetitionCount());
    }

    /**
     * Distinguishes same line and cross line branch targets.
     */
    @Test
    void distinguishesSameLineAndCrossLineBranchTargets() {
        PerFileLineCoverage file = new PerFileLineCoverage();
        file.addLine(7);
        LineCoverageData line = file.getOrCreateLineData(7);
        Label start = new Label();
        Label same = new Label();
        Label next = new Label();
        start.line = same.line = 7;
        next.line = 8;
        int local = line.addBranchingPoint(start, same);
        int across = line.addBranchingPoint(start, next);
        assertEquals(4, line.getNumberOfSegments());
        assertEquals(4, line.getNumberOfBranchingSourcesAndTargets());
        assertEquals(0, line.getNumberOfCoveredBranchingSourcesAndTargets());
        file.registerExecution(7, null);
        file.registerExecution(7, local, null);
        file.registerExecution(7, across + 1, null);
        assertEquals(2, line.getNumberOfCoveredBranchingSourcesAndTargets());
        assertEquals(2, file.getLineData(7).getNumberOfCoveredSegments());
        line.getBranchData(local + 1).markAsUnreachable();
        assertTrue(line.getBranchData(local + 1).isCovered());
        assertEquals(3, line.getNumberOfCoveredBranchingSourcesAndTargets());
        assertEquals(3, file.getLineData(7).getNumberOfCoveredSegments());
    }
}
