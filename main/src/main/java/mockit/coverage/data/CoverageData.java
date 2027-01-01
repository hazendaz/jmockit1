/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.data;

import static mockit.internal.util.Utilities.sameInstance;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import mockit.coverage.CoveragePaths;
import mockit.coverage.CoveragePercentage;
import mockit.internal.util.Utilities;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Coverage data captured for all source files exercised during a test run.
 */
public final class CoverageData implements Serializable {
    /** The serial version uid. */
    private static final long serialVersionUID = -4860004226098360259L;
    /** The instance. */
    @NonNull
    private static final CoverageData instance = new CoverageData();

    /**
     * Instance.
     *
     * @return the coverage data
     */
    @NonNull
    public static CoverageData instance() {
        return instance;
    }

    /** The with call points. */
    private boolean withCallPoints;

    /** The file to file data. */
    @NonNull
    private final Map<String, FileCoverageData> fileToFileData = new LinkedHashMap<>();
    /** The indexed file data. */
    @NonNull
    private final List<FileCoverageData> indexedFileData = new ArrayList<>(100);

    /**
     * Instantiates a new coverage data.
     */
    public CoverageData() {
    }

    /**
     * Checks if is with call points.
     *
     * @return true, if successful
     */
    public boolean isWithCallPoints() {
        return withCallPoints;
    }

    /**
     * Sets the with call points.
     *
     * @param withCallPoints
     *            the with call points
     */
    public void setWithCallPoints(boolean withCallPoints) {
        this.withCallPoints = withCallPoints;
    }

    /**
     * Gets the file to file data.
     *
     * @return the file to file data
     */
    @NonNull
    public Map<String, FileCoverageData> getFileToFileData() {
        return fileToFileData;
    }

    /**
     * Get or add file.
     *
     * @param file
     *            the file
     * @param kindOfTopLevelType
     *            the kind of top level type
     *
     * @return the file coverage data
     */
    @NonNull
    public synchronized FileCoverageData getOrAddFile(@NonNull String file, @Nullable String kindOfTopLevelType) {
        FileCoverageData fileData = fileToFileData.get(file);

        // For a class with nested/inner classes, a previous class in the same source file may already have been added.
        if (fileData == null) {
            int fileIndex = indexedFileData.size();
            fileData = new FileCoverageData(fileIndex, kindOfTopLevelType);
            indexedFileData.add(fileData);
            fileToFileData.put(file, fileData);
        } else if (kindOfTopLevelType != null) {
            fileData.kindOfTopLevelType = kindOfTopLevelType;
        }

        return fileData;
    }

    /**
     * Get file data.
     *
     * @param file
     *            the file
     *
     * @return the file coverage data
     */
    @NonNull
    public synchronized FileCoverageData getFileData(@NonNull String file) {
        return fileToFileData.get(file);
    }

    /**
     * Get file data.
     *
     * @param fileIndex
     *            the file index
     *
     * @return the file coverage data
     */
    @NonNull
    public synchronized FileCoverageData getFileData(@NonNegative int fileIndex) {
        return indexedFileData.get(fileIndex);
    }

    /**
     * Checks if is empty.
     *
     * @return true, if successful
     */
    public boolean isEmpty() {
        return fileToFileData.isEmpty();
    }

    /**
     * Clear.
     */
    public void clear() {
        fileToFileData.clear();
    }

    /**
     * Computes the coverage percentage over a subset of the available source files.
     *
     * @param fileNamePrefix
     *            a regular expression for matching the names of the source files to be considered, or <code>null</code>
     *            to consider <em>all</em> files
     *
     * @return the computed percentage from <code>0</code> to <code>100</code> (inclusive), or <code>-1</code> if no
     *         meaningful value could be computed
     */
    public int getPercentage(@Nullable String fileNamePrefix) {
        int coveredItems = 0;
        int totalItems = 0;

        for (Entry<String, FileCoverageData> fileAndFileData : fileToFileData.entrySet()) {
            String sourceFile = fileAndFileData.getKey();

            if (fileNamePrefix == null || sourceFile.startsWith(fileNamePrefix)) {
                FileCoverageData fileData = fileAndFileData.getValue();
                coveredItems += fileData.getCoveredItems();
                totalItems += fileData.getTotalItems();
            }
        }

        return CoveragePercentage.calculate(coveredItems, totalItems);
    }

    /**
     * Finds the source file with the smallest coverage percentage.
     *
     * @return the percentage value for the file found, or <code>Integer.MAX_VALUE</code> if no file is found with a
     *         meaningful percentage
     */
    @NonNegative
    public int getSmallestPerFilePercentage() {
        int minPercentage = Integer.MAX_VALUE;

        for (FileCoverageData fileData : fileToFileData.values()) {
            if (!fileData.wasLoadedAfterTestCompletion()) {
                int percentage = fileData.getCoveragePercentage();

                if (percentage >= 0 && percentage < minPercentage) {
                    minPercentage = percentage;
                }
            }
        }

        return minPercentage;
    }

    /**
     * Fill last modified times for all class files.
     */
    public void fillLastModifiedTimesForAllClassFiles() {
        for (Iterator<Entry<String, FileCoverageData>> itr = fileToFileData.entrySet().iterator(); itr.hasNext();) {
            Entry<String, FileCoverageData> fileAndFileData = itr.next();
            long lastModified = getLastModifiedTimeForClassFile(fileAndFileData.getKey());

            if (lastModified > 0L) {
                FileCoverageData fileCoverageData = fileAndFileData.getValue();
                fileCoverageData.lastModified = lastModified;
                continue;
            }

            itr.remove();
        }
    }

    /**
     * Get last modified time for class file.
     *
     * @param sourceFilePath
     *            the source file path
     *
     * @return the long
     */
    private long getLastModifiedTimeForClassFile(@NonNull String sourceFilePath) {
        String sourceFilePathNoExt = sourceFilePath.substring(0, sourceFilePath.lastIndexOf('.'));
        String className = sourceFilePathNoExt.replace('/', '.');

        Class<?> coveredClass = findCoveredClass(className);

        if (coveredClass == null) {
            return 0L;
        }

        String locationPath = Utilities.getClassFileLocationPath(coveredClass);

        if (locationPath.endsWith(".jar")) {
            try {
                return getLastModifiedTimeFromJarEntry(sourceFilePathNoExt, locationPath);
            } catch (IOException ignore) {
                return 0L;
            }
        }

        Path pathToClassFile = Path.of(locationPath).resolve(sourceFilePathNoExt + ".class");

        return pathToClassFile.toFile().lastModified();
    }

    /**
     * Get last modified time from jar entry.
     *
     * @param sourceFilePathNoExt
     *            the source file path no ext
     * @param locationPath
     *            the location path
     *
     * @return the long
     *
     * @throws IOException
     *             the io exception
     */
    private static long getLastModifiedTimeFromJarEntry(@NonNull String sourceFilePathNoExt,
            @NonNull String locationPath) throws IOException {

        try (JarFile jarFile = new JarFile(locationPath)) {
            JarEntry classEntry = jarFile.getJarEntry(sourceFilePathNoExt + ".class");
            return classEntry.getTime();
        }
    }

    /**
     * Find covered class.
     *
     * @param className
     *            the class name
     *
     * @return the class
     */
    @Nullable
    private Class<?> findCoveredClass(@NonNull String className) {
        ClassLoader currentCL = getClass().getClassLoader();
        Class<?> coveredClass = loadClass(className, currentCL);

        if (coveredClass == null) {
            ClassLoader systemCL = ClassLoader.getSystemClassLoader();

            if (!sameInstance(systemCL, currentCL)) {
                coveredClass = loadClass(className, systemCL);
            }

            if (coveredClass == null) {
                ClassLoader contextCL = Thread.currentThread().getContextClassLoader();

                if (contextCL != null && !sameInstance(contextCL, systemCL)) {
                    coveredClass = loadClass(className, contextCL);
                }
            }
        }

        return coveredClass;
    }

    /**
     * Load class.
     *
     * @param className
     *            the class name
     * @param loader
     *            the loader
     *
     * @return the class
     */
    @Nullable
    private static Class<?> loadClass(@NonNull String className, @Nullable ClassLoader loader) {
        try {
            return Class.forName(className, false, loader);
        } catch (ClassNotFoundException | NoClassDefFoundError ignore) {
            return null;
        }
    }

    /**
     * Reads a serialized <code>CoverageData</code> object from the given file (normally, a "<code>coverage.ser</code>"
     * file generated at the end of a previous test run).
     *
     * @param dataFile
     *            the ".ser" file containing a serialized <code>CoverageData</code> instance
     *
     * @return a new object containing all coverage data resulting from a previous test run
     *
     * @throws IOException
     *             the io exception
     */
    @NonNull
    public static CoverageData readDataFromFile(@NonNull File dataFile) throws IOException {
        if (Files.size(dataFile.toPath()) > 256L * 1024 * 1024) {
            throw new InvalidObjectException("Coverage data exceeds 256 MiB");
        }
        try (ObjectInputStream input = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(dataFile.toPath())))) {
            input.setObjectInputFilter(ObjectInputFilter.Config
                    .createFilter("maxdepth=64;maxrefs=5000000;maxarray=2000000;maxbytes=268435456;"
                            + "mockit.coverage.data.CoverageData;mockit.coverage.data.FileCoverageData;"
                            + "mockit.coverage.dataItems.PerFileDataCoverage;mockit.coverage.dataItems.FieldData;"
                            + "mockit.coverage.dataItems.StaticFieldData;mockit.coverage.dataItems.InstanceFieldData;"
                            + "mockit.coverage.lines.PerFileLineCoverage;mockit.coverage.lines.LineCoverageData;"
                            + "mockit.coverage.lines.LineSegmentData;mockit.coverage.lines.BranchCoverageData;mockit.coverage.CallPoint;"
                            + "java.lang.Object;java.lang.StackTraceElement;java.lang.Number;java.lang.Integer;java.lang.Boolean;"
                            + "java.util.HashMap;java.util.LinkedHashMap;java.util.Map$Entry;java.util.ArrayList;"
                            + "java.util.CollSer;java.util.ImmutableCollections$List*;java.util.Collections$EmptyList;!*"));
            Object root = input.readObject();
            if (!(root instanceof CoverageData)) {
                throw new InvalidObjectException("Expected JMockit coverage data");
            }
            CoverageData data = (CoverageData) root;
            for (String name : data.fileToFileData.keySet()) {
                if (name == null || !name.endsWith(".java") || !CoveragePaths.isRelativeName(name)) {
                    throw new InvalidObjectException("Invalid coverage source name");
                }
            }
            return data;
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                    "Serialized class in coverage data file \"" + dataFile + "\" not found in classpath", e);
        }
    }

    /**
     * Write data to file.
     *
     * @param dataFile
     *            the data file
     *
     * @throws IOException
     *             the io exception
     */
    public void writeDataToFile(@NonNull File dataFile) throws IOException {
        try (OutputStream outputStream = Files.newOutputStream(dataFile.toPath());
                BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(outputStream);
                ObjectOutputStream output = new ObjectOutputStream(bufferedOutputStream)) {
            output.writeObject(this);
        }
    }

    /**
     * Merge.
     *
     * @param previousData
     *            the previous data
     */
    public void merge(@NonNull CoverageData previousData) {
        withCallPoints |= previousData.withCallPoints;

        for (Entry<String, FileCoverageData> previousFileAndFileData : previousData.fileToFileData.entrySet()) {
            String previousFile = previousFileAndFileData.getKey();
            FileCoverageData previousFileData = previousFileAndFileData.getValue();
            FileCoverageData fileData = fileToFileData.get(previousFile);

            if (fileData == null) {
                fileToFileData.put(previousFile, previousFileData);
            } else if (fileData.lastModified > 0 && previousFileData.lastModified == fileData.lastModified) {
                fileData.mergeWithDataFromPreviousTestRun(previousFileData);
            }
        }
    }
}
