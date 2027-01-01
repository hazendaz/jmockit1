/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import mockit.AgentProcess;
import mockit.asm.controlFlow.Label;
import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.dataItems.PerFileDataCoverage;
import mockit.coverage.lines.PerFileLineCoverage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Note: TestRun.lineExecuted/branchExecuted/fieldAssigned/fieldRead all delegate to the process-wide
// CoverageData.instance() singleton, so each test below uses its own uniquely named "source file" to avoid
// interfering with other tests. Only the isolated child may permanently disable recording.
/**
 * The Class TestRunTest.
 */
final class TestRunTest {

    /**
     * Instantiates a new test run test.
     */
    TestRunTest() {
    }

    /**
     * Line executed increments the execution count for the given line.
     */
    @Test
    void lineExecutedIncrementsTheExecutionCountForTheGivenLine() {
        FileCoverageData fileData = CoverageData.instance().getOrAddFile("mockit/coverage/TestRunTest$line.java",
                "class");
        fileData.lineCoverageInfo.addLine(3);

        TestRun.lineExecuted(fileData.index, 3);
        TestRun.lineExecuted(fileData.index, 3);

        assertEquals(2, fileData.lineCoverageInfo.getExecutionCount(3));
    }

    /**
     * Branch executed increments the execution count for a valid branch.
     */
    @Test
    void branchExecutedIncrementsTheExecutionCountForAValidBranch() {
        FileCoverageData fileData = CoverageData.instance().getOrAddFile("mockit/coverage/TestRunTest$branch.java",
                "class");
        PerFileLineCoverage lineCoverage = fileData.lineCoverageInfo;
        lineCoverage.addLine(7);

        Label source = new Label();
        source.line = 7;
        Label target = new Label();
        target.line = 9;
        int branchIndex = lineCoverage.getOrCreateLineData(7).addBranchingPoint(source, target);

        TestRun.branchExecuted(fileData.index, 7, branchIndex);

        assertEquals(1, lineCoverage.getBranchData(7, branchIndex).getExecutionCount());
    }

    /**
     * Field assigned and read are registered for static fields.
     */
    @Test
    void fieldAssignedAndReadAreRegisteredForStaticFields() {
        String file = "mockit/coverage/TestRunTest$staticField.java";
        FileCoverageData fileData = CoverageData.instance().getOrAddFile(file, "class");
        PerFileDataCoverage dataCoverage = fileData.dataCoverageInfo;
        dataCoverage.addField("SomeClass", "someStaticField", true);

        String classAndField = "SomeClass.someStaticField";
        TestRun.fieldAssigned(file, classAndField);
        TestRun.fieldRead(file, classAndField);

        assertTrue(dataCoverage.isCovered(classAndField));
    }

    /**
     * Field assigned and read are registered for instance fields.
     */
    @Test
    void fieldAssignedAndReadAreRegisteredForInstanceFields() {
        String file = "mockit/coverage/TestRunTest$instanceField.java";
        FileCoverageData fileData = CoverageData.instance().getOrAddFile(file, "class");
        PerFileDataCoverage dataCoverage = fileData.dataCoverageInfo;
        dataCoverage.addField("SomeClass", "someInstanceField", false);

        Object instance = new Object();
        String classAndField = "SomeClass.someInstanceField";
        TestRun.fieldAssigned(instance, file, classAndField);
        TestRun.fieldRead(instance, file, classAndField);

        assertTrue(dataCoverage.isCovered(classAndField));
    }

    /**
     * Checks if is terminated is false under normal test execution.
     */
    @Test
    void isTerminatedIsFalseUnderNormalTestExecution() {
        assertFalse(TestRun.isTerminated());
    }

    /**
     * Ignores all late probes after termination.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void ignoresAllLateProbesAfterTermination(@TempDir Path dir) throws Exception {
        String output = AgentProcess.run(dir, TestRunTest.class.getName(), "", List.of());
        assertTrue(output.contains("late probes ignored"), output);
    }

    // Termination is permanent, so this runs only in the child JVM.
    /**
     * Main.
     *
     * @param args
     *            the args
     */
    public static void main(String[] args) {
        String source = "example/Late.java";
        FileCoverageData data = CoverageData.instance().getOrAddFile(source, "cls");
        data.lineCoverageInfo.addLine(3);
        Label start = new Label();
        Label end = new Label();
        start.line = end.line = 3;
        int branch = data.lineCoverageInfo.getOrCreateLineData(3).addBranchingPoint(start, end);
        data.dataCoverageInfo.addField("Late", "count", true);
        data.dataCoverageInfo.addField("Late", "name", false);
        TestRun.lineExecuted(data.index, 3);
        TestRun.branchExecuted(data.index, 3, branch);
        TestRun.terminate();
        assertTrue(TestRun.isTerminated());
        TestRun.lineExecuted(data.index, 3);
        TestRun.branchExecuted(data.index, 3, branch);
        TestRun.fieldAssigned(source, "Late.count");
        TestRun.fieldRead(source, "Late.count");
        TestRun.fieldAssigned(args, source, "Late.name");
        TestRun.fieldRead(args, source, "Late.name");
        assertEquals(1, data.lineCoverageInfo.getExecutionCount(3));
        assertEquals(1, data.lineCoverageInfo.getBranchData(3, branch).getExecutionCount());
        var count = data.dataCoverageInfo.getStaticFieldData("Late.count");
        var name = data.dataCoverageInfo.getInstanceFieldData("Late.name");
        assertEquals(0, count.getReadCount());
        assertEquals(0, count.getWriteCount());
        assertEquals(0, name.getReadCount());
        assertEquals(0, name.getWriteCount());
        System.out.println("late probes ignored");
    }
}
