/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import javax.tools.ToolProvider;

import mockit.internal.state.CachedClassfiles;
import mockit.internal.state.ParameterNames;
import mockit.internal.util.ClassLoad;
import mockit.internal.util.ParameterNameExtractor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class LoaderIsolationTest.
 */
final class LoaderIsolationTest {
    /** The name. */
    private static final String NAME = "different/Target";

    /**
     * Instantiates a new loader isolation test.
     */
    LoaderIsolationTest() {
    }

    /**
     * Compile.
     *
     * @param root
     *            the root
     * @param parameter
     *            the parameter
     *
     * @return the url class loader
     *
     * @throws Exception
     *             the exception
     */
    private static URLClassLoader compile(Path root, String parameter) throws Exception {
        Path dir = Files.createDirectory(root.resolve(parameter));
        Path file = dir.resolve("Target.java");
        Files.writeString(file,
                "package different; public class Target { public Target(String " + parameter + ") {} }");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-g", "-parameters", "-d",
                dir.toString(), file.toString()));
        return new URLClassLoader(new URL[] { dir.toUri().toURL() }, null);
    }

    /**
     * Independent definitions and parameter names.
     *
     * @param root
     *            the root
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void independentDefinitionsAndParameterNames(@TempDir Path root) throws Exception {
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try (URLClassLoader first = compile(root, "alpha");
                URLClassLoader second = compile(root, "bravo")) {
            thread.setContextClassLoader(first);
            byte[] bytes = Files.readAllBytes(root.resolve("bravo/different/Target.class"));
            assertArrayEquals(bytes, ClassFile.getClassFile(second, NAME));
            assertThrows(ClassFile.NotFoundException.class, () -> ClassFile.getClassFile(null, NAME));
            Class<?> a = first.loadClass("different.Target");
            Class<?> b = second.loadClass("different.Target");
            ClassLoad.registerLoadedClass(a);
            ClassLoad.registerLoadedClass(b);
            assertSame(a, ClassLoad.loadClass("different.Target"));
            thread.setContextClassLoader(second);
            assertSame(b, ClassLoad.loadClass("different.Target"));
            thread.setContextClassLoader(first);
            ParameterNameExtractor.extractNames(a);
            ParameterNameExtractor.extractNames(b);
            String constructor = "<init>(Ljava/lang/String;)V";
            assertEquals("alpha", ParameterNames.getName(a, constructor, 0));
            assertEquals("bravo", ParameterNames.getName(b, constructor, 0));
            CompletableFuture<Void> writer = CompletableFuture.runAsync(() -> exerciseCache(a));
            exerciseCache(b);
            writer.join();
            assertSame(CachedClassfiles.getClassfile(a), CachedClassfiles.getClassfile(NAME));
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    /**
     * Exercise cache.
     *
     * @param type
     *            the type
     */
    private static void exerciseCache(Class<?> type) {
        byte[] bytes = ClassFile.readBytesFromClassFile(type);
        for (int i = 0; i < 500; i++) {
            CachedClassfiles.addClassfile(type, bytes);
            assertSame(bytes, CachedClassfiles.getClassfile(type.getClassLoader(), NAME));
            assertSame(bytes, CachedClassfiles.getClassfile(type));
        }
    }
}
