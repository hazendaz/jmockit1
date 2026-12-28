/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import mockit.asm.controlFlow.Label;
import mockit.coverage.CallPoint;
import mockit.coverage.lines.PerFileLineCoverage;

import org.junit.jupiter.api.Test;

/**
 * The Class LineMergeTest.
 */
class LineMergeTest {
    /**
     * Instantiates a new line merge test.
     */
    LineMergeTest() {
    }

    /**
     * Round trip.
     *
     * @param lines
     *            the lines
     *
     * @return the per file line coverage
     *
     * @throws Exception
     *             the exception
     */
    private static PerFileLineCoverage roundTrip(PerFileLineCoverage lines) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buffer)) {
            out.writeObject(lines);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray()))) {
            return (PerFileLineCoverage) in.readObject();
        }
    }

    /**
     * Plain hits and unequal ranges merge in either order.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void plainHitsAndUnequalRangesMergeInEitherOrder() throws Exception {
        PerFileLineCoverage shortRun = new PerFileLineCoverage();
        shortRun.addLine(1);
        shortRun.addLine(2);
        shortRun.registerExecution(1, null);
        PerFileLineCoverage longRun = new PerFileLineCoverage();
        longRun.addLine(1);
        longRun.addLine(2);
        longRun.addLine(50);
        longRun.addLine(90);
        longRun.registerExecution(1, null);
        longRun.registerExecution(2, null);
        longRun.registerExecution(50, null);

        for (boolean reverse : new boolean[] { false, true }) {
            PerFileLineCoverage merged = roundTrip(reverse ? longRun : shortRun);
            merged.getCoveragePercentage();
            merged.mergeInformation(roundTrip(reverse ? shortRun : longRun));
            assertEquals(90, merged.getLineCount());
            assertEquals(4, merged.getTotalItems());
            assertEquals(3, merged.getCoveredItems());
            assertEquals(75, merged.getCoveragePercentage());
            assertEquals(2, merged.getExecutionCount(1));
            assertEquals(1, merged.getExecutionCount(2));
            assertEquals(1, merged.getExecutionCount(50));
            assertEquals(0, merged.getExecutionCount(90));
        }
    }

    /**
     * Branched.
     *
     * @param target
     *            the target
     *
     * @return the per file line coverage
     */
    private static PerFileLineCoverage branched(int target) {
        PerFileLineCoverage lines = new PerFileLineCoverage();
        lines.addLine(1);
        Label source = new Label();
        source.line = 1;
        Label destination = new Label();
        destination.line = target;
        lines.getOrCreateLineData(1).addBranchingPoint(source, destination);
        return lines;
    }

    /**
     * Merges compatible branches only.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void mergesCompatibleBranchesOnly() throws Exception {
        PerFileLineCoverage merged = new PerFileLineCoverage();
        merged.addLine(1);
        assertEquals(0, merged.getCoveredItems());
        PerFileLineCoverage first = branched(1);
        first.registerExecution(1, null);
        first.registerExecution(1, 0, null);
        merged.mergeInformation(roundTrip(first));
        assertEquals(2, merged.getCoveredItems());
        PerFileLineCoverage second = branched(1);
        second.registerExecution(1, null);
        second.registerExecution(1, 1, null);
        merged.mergeInformation(roundTrip(second));
        assertEquals(3, merged.getCoveredItems());
        PerFileLineCoverage different = branched(2);
        different.registerExecution(1, null);
        different.registerExecution(1, 0, null);
        merged.mergeInformation(roundTrip(different));
        assertEquals(3, merged.getExecutionCount(1));
        assertEquals(1, merged.getBranchData(1, 0).getExecutionCount());
    }

    /**
     * Retains call points alongside plain hits.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void retainsCallPointsAlongsidePlainHits() throws Exception {
        CallPoint point = CallPointTest.captureCallPoint();
        assertNotNull(point);
        PerFileLineCoverage detailed = new PerFileLineCoverage();
        detailed.addLine(1);
        detailed.getOrCreateLineData(1);
        detailed.registerExecution(1, point);
        PerFileLineCoverage plain = new PerFileLineCoverage();
        plain.addLine(1);
        plain.registerExecution(1, null);
        plain.mergeInformation(roundTrip(detailed));
        assertEquals(2, plain.getLineData(1).getExecutionCount());
        assertEquals(1, plain.getLineData(1).getCallPoints().size());
    }
}
