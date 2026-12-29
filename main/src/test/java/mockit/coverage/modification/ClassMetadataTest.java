/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.AnnotatedElement;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.tools.ToolProvider;

import mockit.Mock;
import mockit.MockUp;
import mockit.asm.classes.ClassReader;
import mockit.internal.startup.Startup;
import mockit.internal.state.SavePoint;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class ClassMetadataTest.
 */
class ClassMetadataTest {
    /**
     * Instantiates a new class metadata test.
     */
    ClassMetadataTest() {
    }

    /**
     * Instrument.
     *
     * @param bytes
     *            the bytes
     *
     * @return the byte[]
     */
    private static byte[] instrument(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        CoverageModifier modifier = new CoverageModifier(reader);
        reader.accept(modifier);
        return modifier.toByteArray();
    }

    /**
     * Coverage preserves preview version and uses major for frame decisions.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void coveragePreservesPreviewVersionAndUsesMajorForFrameDecisions(@TempDir Path dir) throws Exception {
        Path source = dir.resolve("Branch.java");
        Files.writeString(source, "package fixture; public class Branch {"
                + " public int value(boolean flag) { return flag ? 1 : 2; } }");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "17", "-d",
                dir.toString(), source.toString()));
        byte[] bytes = Files.readAllBytes(dir.resolve("fixture/Branch.class"));
        bytes[4] = bytes[5] = (byte) 0xFF;
        assertEquals(61, new ClassReader(bytes).getVersion());
        byte[] modified = instrument(bytes);
        assertEquals(0xFFFF003D, java.nio.ByteBuffer.wrap(modified).getInt(4));

        // Remove the synthetic preview marker so any supported build JVM can verify the branch frames.
        modified[4] = modified[5] = 0;
        Class<?> branch = new ClassLoader(getClass().getClassLoader()) {
            /**
             * Define.
             *
             * @return the class
             */
            Class<?> define() {
                return defineClass(null, modified, 0, modified.length);
            }
        }.define();
        Object instance = branch.getConstructor().newInstance();
        assertEquals(2, branch.getMethod("value", boolean.class).invoke(instance, false));
    }

    /**
     * Local and anonymous classes keep their enclosing method.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void localAndAnonymousClassesKeepTheirEnclosingMethod(@TempDir Path dir) throws Exception {
        Path source = dir.resolve("Outer.java");
        Files.writeString(source, "package fixture; public class Outer { public static Object[] create() {"
                + " class Local {} return new Object[] { new Local(), new Object() {} }; } }");
        compile(dir, source, "11");
        try (URLClassLoader loader = new URLClassLoader(new URL[] { dir.toUri().toURL() },
                getClass().getClassLoader())) {
            Class<?> outer = loader.loadClass("fixture.Outer");
            Object[] values = (Object[]) outer.getMethod("create").invoke(null);
            assertTrue(values[0].getClass().isLocalClass());
            assertTrue(values[1].getClass().isAnonymousClass());
            for (Object value : values) {
                assertEquals(outer.getMethod("create"), value.getClass().getEnclosingMethod());
            }
        }
    }

    /**
     * Compile.
     *
     * @param dir
     *            the dir
     * @param source
     *            the source
     * @param release
     *            the release
     *
     * @throws Exception
     *             the exception
     */
    private static void compile(Path dir, Path source, String release) throws Exception {
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", release, "-d",
                dir.toString(), source.toString()));
        String name = source.getFileName().toString().replace(".java", "");
        try (var files = Files.newDirectoryStream(dir.resolve("fixture"), name + "*.class")) {
            for (Path file : files) {
                Files.write(file, instrument(Files.readAllBytes(file)));
            }
        }
    }

    // Compile the fixture separately so the main test suite can still target Java 11.
    /**
     * Record survives coverage faking and restoration.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void recordSurvivesCoverageFakingAndRestoration(@TempDir Path dir) throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Runtime.version().feature() >= 17);
        Path source = dir.resolve("Ticket.java");
        Files.writeString(source, "package fixture; import java.lang.annotation.*;"
                + " @Target(ElementType.RECORD_COMPONENT) @Retention(RetentionPolicy.RUNTIME) @interface Tag {}"
                + " public record Ticket(@Tag java.util.List<String> items) {" + " public int cost() { return 3; } }");
        compile(dir, source, "17");
        try (URLClassLoader loader = new URLClassLoader(new URL[] { dir.toUri().toURL() },
                getClass().getClassLoader())) {
            Class<?> ticket = loader.loadClass("fixture.Ticket");
            Object value = ticket.getConstructor(List.class).newInstance(List.of());
            checkRecord(ticket, value, 3);
            SavePoint point = new SavePoint();
            try {
                new MockUp<Object>(ticket) {
                    /**
                     * Cost.
                     *
                     * @return the int
                     */
                    @Mock
                    public int cost() {
                        return 7;
                    }
                };
                checkRecord(ticket, value, 7);
            } finally {
                point.rollback();
            }
            Startup.retransformClass(ticket);
            checkRecord(ticket, value, 3);
        }
    }

    /**
     * Check record.
     *
     * @param ticket
     *            the ticket
     * @param value
     *            the value
     * @param cost
     *            the cost
     *
     * @throws Exception
     *             the exception
     */
    private static void checkRecord(Class<?> ticket, Object value, int cost) throws Exception {
        assertTrue((boolean) Class.class.getMethod("isRecord").invoke(ticket));
        Object[] components = (Object[]) Class.class.getMethod("getRecordComponents").invoke(ticket);
        assertEquals(1, components.length);
        Object items = components[0];
        assertEquals("java.util.List<java.lang.String>",
                items.getClass().getMethod("getGenericType").invoke(items).toString());
        assertEquals("fixture.Tag", ((AnnotatedElement) items).getAnnotations()[0].annotationType().getName());
        assertEquals(cost, ticket.getMethod("cost").invoke(value));
    }
}
