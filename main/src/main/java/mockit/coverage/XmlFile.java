/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map.Entry;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.lines.LineCoverageData;
import mockit.coverage.lines.PerFileLineCoverage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generates a XML file containing the coverage data gathered by the test run. The XML schema used is the one
 * <a href="http://docs.sonarqube.org/display/SONAR/Generic+Test+Data">defined</a> by the SonarQube project:
 *
 * <pre>{@code
 * &lt;coverage version="1">
 *    &lt;file path="com/example/MyClass.java">
 *       &lt;lineToCover lineNumber="5" covered="false"/>
 *       &lt;lineToCover lineNumber="8" covered="true" branchesToCover="2" coveredBranches="1"/>
 *    &lt;/file>
 * &lt;/coverage>
 * }</pre>
 */
final class XmlFile {

    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(XmlFile.class);

    /** The src dir. */
    @NonNull
    private final String srcDir;
    /** The output file. */
    @NonNull
    private final File outputFile;
    /** The coverage data. */
    @NonNull
    private final CoverageData coverageData;

    /**
     * Instantiates a new xml file.
     *
     * @param outputDir
     *            the output dir
     * @param coverageData
     *            the coverage data
     */
    XmlFile(@NonNull String outputDir, @NonNull CoverageData coverageData) {
        // noinspection DynamicRegexReplaceableByCompiledPattern
        String firstSrcDir = Configuration.getProperty("srcDirs", "").split("\\s*,\\s*")[0];
        srcDir = firstSrcDir.isEmpty() ? "" : firstSrcDir + '/';

        String parentDir = Configuration.getOrChooseOutputDirectory(outputDir);
        outputFile = CoveragePaths.resolve(Path.of(parentDir), "coverage.xml").toFile();
        this.coverageData = coverageData;
    }

    /**
     * Generate.
     *
     * @throws IOException
     *             the io exception
     */
    void generate() throws IOException {
        Files.createDirectories(outputFile.toPath().getParent());
        try (Writer out = Files.newBufferedWriter(outputFile.toPath(), StandardCharsets.UTF_8)) {
            XMLStreamWriter xml = XMLOutputFactory.newDefaultFactory().createXMLStreamWriter(out);
            try {
                xml.writeStartDocument("UTF-8", "1.0");
                xml.writeStartElement("coverage");
                xml.writeAttribute("version", "1");
                for (Entry<String, FileCoverageData> entry : coverageData.getFileToFileData().entrySet()) {
                    xml.writeCharacters("\n\t");
                    xml.writeStartElement("file");
                    xml.writeAttribute("path", srcDir + entry.getKey());
                    writeLines(xml, entry.getValue().lineCoverageInfo);
                    xml.writeCharacters("\n\t");
                    xml.writeEndElement();
                }
                xml.writeCharacters("\n");
                xml.writeEndElement();
                xml.writeEndDocument();
            } finally {
                xml.close();
            }
        } catch (XMLStreamException e) {
            throw new IOException("Cannot write " + outputFile, e);
        }
        logger.info("JMockit: Coverage data written to {}", outputFile.getCanonicalPath());
    }

    /**
     * Write lines.
     *
     * @param xml
     *            the xml
     * @param lines
     *            the lines
     *
     * @throws XMLStreamException
     *             the xml stream exception
     */
    private static void writeLines(XMLStreamWriter xml, PerFileLineCoverage lines) throws XMLStreamException {
        for (int line = 1; line <= lines.getLineCount(); line++) {
            if (lines.hasLineData(line)) {
                LineCoverageData data = lines.getLineData(line);
                xml.writeCharacters("\n\t\t");
                xml.writeEmptyElement("lineToCover");
                xml.writeAttribute("lineNumber", Integer.toString(line));
                xml.writeAttribute("covered", Boolean.toString(data.isCovered()));
                if (data.containsBranches()) {
                    xml.writeAttribute("branchesToCover",
                            Integer.toString(data.getNumberOfBranchingSourcesAndTargets()));
                    xml.writeAttribute("coveredBranches",
                            Integer.toString(data.getNumberOfCoveredBranchingSourcesAndTargets()));
                }
            }
        }
    }
}
