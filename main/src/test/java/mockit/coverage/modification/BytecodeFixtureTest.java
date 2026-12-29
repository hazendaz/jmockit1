/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.function.Consumer;

import javax.tools.ToolProvider;

import mockit.Injectable;
import mockit.Mock;
import mockit.MockUp;
import mockit.internal.state.SavePoint;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.JRE;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class BytecodeFixtureTest.
 */
class BytecodeFixtureTest {
    /**
     * Instantiates a new bytecode fixture test.
     */
    BytecodeFixtureTest() {
    }

    /**
     * Compile.
     *
     * @param dir
     *            the dir
     * @param name
     *            the name
     * @param debug
     *            the debug
     *
     * @throws Exception
     *             the exception
     */
    private static void compile(Path dir, String name, String debug) throws Exception {
        Path source = dir.resolve(name + ".java");
        try (var input = BytecodeFixtureTest.class.getResourceAsStream("/fixtures/" + source.getFileName())) {
            Files.copy(input, source);
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, debug, "-d", dir.toString(),
                source.toString()));
    }

    /**
     * Loader.
     *
     * @param dir
     *            the dir
     *
     * @return the url class loader
     *
     * @throws Exception
     *             the exception
     */
    private static URLClassLoader loader(Path dir) throws Exception {
        return new URLClassLoader(new URL[] { dir.toUri().toURL() }, BytecodeFixtureTest.class.getClassLoader());
    }

    /**
     * Repeats capture across loaders.
     *
     * @param dir
     *            the dir
     * @param sink
     *            the sink
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void repeatsCaptureAcrossLoaders(@TempDir Path dir, @Injectable Consumer<Object> sink) throws Exception {
        sink.accept("item");
        for (String debug : new String[] { "-g:none", "-g" }) {
            // Only the debug variant has a local variable signature to distinguish String from Integer.
            if (debug.equals("-g")) {
                sink.accept(42);
            }
            Path output = Files.createDirectory(dir.resolve(debug.equals("-g") ? "debug" : "stripped"));
            compile(output, "CaptureBlock", debug);
            try (var loader = loader(output)) {
                var verify = loader.loadClass("fixture.CaptureBlock").getMethod("verify", Consumer.class);
                verify.invoke(null, sink);
                verify.invoke(null, sink);
            }
        }
    }

    /**
     * Resolves dynamic constant before and after coverage.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @EnabledForJreRange(min = JRE.JAVA_24)
    void resolvesDynamicConstantBeforeAndAfterCoverage(@TempDir Path dir) throws Exception {
        compile(dir, "CondyFactory", "-g");
        try (var original = loader(dir);
                var modified = loader(dir)) {
            byte[] code = (byte[]) original.loadClass("CondyFactory").getMethod("build").invoke(null);
            Path file = Files.createDirectory(dir.resolve("fixture")).resolve("Schedule.class");
            Files.write(file, code);
            assertSame(DayOfWeek.MONDAY, original.loadClass("fixture.Schedule").getMethod("day").invoke(null));
            Files.write(file, ClassMetadataTest.instrument(code));
            assertSame(DayOfWeek.MONDAY, modified.loadClass("fixture.Schedule").getMethod("day").invoke(null));
        }
    }

    /**
     * Isolates delegating constructors with and without debug tables.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void isolatesDelegatingConstructorsWithAndWithoutDebugTables(@TempDir Path dir) throws Exception {
        Path debug = Files.createDirectory(dir.resolve("debug"));
        Path stripped = Files.createDirectory(dir.resolve("stripped"));
        compile(debug, "Invoice", "-g");
        compile(stripped, "Invoice", "-g:none");
        Path file = debug.resolve("fixture/Invoice.class");
        Files.write(file, ClassMetadataTest.instrument(Files.readAllBytes(file)));
        try (var first = loader(debug);
                var second = loader(stripped)) {
            Class<?> a = first.loadClass("fixture.Invoice");
            Class<?> b = second.loadClass("fixture.Invoice");
            assertNotSame(a, b);
            checkInvoice(a, true);
            checkInvoice(b, true);
            for (Class<?> target : new Class<?>[] { a, b }) {
                SavePoint point = new SavePoint();
                try {
                    new MockUp<Object>(target) {
                        /**
                         * Init.
                         */
                        @Mock
                        public void $init() {
                        }
                    };
                    checkInvoice(target, false);
                    checkInvoice(target == a ? b : a, true);
                } finally {
                    point.rollback();
                }
                checkInvoice(target, true);
            }
        }
    }

    /**
     * Check invoice.
     *
     * @param type
     *            the type
     * @param completed
     *            the completed
     *
     * @throws Exception
     *             the exception
     */
    private static void checkInvoice(Class<?> type, boolean completed) throws Exception {
        Class<?> nested = type.getClassLoader().loadClass("fixture.Invoice$Special");
        assertSame(type, nested.getNestHost());
        assertArrayEquals(new Class<?>[] { nested },
                (Class<?>[]) Class.class.getMethod("getPermittedSubclasses").invoke(type));
        Object invoice = type.getConstructor().newInstance();
        assertEquals(completed, type.getField("completed").get(invoice));
        var divide = type.getMethod("divide", int.class);
        // An accessible Object() lets an active fake skip this(12) entirely.
        assertEquals(completed ? 6 : 0, divide.invoke(invoice, 2));
        assertEquals(-1, divide.invoke(invoice, -1));
        assertEquals(0, divide.invoke(invoice, 0));
        assertEquals(4, divide.invoke(type.getConstructor(int.class).newInstance(8), 2));
    }
}
