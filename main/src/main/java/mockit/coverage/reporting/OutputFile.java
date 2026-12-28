/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.regex.Pattern;

import mockit.coverage.CoveragePaths;

/**
 * The Class OutputFile.
 */
public final class OutputFile extends PrintWriter {
    /** The path separator. */
    private static final Pattern PATH_SEPARATOR = Pattern.compile("/");

    /** The rel path to out dir. */
    @NonNull
    private final String relPathToOutDir;
    /** The source file. */
    private final boolean sourceFile;

    /**
     * Instantiates a new output file.
     *
     * @param file
     *            the file
     *
     * @throws IOException
     *             the io exception
     */
    public OutputFile(@NonNull File file) throws IOException {
        super(file, StandardCharsets.UTF_8);
        relPathToOutDir = "";
        sourceFile = false;
    }

    /**
     * Instantiates a new output file.
     *
     * @param outputDir
     *            the output dir
     * @param sourceFilePath
     *            the source file path
     *
     * @throws IOException
     *             the io exception
     */
    public OutputFile(@NonNull String outputDir, @NonNull String sourceFilePath) throws IOException {
        super(getOutputFileCreatingDirIfNeeded(outputDir, sourceFilePath));
        relPathToOutDir = getRelativeSubPathToOutputDir(sourceFilePath);
        sourceFile = true;
    }

    /**
     * Get output file creating dir if needed.
     *
     * @param outputDir
     *            the output dir
     * @param sourceFilePath
     *            the source file path
     *
     * @return the file
     */
    @NonNull
    private static File getOutputFileCreatingDirIfNeeded(@NonNull String outputDir, @NonNull String sourceFilePath) {
        File outputFile = getOutputFile(outputDir, sourceFilePath);
        File parentDir = outputFile.getParentFile();

        if (!parentDir.exists()) {
            boolean outputDirCreated = parentDir.mkdirs();
            assert outputDirCreated : "Failed to create output dir: " + outputDir;
        }

        return outputFile;
    }

    /**
     * Get output file.
     *
     * @param outputDir
     *            the output dir
     * @param sourceFilePath
     *            the source file path
     *
     * @return the file
     */
    @NonNull
    static File getOutputFile(@NonNull String outputDir, @NonNull String sourceFilePath) {
        int p = sourceFilePath.lastIndexOf('.');
        String outputFileName = sourceFilePath.substring(0, p) + ".html";
        return CoveragePaths.resolve(Path.of(outputDir), outputFileName).toFile();
    }

    /**
     * Get relative sub path to output dir.
     *
     * @param filePath
     *            the file path
     *
     * @return the string
     */
    @NonNull
    private static String getRelativeSubPathToOutputDir(@NonNull String filePath) {
        StringBuilder cssRelPath = new StringBuilder();
        int n = PATH_SEPARATOR.split(filePath).length;

        for (int i = 1; i < n; i++) {
            cssRelPath.append("../");
        }

        return cssRelPath.toString();
    }

    /**
     * Write common header.
     *
     * @param pageTitle
     *            the page title
     */
    public void writeCommonHeader(@NonNull String pageTitle) {
        println("<!DOCTYPE html>");
        println("<html>");
        println("<head>");
        println("  <title>" + pageTitle + "</title>");
        println("  <meta charset='UTF-8'>");
        println("  <link rel='stylesheet' type='text/css' href='" + relPathToOutDir + (sourceFile ? "source" : "index")
                + ".css'>");
        println("  <link rel='shortcut icon' type='image/png' href='" + relPathToOutDir + "logo.png'>");
        println("  <script src='" + relPathToOutDir + "coverage.js'></script>");
        println("  <base target='_blank'>");

        if (sourceFile) {
            println("  <script src='" + relPathToOutDir + "prettify.js'></script>");
        }

        println("</head>");
        println(sourceFile ? "<body onload='prettyPrint()'>" : "<body>");
    }

    /**
     * Write common footer.
     */
    public void writeCommonFooter() {
        println("</body>");
        println("</html>");
    }
}
