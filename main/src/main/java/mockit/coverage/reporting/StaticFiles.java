/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;

import mockit.coverage.CoveragePaths;
import mockit.internal.util.Utilities;

/**
 * The Class StaticFiles.
 */
final class StaticFiles {
    /** The output dir. */
    @NonNull
    private final String outputDir;
    /** The last modified time of coverage jar. */
    private long lastModifiedTimeOfCoverageJar;

    /**
     * Instantiates a new static files.
     *
     * @param outputDir
     *            the output dir
     */
    StaticFiles(@NonNull String outputDir) {
        this.outputDir = outputDir;
    }

    /**
     * Copy to output dir.
     *
     * @param withSourceFilePages
     *            the with source file pages
     *
     * @throws IOException
     *             the io exception
     */
    void copyToOutputDir(boolean withSourceFilePages) throws IOException {
        copyFile("index.css");
        copyFile("coverage.js");
        copyFile("logo.png");
        copyFile("package.png");
        copyFile("class.png");
        copyFile("abstractClass.png");
        copyFile("interface.png");
        copyFile("annotation.png");
        copyFile("exception.png");
        copyFile("enum.png");

        if (withSourceFilePages) {
            copyFile("source.css");
            copyFile("prettify.js");
        }
    }

    /**
     * Copy file.
     *
     * @param fileName
     *            the file name
     *
     * @throws IOException
     *             the io exception
     */
    private void copyFile(@NonNull String fileName) throws IOException {
        File outputFile = CoveragePaths.resolve(Path.of(outputDir), fileName).toFile();

        if (outputFile.exists() && outputFile.lastModified() > getLastModifiedTimeOfCoverageJar()) {
            return;
        }

        try (OutputStream output = new BufferedOutputStream(Files.newOutputStream(outputFile.toPath()));
                InputStream input = new BufferedInputStream(StaticFiles.class.getResourceAsStream(fileName))) {
            int b;

            while ((b = input.read()) != -1) {
                output.write(b);
            }
        }
    }

    /**
     * Gets the last modified time of coverage jar.
     *
     * @return the last modified time of coverage jar
     */
    private long getLastModifiedTimeOfCoverageJar() {
        if (lastModifiedTimeOfCoverageJar == 0) {
            CodeSource codeSource = getClass().getProtectionDomain().getCodeSource();

            if (codeSource == null) {
                lastModifiedTimeOfCoverageJar = -1;
            } else {
                Path pathToThisJar = Path.of(Utilities.getClassFileLocationPath(codeSource));
                lastModifiedTimeOfCoverageJar = pathToThisJar.toFile().lastModified();
            }
        }

        return lastModifiedTimeOfCoverageJar;
    }
}
