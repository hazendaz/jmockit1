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

class ClassMetadataTest {
    private static byte[] instrument(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        CoverageModifier modifier = new CoverageModifier(reader);
        reader.accept(modifier);
        return modifier.toByteArray();
    }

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
