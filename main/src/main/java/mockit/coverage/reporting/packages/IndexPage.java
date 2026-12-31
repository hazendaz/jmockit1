/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.packages;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import mockit.coverage.CoveragePercentage;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.reporting.OutputFile;
import mockit.coverage.testRedundancy.TestCoverage;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class IndexPage.
 */
public final class IndexPage extends ListWithFilesAndPercentages {
    /** The generated on. */
    private static final DateTimeFormatter GENERATED_ON = DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss z uuuu",
            Locale.ENGLISH);

    /** The source dirs. */
    @Nullable
    private final List<File> sourceDirs;
    /** The package to files. */
    @NonNull
    private final Map<String, List<String>> packageToFiles;
    /** The package to package percentages. */
    @NonNull
    private final Map<String, Integer> packageToPackagePercentages;
    /** The package report. */
    @NonNull
    private final PackageCoverageReport packageReport;
    /** The total file count. */
    @NonNegative
    private final int totalFileCount;

    /**
     * Instantiates a new index page.
     *
     * @param outputFile
     *            the output file
     * @param sourceDirs
     *            the source dirs
     * @param sourceFilesNotFound
     *            the source files not found
     * @param packageToFiles
     *            the package to files
     * @param fileToFileData
     *            the file to file data
     *
     * @throws IOException
     *             the io exception
     */
    public IndexPage(@NonNull File outputFile, @Nullable List<File> sourceDirs,
            @Nullable Collection<String> sourceFilesNotFound, @NonNull Map<String, List<String>> packageToFiles,
            @NonNull Map<String, FileCoverageData> fileToFileData) throws IOException {
        super(new OutputFile(outputFile), "    ");
        this.sourceDirs = sourceDirs;
        this.packageToFiles = packageToFiles;
        packageToPackagePercentages = new HashMap<>();
        packageReport = new PackageCoverageReport(output, sourceFilesNotFound, fileToFileData, packageToFiles.values());
        totalFileCount = totalNumberOfSourceFilesWithCoverageData(fileToFileData.values());
    }

    /**
     * Total number of source files with coverage data.
     *
     * @param fileData
     *            the file data
     *
     * @return the int
     */
    @NonNegative
    private static int totalNumberOfSourceFilesWithCoverageData(@NonNull Collection<FileCoverageData> fileData) {
        return fileData.size() - Collections.frequency(fileData, null);
    }

    /**
     * Generate.
     */
    public void generate() {
        try {
            writeHeader();

            List<String> packages = new ArrayList<>(packageToFiles.keySet());
            writeMetricsForEachFile(null, packages);
            writeLineWithCoverageTotal();
            output.println("  </table>");

            writeListOfRedundantTestsIfAny();
            writeFooter();
        } finally {
            output.close();
        }
    }

    /**
     * Write header.
     */
    private void writeHeader() {
        ((OutputFile) output).writeCommonHeader("Code Coverage Report");

        output.println("  <table id='packages'>");

        writeTableCaption();
        writeTableFirstRowWithColumnTitles();
    }

    /**
     * Write table caption.
     */
    private void writeTableCaption() {
        if (sourceDirs == null) {
            output.println("    <caption>All Packages and Files</caption>");
        } else {
            output.write("    <caption>All Packages and Files<div style='font-size: smaller'>");
            output.write(getCommaSeparatedListOfSourceDirs());
            output.println("</div></caption>");
        }
    }

    /**
     * Gets the comma separated list of source dirs.
     *
     * @return the comma separated list of source dirs
     */
    @NonNull
    private String getCommaSeparatedListOfSourceDirs() {
        List<File> dirs = sourceDirs;
        assert dirs != null;
        removeRedundantSourceDirectories(dirs);

        String concatenatedSourceDirs = dirs.toString();
        String prefixToRemove = ".." + File.separatorChar;
        String commaSepDirs = concatenatedSourceDirs.replace(prefixToRemove, "");
        return commaSepDirs.substring(1, commaSepDirs.length() - 1);
    }

    /**
     * Remove redundant source directories.
     *
     * @param dirs
     *            the dirs
     */
    private static void removeRedundantSourceDirectories(@NonNull List<File> dirs) {
        int i = 0;
        while (i < dirs.size()) {
            int newIndex = removeRedundantSourceDirectory(dirs, i);
            if (newIndex == i) {
                i++;
            } else {
                i = newIndex;
            }
        }
    }

    /**
     * Remove redundant source directory.
     *
     * @param dirs
     *            the dirs
     * @param dirIndex
     *            the dir index
     *
     * @return the int
     */
    private static int removeRedundantSourceDirectory(@NonNull List<File> dirs, @NonNegative int dirIndex) {
        String dir1 = dirs.get(dirIndex).getPath();
        int j = dirIndex + 1;

        while (j < dirs.size()) {
            String dir2 = dirs.get(j).getPath();

            if (dir1.startsWith(dir2)) {
                dirs.remove(j);
            } else if (dir2.startsWith(dir1)) {
                dirs.remove(dirIndex);
                dirIndex--;
                break;
            } else {
                j++;
            }
        }

        return dirIndex;
    }

    /**
     * Write table first row with column titles.
     */
    private void writeTableFirstRowWithColumnTitles() {
        output.println("    <tr>");
        output.write("      <th style='cursor: col-resize' onclick='showHideAllFiles()'>Packages: ");
        output.print(packageToFiles.size());
        output.println("</th>");
        output.write("      <th onclick='location.reload()' style='cursor: n-resize' title='"
                + "Click on the column title to the right to sort by size (total number of items).'>Files: ");
        output.print(totalFileCount);
        output.println("</th>");
        writeHeaderCellWithMetricNameAndDescription();
        output.println("    </tr>");
    }

    /**
     * Write header cell with metric name and description.
     */
    private void writeHeaderCellWithMetricNameAndDescription() {
        output.println("      <th onclick='sortTables()' style='cursor: n-resize' title='"
                + "Measures how much of the executable production code (executable lines and fields) was exercised by tests.\n\n"
                + "An executable line of code contains one or more executable segments, separated by branching points\n"
                + "(if..else instructions, logical operators, etc.).\n\n"
                + "A non-final field must have the last value assigned to it read by at least one test, to be considered as covered.\n\n"
                + "Percentages are calculated as          100 × (CS + CF)\n"
                + "                                                         ────────\n"
                + "                                                                   S + F\n\n"
                + "where S+F is the total number of segments and fields, and CS+CF the covered segments and fields."
                + "'>Cvrg</th>");
    }

    /**
     * Write line with coverage total.
     */
    private void writeLineWithCoverageTotal() {
        output.println("    <tr class='total'>");
        output.println("      <td>Total</td><td>&nbsp;</td>");

        int covered = coveredItems;
        int total = totalItems;
        int percentage = CoveragePercentage.calculate(covered, total);
        printCoveragePercentage(covered, total, percentage);

        output.println("    </tr>");
    }

    @Override
    @SuppressWarnings("ParameterNameDiffersFromOverriddenParameter")
    protected void writeMetricsForFile(String unused, @NonNull String packageName) {
        writeRowStart();
        writeTableCellWithPackageName(packageName);
        writeInternalTableForSourceFiles(packageName);
        writeCoveragePercentageForPackage(packageName);
        writeRowClose();
    }

    /**
     * Write table cell with package name.
     *
     * @param packageName
     *            the package name
     */
    private void writeTableCellWithPackageName(@NonNull String packageName) {
        printIndent();
        output.write("  <td");

        List<String> filesInPackage = packageToFiles.get(packageName);

        if (filesInPackage.size() > 1) {
            output.write(" class='click' onclick='shFls(this)'");
        }

        output.write('>');
        output.write(packageName.replace('/', '.'));
        output.println("</td>");
    }

    /**
     * Write internal table for source files.
     *
     * @param packageName
     *            the package name
     */
    private void writeInternalTableForSourceFiles(@NonNull String packageName) {
        printIndent();
        output.println("  <td>");

        printIndent();
        output.println("    <table>");

        List<String> fileNames = packageToFiles.get(packageName);
        packageReport.writeMetricsForEachFile(packageName, fileNames);

        recordCoverageInformationForPackage(packageName);

        printIndent();
        output.println("    </table>");
        printIndent();

        writeInitiallyHiddenSourceFileCount(fileNames.size());
        printIndent();
        output.println("  </td>");
    }

    /**
     * Record coverage information for package.
     *
     * @param packageName
     *            the package name
     */
    private void recordCoverageInformationForPackage(@NonNull String packageName) {
        int coveredInPackage = packageReport.coveredItems;
        int totalInPackage = packageReport.totalItems;
        int packagePercentage = CoveragePercentage.calculate(coveredInPackage, totalInPackage);

        totalItems += totalInPackage;
        coveredItems += coveredInPackage;
        packageToPackagePercentages.put(packageName, packagePercentage);
    }

    /**
     * Write initially hidden source file count.
     *
     * @param fileCount
     *            the file count
     */
    private void writeInitiallyHiddenSourceFileCount(@NonNegative int fileCount) {
        output.write("    <span>(");
        output.print(fileCount);
        output.println(" source files)</span>");
    }

    /**
     * Write coverage percentage for package.
     *
     * @param packageName
     *            the package name
     */
    private void writeCoveragePercentageForPackage(@NonNull String packageName) {
        int filePercentage = packageToPackagePercentages.get(packageName);
        printCoveragePercentage(packageReport.coveredItems, packageReport.totalItems, filePercentage);
    }

    /**
     * Write list of redundant tests if any.
     */
    private void writeListOfRedundantTestsIfAny() {
        TestCoverage testCoverage = TestCoverage.INSTANCE;

        if (testCoverage == null) {
            return;
        }

        List<Method> redundantTests = testCoverage.getRedundantTests();

        if (!redundantTests.isEmpty()) {
            output.println("  <br>Redundant tests:");
            output.println("  <ol title=\"Tests are regarded as redundant when they don't cover any additional line "
                    + "segments or fields that haven't already been covered by a previous test.\n"
                    + "Note this means the list of redundant tests depends on the order of test execution.\n"
                    + "Such a test can be removed without weakening the test suite, as long as another test "
                    + "for the same scenario performs its assertions.\">");

            for (Method testMethod : redundantTests) {
                String testDescription = testMethod.getDeclaringClass().getSimpleName() + '.' + testMethod.getName();

                output.append("");
                output.write("    <li>");
                output.write(testDescription);
                output.println("</li>");
            }

            output.println("  </ol>");
        }
    }

    /**
     * Write footer.
     */
    private void writeFooter() {
        output.println("  <p>");
        output.println("    <a href='http://jmockit.github.io'><img src='logo.png'></a>");
        output.write("    Generated on ");
        output.println(GENERATED_ON.format(ZonedDateTime.now(ZoneId.systemDefault())));
        output.println("  </p>");
        ((OutputFile) output).writeCommonFooter();
    }
}
