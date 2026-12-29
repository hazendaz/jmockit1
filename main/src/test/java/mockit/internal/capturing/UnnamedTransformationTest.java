/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.capturing;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.List;

import mockit.AgentProcess;
import mockit.asm.classes.ClassReader;
import mockit.coverage.CodeCoverage;
import mockit.internal.BaseClassModifier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import otherTests.coverage.StandaloneProgram;

/**
 * The Class UnnamedTransformationTest.
 */
class UnnamedTransformationTest {
    /**
     * Instantiates a new unnamed transformation test.
     */
    UnnamedTransformationTest() {
    }

    /**
     * Unnamed callbacks use the class file name.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void unnamedCallbacksUseTheClassFileName(@TempDir Path dir) throws Exception {
        // Keep coverage shutdown hooks and capture registration out of the suite JVM.
        AgentProcess.run(dir, getClass().getName(), "", List.of("-Xverify:all"));
        assertTrue(Files.readString(dir.resolve("coverage.xml")).contains("StandaloneProgram.java"));
    }

    /**
     * Main.
     *
     * @param args
     *            the args
     *
     * @throws Exception
     *             the exception
     */
    public static void main(String[] args) throws Exception {
        ClassLoader loader = StandaloneProgram.class.getClassLoader();
        ProtectionDomain domain = StandaloneProgram.class.getProtectionDomain();
        byte[] bytes;
        try (var in = StandaloneProgram.class.getResourceAsStream("StandaloneProgram.class")) {
            bytes = in.readAllBytes();
        }
        System.setProperty("coverage-classes", StandaloneProgram.class.getName());
        System.setProperty("coverage-output", "xml");
        CodeCoverage coverage = new CodeCoverage();
        byte[] modified = coverage.transform(loader, null, null, domain, bytes);
        assertNotNull(modified);
        new ClassLoader(loader) {
            /**
             * Run.
             *
             * @throws Exception
             *             the exception
             */
            void run() throws Exception {
                Class<?> type = defineClass(null, modified, 0, modified.length, domain);
                type.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
            }
        }.run();

        CaptureOfImplementations<Object> capture = new CaptureOfImplementations<>() {
            @Override
            protected BaseClassModifier createModifier(ClassLoader cl, ClassReader reader, Class<?> base, Object data) {
                return new BaseClassModifier(reader) {
                };
            }

            @Override
            protected void redefineClass(Class<?> type, byte[] code) {
                throw new AssertionError(type);
            }
        };
        CaptureTransformer<Object> transformer = new CaptureTransformer<>(new CapturedType(Object.class), capture, true,
                null);
        assertNotNull(transformer.transform(loader, null, null, domain, bytes));
        try (var in = UnnamedTransformationTest.class.getResourceAsStream("UnnamedTransformationTest.class")) {
            assertNull(transformer.transform(loader, null, null, domain, in.readAllBytes()));
        }
    }
}
