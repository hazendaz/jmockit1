/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.dataCoverage;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.coverage.dataItems.FieldData;
import mockit.coverage.dataItems.InstanceFieldData;
import mockit.coverage.dataItems.PerFileDataCoverage;
import mockit.coverage.dataItems.StaticFieldData;
import mockit.coverage.reporting.parsing.FileParser;
import mockit.coverage.reporting.parsing.LineElement;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class DataCoverageOutput.
 */
public final class DataCoverageOutput {
    /** The opening tag. */
    @NonNull
    private final StringBuilder openingTag;
    /** The coverage info. */
    @NonNull
    private final PerFileDataCoverage coverageInfo;
    /** The next field. */
    @NonNegative
    private int nextField;
    /** The class and field names. */
    @Nullable
    private String classAndFieldNames;
    /** The class name. */
    @Nullable
    private String className;
    /** The field name. */
    @Nullable
    private String fieldName;

    /**
     * Instantiates a new data coverage output.
     *
     * @param coverageInfo
     *            the coverage info
     */
    public DataCoverageOutput(@NonNull PerFileDataCoverage coverageInfo) {
        openingTag = new StringBuilder(50);
        this.coverageInfo = coverageInfo;
        moveToNextField();
    }

    /**
     * Move to next field.
     */
    private void moveToNextField() {
        if (nextField >= coverageInfo.allFields.size()) {
            classAndFieldNames = null;
            className = null;
            fieldName = null;
            return;
        }

        classAndFieldNames = coverageInfo.allFields.get(nextField);
        nextField++;

        int p = classAndFieldNames.indexOf('.');
        className = classAndFieldNames.substring(0, p);
        fieldName = classAndFieldNames.substring(p + 1);
    }

    /**
     * Write coverage info if line starts a new field declaration.
     *
     * @param fileParser
     *            the file parser
     */
    public void writeCoverageInfoIfLineStartsANewFieldDeclaration(@NonNull FileParser fileParser) {
        if (classAndFieldNames != null) {
            assert className != null;

            if (className.equals(fileParser.getCurrentlyPendingClass())) {
                LineElement initialLineElement = fileParser.lineParser.getInitialElement();

                assert fieldName != null;
                LineElement elementWithFieldName = initialLineElement.findWord(fieldName);

                if (elementWithFieldName != null) {
                    buildOpeningTagForFieldWrapper();
                    elementWithFieldName.wrapText(openingTag.toString(), "</span>");
                    moveToNextField();
                }
            }
        }
    }

    /**
     * Build opening tag for field wrapper.
     */
    private void buildOpeningTagForFieldWrapper() {
        openingTag.setLength(0);
        openingTag.append("<span class='");

        assert classAndFieldNames != null;
        StaticFieldData staticData = coverageInfo.getStaticFieldData(classAndFieldNames);
        boolean staticField = staticData != null;
        openingTag.append(staticField ? "static" : "instance");

        openingTag.append(coverageInfo.isCovered(classAndFieldNames) ? " cvd" : " uncvd");

        InstanceFieldData instanceData = coverageInfo.getInstanceFieldData(classAndFieldNames);

        if (staticField || instanceData != null) {
            openingTag.append("' title='");
            appendAccessCounts(staticField ? staticData : instanceData);
        }

        openingTag.append("'>");
    }

    /**
     * Append access counts.
     *
     * @param fieldData
     *            the field data
     */
    private void appendAccessCounts(@NonNull FieldData fieldData) {
        openingTag.append("Reads: ").append(fieldData.getReadCount());
        openingTag.append(" Writes: ").append(fieldData.getWriteCount());
    }
}
