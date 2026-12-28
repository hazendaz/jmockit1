/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import mockit.coverage.Configuration;
import mockit.coverage.CoveragePaths;
import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.reporting.packages.IndexPage;
import mockit.coverage.reporting.sourceFiles.FileCoverageReport;
import mockit.coverage.reporting.sourceFiles.InputFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class CoverageReport.
 */
public final class CoverageReport {

    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(CoverageReport.class);

    /** The output dir. */
    @NonNull
    private final String outputDir;
    /** The output dir created. */
    private boolean outputDirCreated;
    /** The source dirs. */
    @Nullable
    private final List<File> sourceDirs;
    /** The file to file data. */
    @NonNull
    private final Map<String, FileCoverageData> fileToFileData;
    /** The package to files. */
    @NonNull
    private final Map<String, List<String>> packageToFiles;
    /** The with call points. */
    private final boolean withCallPoints;
    /** The source files not found. */
    @Nullable
    private final Collection<String> sourceFilesNotFound;

    /**
     * Instantiates a new coverage report.
     *
     * @param outputDir
     *            the output dir
     * @param outputDirCreated
     *            the output dir created
     * @param srcDirs
     *            the src dirs
     * @param coverageData
     *            the coverage data
     * @param withCallPoints
     *            the with call points
     */
    public CoverageReport(@NonNull String outputDir, boolean outputDirCreated, @Nullable String[] srcDirs,
            @NonNull CoverageData coverageData, boolean withCallPoints) {
        this.outputDir = Configuration.getOrChooseOutputDirectory(outputDir, "coverage-report");
        this.outputDirCreated = outputDirCreated;
        sourceDirs = srcDirs == null ? null : new SourceFiles().buildListOfSourceDirectories(srcDirs);
        fileToFileData = coverageData.getFileToFileData();
        packageToFiles = new HashMap<>();
        this.withCallPoints = withCallPoints;
        sourceFilesNotFound = srcDirs == null ? null : new ArrayList<>();
    }

    /**
     * Generate.
     *
     * @throws IOException
     *             the io exception
     */
    public void generate() throws IOException {
        createReportOutputDirIfNotExists();

        File outputFile = createOutputFileForIndexPage();

        if (outputFile == null) {
            return;
        }

        boolean withSourceFilePages = sourceDirs != null;

        if (withSourceFilePages && sourceDirs.size() > 1) {
            logger.info("JMockit: Coverage source dirs: {}", sourceDirs);
        }

        generateFileCoverageReportsWhileBuildingPackageLists();

        new StaticFiles(outputDir).copyToOutputDir(withSourceFilePages);
        new IndexPage(outputFile, sourceDirs, sourceFilesNotFound, packageToFiles, fileToFileData).generate();

        logger.info("JMockit: Coverage report written to {}", outputFile.getParentFile().getCanonicalPath());
    }

    /**
     * Create report output dir if not exists.
     */
    private void createReportOutputDirIfNotExists() {
        if (!outputDirCreated) {
            File outDir = Path.of(outputDir).toFile();
            outputDirCreated = outDir.mkdirs();
        }
    }

    /**
     * Create output file for index page.
     *
     * @return the file
     *
     * @throws IOException
     *             the io exception
     */
    @Nullable
    private File createOutputFileForIndexPage() throws IOException {
        File outputFile = CoveragePaths.resolve(Path.of(outputDir), "index.html").toFile();

        if (outputFile.exists() && !outputFile.canWrite()) {
            logger.info("JMockit: {} is read-only; report generation canceled", outputFile.getCanonicalPath());
            return null;
        }

        return outputFile;
    }

    /**
     * Generate file coverage reports while building package lists.
     *
     * @throws IOException
     *             the io exception
     */
    private void generateFileCoverageReportsWhileBuildingPackageLists() throws IOException {
        Set<Entry<String, FileCoverageData>> files = fileToFileData.entrySet();

        for (Entry<String, FileCoverageData> fileAndFileData : files) {
            generateFileCoverageReport(fileAndFileData.getKey(), fileAndFileData.getValue());
        }
    }

    /**
     * Generate file coverage report.
     *
     * @param sourceFile
     *            the source file
     * @param fileData
     *            the file data
     *
     * @throws IOException
     *             the io exception
     */
    private void generateFileCoverageReport(@NonNull String sourceFile, @NonNull FileCoverageData fileData)
            throws IOException {
        if (sourceDirs != null) {
            InputFile inputFile = InputFile.createIfFileExists(sourceDirs, sourceFile);

            if (inputFile != null) {
                new FileCoverageReport(outputDir, inputFile, fileData, withCallPoints).generate();
            } else {
                deleteOutdatedHTMLFileIfExists(sourceFile);

                if (sourceFilesNotFound != null) {
                    sourceFilesNotFound.add(sourceFile);
                }
            }
        }

        addFileToPackageFileList(sourceFile);
    }

    /**
     * Add file to package file list.
     *
     * @param file
     *            the file
     */
    private void addFileToPackageFileList(@NonNull String file) {
        int p = file.lastIndexOf('/');
        String filePackage = p < 0 ? "" : file.substring(0, p);
        List<String> filesInPackage = packageToFiles.computeIfAbsent(filePackage, k -> new ArrayList<>());
        filesInPackage.add(file.substring(p + 1));
    }

    /**
     * Delete outdated html file if exists.
     *
     * @param filePath
     *            the file path
     */
    private void deleteOutdatedHTMLFileIfExists(@NonNull String filePath) {
        if (!outputDirCreated) {
            File outputFile = OutputFile.getOutputFile(outputDir, filePath);
            // noinspection ResultOfMethodCallIgnored
            outputFile.delete();
        }
    }
}
