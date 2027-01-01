/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;

import javax.tools.ToolProvider;

import mockit.coverage.data.CoverageData;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class ClassModificationTest.
 */
class ClassModificationTest {
    /**
     * Instantiates a new class modification test.
     */
    ClassModificationTest() {
    }

    /**
     * Instruments nested classes once per loader.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void instrumentsNestedClassesOncePerLoader(@TempDir Path dir) throws Exception {
        Path source = Files.writeString(dir.resolve("Catalog.java"),
                String.join("\n", "package stock;", "public abstract class Catalog {",
                        "    static final class Entry { int id; }", "    interface Lookup { int find(); }",
                        "    enum State { OPEN, CLOSED }", "    public abstract int size();", "}"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-g", "-d", dir.toString(),
                source.toString()));
        ClassModification modifier = new ClassModification();
        assertTrue(modifier.shouldConsiderClassesNotLoaded());
        URL[] classpath = { dir.toUri().toURL() };
        for (int i = 1; i <= 2; i++) {
            try (var loader = new URLClassLoader(classpath, getClass().getClassLoader())) {
                ProtectionDomain domain = loader.loadClass("stock.Catalog").getProtectionDomain();
                for (String suffix : new String[] { "", "$Entry", "$Lookup", "$State" }) {
                    String name = "stock.Catalog" + suffix;
                    byte[] bytes = Files.readAllBytes(dir.resolve("stock/Catalog" + suffix + ".class"));
                    assertTrue(modifier.isToBeConsideredForCoverage(name, domain));
                    assertNotNull(modifier.modifyClass(name, domain, bytes), name);
                    assertFalse(modifier.isToBeConsideredForCoverage(name, domain));
                    assertNull(modifier.modifyClass(name, domain, bytes));
                }
                assertEquals(i, modifier.protectionDomainsWithUniqueLocations.size());
            }
        }
        var file = CoverageData.instance().getFileData("stock/Catalog.java");
        assertEquals("absCls", file.kindOfTopLevelType);
        assertTrue(file.dataCoverageInfo.isFieldWithCoverageData("Entry.id"));
    }

    /**
     * Recognizes top level kinds and leaves annotations unmodified.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void recognizesTopLevelKindsAndLeavesAnnotationsUnmodified(@TempDir Path dir) throws Exception {
        Path source = Files.writeString(dir.resolve("Types.java"),
                String.join("\n", "interface Lookup { default Object find() { return null; } }",
                        "enum State { OPEN, CLOSED }", "class Failure extends Exception {}",
                        "class Fatal extends Error {}", "@interface Key {}"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-g", "-d", dir.toString(),
                source.toString()));
        ClassModification modifier = new ClassModification();
        try (var loader = new URLClassLoader(new URL[] { dir.toUri().toURL() }, getClass().getClassLoader())) {
            ProtectionDomain domain = loader.loadClass("Lookup").getProtectionDomain();
            for (String name : new String[] { "Lookup", "State", "Failure", "Fatal" }) {
                byte[] bytes = Files.readAllBytes(dir.resolve(name + ".class"));
                assertNotNull(modifier.modifyClass(name, domain, bytes));
                String kind = CoverageData.instance().getFileData("Types.java").kindOfTopLevelType;
                assertEquals(name.equals("Lookup") ? "itf" : name.equals("State") ? "enm" : "exc", kind);
            }
            byte[] annotation = Files.readAllBytes(dir.resolve("Key.class"));
            assertNull(modifier.modifyClass("Key", domain, annotation));
            assertTrue(modifier.isToBeConsideredForCoverage("Key", domain));
        }
    }

    /**
     * Skipped class can be retried with source and line information.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void skippedClassCanBeRetriedWithSourceAndLineInformation(@TempDir Path dir) throws Exception {
        Path source = Files.writeString(dir.resolve("Defaults.java"),
                String.join("\n", "public class Defaults {", "    @Deprecated public long count() { return 0L; }",
                        "    public float ratio() { return 0F; }", "    public double amount() { return 0D; }", "}"));
        Path file = dir.resolve("Defaults.class");
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertEquals(0, compiler.run(null, null, null, "-g:none", source.toString()));
        ClassModification modifier = new ClassModification();
        try (var loader = new URLClassLoader(new URL[] { dir.toUri().toURL() }, getClass().getClassLoader())) {
            ProtectionDomain domain = loader.loadClass("Defaults").getProtectionDomain();
            assertNull(modifier.modifyClass("Defaults", domain, Files.readAllBytes(file)));
            assertTrue(modifier.isToBeConsideredForCoverage("Defaults", domain));
            assertEquals(0, compiler.run(null, null, null, "-g", source.toString()));
            assertNotNull(modifier.modifyClass("Defaults", domain, Files.readAllBytes(file)));
            var lines = CoverageData.instance().getFileData("Defaults.java").lineCoverageInfo;
            assertTrue(lines.hasLineData(2));
            assertTrue(lines.hasLineData(3));
            assertTrue(lines.hasLineData(4));
        }
    }
}
