/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.function.Consumer;

import javax.tools.ToolProvider;

import mockit.Injectable;
import mockit.Mock;
import mockit.MockUp;
import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.asm.controlFlow.Label;
import mockit.asm.methods.MethodVisitor;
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
     * Verifies both versions with the JDK before replacing the file for the second loader.
     *
     * @param original
     *            the loader containing the independently compiled verifier
     * @param file
     *            the original fixture class
     *
     * @throws Exception
     *             if reading, transforming or verifying the class fails
     */
    private static void instrumentAndVerify(ClassLoader original, Path file) throws Exception {
        var inspect = original.loadClass("ClassFileOracle").getMethod("inspect", byte[].class);
        byte[] before = Files.readAllBytes(file);
        Object expected = inspect.invoke(null, before);
        byte[] after = ClassMetadataTest.instrument(before);
        assertFalse(Arrays.equals(before, after), file.toString());
        assertEquals(expected, inspect.invoke(null, after), file.toString());
        Files.write(file, after);
    }

    /**
     * Checks sealed types, generic records, switch expressions, lambdas and exception paths.
     *
     * @param dir
     *            the isolated fixture directory
     *
     * @throws Exception
     *             if compilation, verification or execution fails
     */
    @Test
    @EnabledForJreRange(min = JRE.JAVA_24)
    void preservesModernClassFilesUnderCoverage(@TempDir Path dir) throws Exception {
        compile(dir, "ClassFileOracle", "-g");
        compile(dir, "Pricing", "-g");
        try (var original = loader(dir)) {
            checkPricing(original);
            instrumentAndVerify(original, dir.resolve("fixture/Pricing.class"));
            instrumentAndVerify(original, dir.resolve("fixture/Rate.class"));
        }
        try (var modified = loader(dir)) {
            checkPricing(modified);
        }
    }

    /**
     * Runs every switch arm, including the caught and propagated exceptions.
     *
     * @param loader
     *            the loader for the version under test
     *
     * @throws Exception
     *             if the fixture cannot be invoked
     */
    private static void checkPricing(ClassLoader loader) throws Exception {
        var quote = loader.loadClass("fixture.Pricing").getMethod("quote", int.class);
        assertEquals(10, quote.invoke(null, 0));
        assertEquals(20, quote.invoke(null, 1));
        assertEquals(30, quote.invoke(null, 2));
        assertEquals(-1, quote.invoke(null, -1));
        var thrown = assertThrows(InvocationTargetException.class, () -> quote.invoke(null, 3));
        assertEquals("unavailable", assertInstanceOf(IOException.class, thrown.getCause()).getMessage());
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
        compile(dir, "ClassFileOracle", "-g");
        compile(dir, "CondyFactory", "-g");
        try (var original = loader(dir);
                var modified = loader(dir)) {
            byte[] code = (byte[]) original.loadClass("CondyFactory").getMethod("build").invoke(null);
            Path file = Files.createDirectory(dir.resolve("fixture")).resolve("Schedule.class");
            Files.write(file, code);
            assertSame(DayOfWeek.MONDAY, original.loadClass("fixture.Schedule").getMethod("day").invoke(null));
            instrumentAndVerify(original, file);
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

    /**
     * Preserves array frames and primitive annotation values.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @EnabledForJreRange(min = JRE.JAVA_24)
    void preservesArrayFramesAndPrimitiveAnnotationValues(@TempDir Path dir) throws Exception {
        compile(dir, "ClassFileOracle", "-g");
        compile(dir, "ArrayOperations", "-g");
        String annotations;
        try (var original = loader(dir)) {
            annotations = checkArrays(original);
            instrumentAndVerify(original, dir.resolve("fixture/ArrayOperations.class"));
        }
        try (var modified = loader(dir)) {
            assertEquals(annotations, checkArrays(modified));
        }
    }

    /**
     * Check arrays.
     *
     * @param loader
     *            the loader
     *
     * @return the string
     *
     * @throws Exception
     *             the exception
     */
    private static String checkArrays(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("fixture.ArrayOperations");
        assertEquals(28, type.getMethod("primitiveArrays").invoke(null));
        var calculate = type.getMethod("calculate", boolean.class);
        assertEquals(6L, calculate.invoke(null, true));
        assertEquals(6L, calculate.invoke(null, false));
        assertEquals(1, type.getDeclaredAnnotations().length);
        return type.getDeclaredAnnotations()[0].toString();
    }

    /**
     * Wide local indexes and large increments survive instrumentation.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @EnabledForJreRange(min = JRE.JAVA_24)
    void wideLocalIndexesAndLargeIncrementsSurviveInstrumentation(@TempDir Path dir) throws Exception {
        compile(dir, "ClassFileOracle", "-g");
        StringBuilder source = new StringBuilder(
                "package fixture; public class Wide { public static int sum(int n) {\n");
        // Keep more than 255 local slots live across the branch to force wide load, store and increment.
        for (int i = 0; i < 260; i++) {
            source.append("int v").append(i).append(" = n;\n");
        }
        source.append("if (n > 0) v259 += 300; else v259--;\nreturn v259");
        for (int i = 0; i < 259; i++) {
            source.append(" + v").append(i);
        }
        Path file = Files.writeString(dir.resolve("Wide.java"), source.append("; } }"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-g", "-d", dir.toString(),
                file.toString()));
        try (var original = loader(dir)) {
            instrumentAndVerify(original, dir.resolve("fixture/Wide.class"));
        }
        try (var modified = loader(dir)) {
            var sum = modified.loadClass("fixture.Wide").getMethod("sum", int.class);
            assertEquals(560, sum.invoke(null, 1));
            assertEquals(-1, sum.invoke(null, 0));
        }
    }

    /**
     * Preserves stack sizes for classes predating mandatory stack maps.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void preservesStackSizesForClassesPredatingMandatoryStackMaps(@TempDir Path dir) throws Exception {
        compile(dir, "Inventory", "-g");
        Path file = dir.resolve("fixture/Inventory.class");
        byte[] original = Files.readAllBytes(file);
        // This fixture uses only Java 5 instructions. Version 49 uses the verifier that infers frames.
        original[7] = 49;
        Files.write(file, original);
        checkInventory(dir);
        Files.write(file, ClassMetadataTest.instrument(original));
        checkInventory(dir);
    }

    /**
     * Check inventory.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    private static void checkInventory(Path dir) throws Exception {
        try (var classes = loader(dir)) {
            var update = classes.loadClass("fixture.Inventory").getMethod("update", int.class);
            for (int value : new int[] { 0, 1, 2, 3 }) {
                assertEquals((long) value, update.invoke(null, value));
            }
            assertEquals(-1L, update.invoke(null, -1000));
            assertEquals(9876543210L, update.invoke(null, 1000));
        }
    }

    /**
     * Selective visitor can read switches without rewriting methods.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void selectiveVisitorCanReadSwitchesWithoutRewritingMethods(@TempDir Path dir) throws Exception {
        compile(dir, "Inventory", "-g");
        byte[] original = Files.readAllBytes(dir.resolve("fixture/Inventory.class"));
        byte[] copy = original.clone();
        /**
         * The Class SwitchReader.
         */
        class SwitchReader extends MethodVisitor {
            /** The dense. */
            int dense;
            /** The sparse. */
            int[] sparse;

            /**
             * Instantiates a new switch reader.
             */
            SwitchReader() {
            }

            @Override
            public void visitTableSwitchInsn(int min, int max, Label fallback, Label... labels) {
                dense = max - min + 1;
                assertEquals(dense, labels.length);
            }

            @Override
            public void visitLookupSwitchInsn(Label fallback, int[] keys, Label[] labels) {
                sparse = keys;
                assertEquals(keys.length, labels.length);
            }
        }
        SwitchReader switches = new SwitchReader();
        new ClassReader(original).accept(new ClassVisitor() {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                    String[] exceptions) {
                return "update".equals(name) ? switches : null;
            }
        });
        assertEquals(3, switches.dense);
        assertArrayEquals(new int[] { -1000, 1000 }, switches.sparse);
        assertArrayEquals(copy, original);
    }
}
