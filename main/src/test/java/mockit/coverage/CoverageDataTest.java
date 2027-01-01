/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.dataItems.PerFileDataCoverage;

import org.junit.jupiter.api.Test;

/**
 * The Class CoverageDataTest.
 */
final class CoverageDataTest {
    /**
     * Instantiates a new coverage data test.
     */
    CoverageDataTest() {
    }

    /**
     * Percentages weight items and ignore files without measurable code.
     */
    @Test
    void percentagesWeightItemsAndIgnoreFilesWithoutMeasurableCode() {
        CoverageData data = new CoverageData();
        data.getOrAddFile("app/Empty.java", "itf");
        FileCoverageData file = data.getOrAddFile("app/Order.java", null);
        assertSame(file, data.getOrAddFile("app/Order.java", "cls"));
        assertEquals("cls", file.kindOfTopLevelType);
        file.lineCoverageInfo.addLine(1);
        file.lineCoverageInfo.addLine(2);
        file.lineCoverageInfo.registerExecution(1, null);
        data.getOrAddFile("lib/Item.java", "cls").lineCoverageInfo.addLine(1);
        assertEquals(50, data.getPercentage("app/"));
        assertEquals(33, data.getPercentage(null));
        assertEquals(0, data.getSmallestPerFilePercentage());
        assertEquals(-1, data.getPercentage("unknown/"));
    }

    /**
     * Retains available classes from directories and jars.
     */
    @Test
    void retainsAvailableClassesFromDirectoriesAndJars() {
        CoverageData data = new CoverageData();
        data.getOrAddFile("mockit/coverage/CoverageDataTest.java", "cls");
        data.getOrAddFile("org/junit/jupiter/api/Test.java", "ant");
        data.getOrAddFile("missing/Gone.java", "cls");
        data.fillLastModifiedTimesForAllClassFiles();
        assertEquals(List.of("mockit/coverage/CoverageDataTest.java", "org/junit/jupiter/api/Test.java"),
                List.copyOf(data.getFileToFileData().keySet()));
    }

    /**
     * Unread assignments are tracked per owner and repeated writes count once for coverage.
     */
    @Test
    void unreadAssignmentsAreTrackedPerOwnerAndRepeatedWritesCountOnceForCoverage() {
        PerFileDataCoverage fields = new PerFileDataCoverage();
        assertEquals(-1, fields.getCoveragePercentage());
        fields.addField("Order", "price", false);
        fields.addField("Order", "price", false);
        fields.addField("Order", "count", true);
        Object other = new Object();
        fields.registerAssignmentToInstanceField(this, "Order.price");
        fields.registerAssignmentToInstanceField(other, "Order.price");
        fields.registerAssignmentToInstanceField(other, "Order.price");
        fields.registerReadOfInstanceField(this, "Order.price");
        fields.registerAssignmentToStaticField("Order.count");
        fields.registerReadOfStaticField("Order.count");
        assertEquals(List.of(System.identityHashCode(other)),
                fields.getInstanceFieldData("Order.price").getOwnerInstancesWithUnreadAssignments());
        assertEquals(3, fields.getInstanceFieldData("Order.price").getWriteCount());
        assertEquals(50, fields.getCoveragePercentage());
        assertTrue(fields.isCovered("Order.count"));
    }
}
