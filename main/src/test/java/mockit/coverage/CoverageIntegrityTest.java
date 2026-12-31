/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.xml.parsers.DocumentBuilderFactory;

import mockit.asm.controlFlow.Label;
import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.coverage.modification.ClassModification;
import mockit.coverage.reporting.OutputFile;
import mockit.coverage.reporting.sourceFiles.InputFile;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Element;

/**
 * The Class CoverageIntegrityTest.
 */
class CoverageIntegrityTest {
    /** The dir. */
    @TempDir
    Path dir;

    /**
     * Instantiates a new coverage integrity test.
     */
    CoverageIntegrityTest() {
    }

    /**
     * Xml includes untouched and branch lines and escapes names.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void xmlIncludesUntouchedAndBranchLinesAndEscapesNames() throws Exception {
        CoverageData data = new CoverageData();
        String name = "a&b/\"Café\".java";
        var lines = data.getOrAddFile(name, "cls").lineCoverageInfo;
        lines.addLine(3);
        lines.addLine(8);
        Label target = new Label();
        target.line = 8;
        lines.getOrCreateLineData(8).addBranchingPoint(target, target);
        lines.registerExecution(8, 0, null);
        assertFalse(lines.hasLineData(4));
        assertEquals(0, lines.getExecutionCount(3));
        new XmlFile(dir.toString(), data).generate();
        var xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(dir.resolve("coverage.xml").toFile());
        assertEquals(name, ((Element) xml.getElementsByTagName("file").item(0)).getAttribute("path"));
        var elements = xml.getElementsByTagName("lineToCover");
        assertEquals(2, elements.getLength());
        assertEquals("false", ((Element) elements.item(0)).getAttribute("covered"));
        assertEquals("1", ((Element) elements.item(1)).getAttribute("coveredBranches"));
    }

    /**
     * Restricts deserialization and derived paths.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void restrictsDeserializationAndDerivedPaths() throws Exception {
        Path file = dir.resolve("coverage.ser");
        for (Object value : List.of(Instant.EPOCH, new int[2000001], "wrong root")) {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
                out.writeObject(value);
            }
            assertThrows(IOException.class, () -> CoverageData.readDataFromFile(file.toFile()));
        }
        for (String path : List.of("../Other.java", "/Other.java", "C:/Other.java", "pkg\\Other.java")) {
            assertThrows(IllegalArgumentException.class, () -> new OutputFile(dir.toString(), path).close());
            assertThrows(IllegalArgumentException.class,
                    () -> InputFile.createIfFileExists(List.of(dir.toFile()), path));
        }
    }

    /**
     * Derived files cannot follow links.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void derivedFilesCannotFollowLinks() throws Exception {
        Path root = Files.createDirectory(dir.resolve("reports"));
        try {
            Files.createSymbolicLink(root.resolve("link"), Files.createDirectory(dir.resolve("other")));
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("Cannot create test symlink: " + e.getMessage());
        }
        assertThrows(IllegalArgumentException.class, () -> CoveragePaths.resolve(root, "link/Example.html"));
    }

    /**
     * Parallel registrations keep their indexes.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void parallelRegistrationsKeepTheirIndexes() throws Exception {
        CoverageData data = new CoverageData();
        int workers = 8;
        var pool = Executors.newFixedThreadPool(workers);
        CyclicBarrier start = new CyclicBarrier(workers);
        List<Future<?>> tasks = new ArrayList<>();
        try {
            for (int i = 0; i < workers; i++) {
                tasks.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    for (int j = 0; j < 100; j++) {
                        FileCoverageData file = data.getOrAddFile("Source" + j + ".java", "cls");
                        assertSame(file, data.getFileData(file.index));
                    }
                    return null;
                }));
            }
            for (Future<?> task : tasks) {
                task.get(20, TimeUnit.SECONDS);
            }
            Set<Integer> indexes = new HashSet<>();
            data.getFileToFileData().values().forEach(file -> indexes.add(file.index));
            assertEquals(100, indexes.size());
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Independently defined classes share source hits.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void independentlyDefinedClassesShareSourceHits() throws Exception {
        ClassModification modifier = new ClassModification();
        String name = "otherTests.coverage.StandaloneProgram";
        byte[] bytes;
        try (var input = getClass().getResourceAsStream("/otherTests/coverage/StandaloneProgram.class")) {
            bytes = input.readAllBytes();
        }
        CodeSource source = new CodeSource(dir.toUri().toURL(), (Certificate[]) null);
        /**
         * The Class Loader.
         */
        class Loader extends ClassLoader {
            /**
             * Instantiates a new loader.
             */
            Loader() {
            }

            /**
             * Load program.
             *
             * @return the class
             */
            Class<?> loadProgram() {
                var domain = new ProtectionDomain(source, null, this, null);
                byte[] result = modifier.modifyClass(name, domain, bytes);
                return defineClass(name, result, 0, result.length, domain);
            }
        }
        var pool = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        List<Future<?>> tasks = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                tasks.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    new Loader().loadProgram().getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                    return null;
                }));
            }
            for (Future<?> task : tasks) {
                task.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        var lines = CoverageData.instance().getFileData(name.replace('.', '/') + ".java").lineCoverageInfo;
        assertTrue(java.util.stream.IntStream.rangeClosed(1, lines.getLineCount())
                .anyMatch(line -> lines.getExecutionCount(line) == 2));
    }
}
