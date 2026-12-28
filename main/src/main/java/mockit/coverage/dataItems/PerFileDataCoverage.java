/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.dataItems;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import mockit.coverage.CoveragePercentage;
import mockit.coverage.data.PerFileCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class PerFileDataCoverage.
 */
public final class PerFileDataCoverage implements PerFileCoverage {
    /** The serial version uid. */
    private static final long serialVersionUID = -4561686103982673490L;

    /** The all fields. */
    @NonNull
    public final List<String> allFields = new ArrayList<>(2);
    /** The static fields data. */
    @NonNull
    public final Map<String, StaticFieldData> staticFieldsData = new LinkedHashMap<>();
    /** The instance fields data. */
    @NonNull
    public final Map<String, InstanceFieldData> instanceFieldsData = new LinkedHashMap<>();

    /** The covered data items. */
    private transient int coveredDataItems = -1;

    /**
     * Instantiates a new per file data coverage.
     */
    public PerFileDataCoverage() {
    }

    /**
     * Read object.
     *
     * @param in
     *            the in
     *
     * @throws IOException
     *             the io exception
     * @throws ClassNotFoundException
     *             the class not found exception
     */
    private void readObject(@NonNull ObjectInputStream in) throws IOException, ClassNotFoundException {
        coveredDataItems = -1;
        in.defaultReadObject();
    }

    /**
     * Add field.
     *
     * @param className
     *            the class name
     * @param fieldName
     *            the field name
     * @param isStatic
     *            the is static
     */
    public synchronized void addField(@NonNull String className, @NonNull String fieldName, boolean isStatic) {
        String classAndField = className + '.' + fieldName;

        if (!allFields.contains(classAndField)) {
            allFields.add(classAndField);
        }

        if (isStatic) {
            staticFieldsData.putIfAbsent(classAndField, new StaticFieldData());
        } else {
            instanceFieldsData.putIfAbsent(classAndField, new InstanceFieldData());
        }
    }

    /**
     * Is field with coverage data.
     *
     * @param classAndFieldNames
     *            the class and field names
     *
     * @return true, if successful
     */
    public synchronized boolean isFieldWithCoverageData(@NonNull String classAndFieldNames) {
        return instanceFieldsData.containsKey(classAndFieldNames) || staticFieldsData.containsKey(classAndFieldNames);
    }

    /**
     * Register assignment to static field.
     *
     * @param classAndFieldNames
     *            the class and field names
     */
    public synchronized void registerAssignmentToStaticField(@NonNull String classAndFieldNames) {
        StaticFieldData staticData = getStaticFieldData(classAndFieldNames);

        if (staticData != null) {
            staticData.registerAssignment();
        }
    }

    /**
     * Get static field data.
     *
     * @param classAndFieldNames
     *            the class and field names
     *
     * @return the static field data
     */
    @Nullable
    public synchronized StaticFieldData getStaticFieldData(@NonNull String classAndFieldNames) {
        return staticFieldsData.get(classAndFieldNames);
    }

    /**
     * Register read of static field.
     *
     * @param classAndFieldNames
     *            the class and field names
     */
    public synchronized void registerReadOfStaticField(@NonNull String classAndFieldNames) {
        StaticFieldData staticData = getStaticFieldData(classAndFieldNames);

        if (staticData != null) {
            staticData.registerRead();
        }
    }

    /**
     * Register assignment to instance field.
     *
     * @param instance
     *            the instance
     * @param classAndFieldNames
     *            the class and field names
     */
    public synchronized void registerAssignmentToInstanceField(@NonNull Object instance,
            @NonNull String classAndFieldNames) {
        InstanceFieldData instanceData = getInstanceFieldData(classAndFieldNames);

        if (instanceData != null) {
            instanceData.registerAssignment(instance);
        }
    }

    /**
     * Get instance field data.
     *
     * @param classAndFieldNames
     *            the class and field names
     *
     * @return the instance field data
     */
    @Nullable
    public synchronized InstanceFieldData getInstanceFieldData(@NonNull String classAndFieldNames) {
        return instanceFieldsData.get(classAndFieldNames);
    }

    /**
     * Register read of instance field.
     *
     * @param instance
     *            the instance
     * @param classAndFieldNames
     *            the class and field names
     */
    public synchronized void registerReadOfInstanceField(@NonNull Object instance, @NonNull String classAndFieldNames) {
        InstanceFieldData instanceData = getInstanceFieldData(classAndFieldNames);

        if (instanceData != null) {
            instanceData.registerRead(instance);
        }
    }

    /**
     * Has fields.
     *
     * @return true, if successful
     */
    public boolean hasFields() {
        return !allFields.isEmpty();
    }

    /**
     * Is covered.
     *
     * @param classAndFieldNames
     *            the class and field names
     *
     * @return true, if successful
     */
    public boolean isCovered(@NonNull String classAndFieldNames) {
        InstanceFieldData instanceData = getInstanceFieldData(classAndFieldNames);

        if (instanceData != null && instanceData.isCovered()) {
            return true;
        }

        StaticFieldData staticData = getStaticFieldData(classAndFieldNames);

        return staticData != null && staticData.isCovered();
    }

    @Override
    @NonNegative
    public int getTotalItems() {
        return staticFieldsData.size() + instanceFieldsData.size();
    }

    @Override
    @NonNegative
    public int getCoveredItems() {
        if (coveredDataItems >= 0) {
            return coveredDataItems;
        }

        coveredDataItems = 0;

        for (StaticFieldData staticData : staticFieldsData.values()) {
            if (staticData.isCovered()) {
                coveredDataItems++;
            }
        }

        for (InstanceFieldData instanceData : instanceFieldsData.values()) {
            if (instanceData.isCovered()) {
                coveredDataItems++;
            }
        }

        return coveredDataItems;
    }

    @Override
    public int getCoveragePercentage() {
        int totalFields = getTotalItems();

        if (totalFields == 0) {
            return -1;
        }

        int coveredFields = getCoveredItems();
        return CoveragePercentage.calculate(coveredFields, totalFields);
    }

    /**
     * Merge information.
     *
     * @param previousInfo
     *            the previous info
     */
    public void mergeInformation(@NonNull PerFileDataCoverage previousInfo) {
        addInfoFromPreviousTestRun(staticFieldsData, previousInfo.staticFieldsData);
        addFieldsFromPreviousTestRunIfAbsent(staticFieldsData, previousInfo.staticFieldsData);

        addInfoFromPreviousTestRun(instanceFieldsData, previousInfo.instanceFieldsData);
        addFieldsFromPreviousTestRunIfAbsent(instanceFieldsData, previousInfo.instanceFieldsData);
    }

    /**
     * Add info from previous test run.
     *
     * @param <FI>
     *            the fi
     * @param currentInfo
     *            the current info
     * @param previousInfo
     *            the previous info
     */
    private static <FI extends FieldData> void addInfoFromPreviousTestRun(@NonNull Map<String, FI> currentInfo,
            @NonNull Map<String, FI> previousInfo) {
        for (Entry<String, FI> nameAndInfo : currentInfo.entrySet()) {
            String fieldName = nameAndInfo.getKey();
            FieldData previousFieldInfo = previousInfo.get(fieldName);

            if (previousFieldInfo != null) {
                FieldData fieldInfo = nameAndInfo.getValue();
                fieldInfo.addCountsFromPreviousTestRun(previousFieldInfo);
            }
        }
    }

    /**
     * Add fields from previous test run if absent.
     *
     * @param <FI>
     *            the fi
     * @param currentInfo
     *            the current info
     * @param previousInfo
     *            the previous info
     */
    private static <FI extends FieldData> void addFieldsFromPreviousTestRunIfAbsent(
            @NonNull Map<String, FI> currentInfo, @NonNull Map<String, FI> previousInfo) {
        for (Entry<String, FI> nameAndInfo : previousInfo.entrySet()) {
            String fieldName = nameAndInfo.getKey();
            currentInfo.putIfAbsent(fieldName, previousInfo.get(fieldName));
        }
    }
}
