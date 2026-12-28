/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.startup;

import static java.lang.reflect.Modifier.PUBLIC;
import static java.lang.reflect.Modifier.STATIC;
import static java.lang.reflect.Modifier.isPublic;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.security.ProtectionDomain;

import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.asm.classes.ClassWriter;
import mockit.asm.classes.WrappingClassVisitor;
import mockit.asm.jvmConstants.Access;
import mockit.internal.ClassLoadingBridge;
import mockit.internal.expectations.mocking.MockedBridge;
import mockit.internal.faking.FakeBridge;
import mockit.internal.faking.FakeMethodBridge;

/**
 * The Class ClassLoadingBridgeFields.
 */
final class ClassLoadingBridgeFields {
    /**
     * Instantiates a new class loading bridge fields.
     */
    private ClassLoadingBridgeFields() {
    }

    /**
     * Create synthetic fields in jre class to hold class loading bridges.
     *
     * @param instrumentation
     *            the instrumentation
     */
    static void createSyntheticFieldsInJREClassToHoldClassLoadingBridges(@NonNull Instrumentation instrumentation) {
        install(instrumentation, "java.lang.NegativeArraySizeException", "java.security.Provider",
                "java.io.UTFDataFormatException", "java.util.TooManyListenersException",
                "java.lang.IllegalThreadStateException");
    }

    /**
     * Install.
     *
     * @param instrumentation
     *            the instrumentation
     * @param candidates
     *            the candidates
     */
    static void install(Instrumentation instrumentation, String... candidates) {
        FieldAdditionTransformer transformer = new FieldAdditionTransformer();
        instrumentation.addTransformer(transformer);
        try {
            for (String candidate : candidates) {
                transformer.expected = candidate.replace('.', '/');
                try {
                    Class<?> host = Class.forName(candidate, false, null);
                    if (hasBridge(host, MockedBridge.MB) && hasBridge(host, FakeBridge.MB)
                            && hasBridge(host, FakeMethodBridge.MB)) {
                        ClassLoadingBridge.hostJREClassName = transformer.expected;
                        return;
                    }
                } catch (ClassNotFoundException | NoSuchFieldException unavailable) {
                    // Already loaded hosts cannot acquire fields through redefinition.
                }
            }
            throw new IllegalStateException("No bootstrap class available for JMockit bridges. "
                    + "Start the JMockit javaagent before other agents.");
        } finally {
            transformer.expected = null;
            instrumentation.removeTransformer(transformer);
        }
    }

    /**
     * Has bridge.
     *
     * @param host
     *            the host
     * @param bridge
     *            the bridge
     *
     * @return true, if successful
     *
     * @throws NoSuchFieldException
     *             the no such field exception
     */
    private static boolean hasBridge(Class<?> host, ClassLoadingBridge bridge) throws NoSuchFieldException {
        Field field = host.getDeclaredField(bridge.id);
        return field.isSynthetic() && isPublic(field.getModifiers())
                && java.lang.reflect.Modifier.isStatic(field.getModifiers())
                && field.getType() == InvocationHandler.class;
    }

    /**
     * The Class FieldAdditionTransformer.
     */
    private static final class FieldAdditionTransformer implements ClassFileTransformer {
        /** The field access. */
        private static final int FIELD_ACCESS = PUBLIC + STATIC + Access.SYNTHETIC;
        /** The expected. */
        @Nullable
        private volatile String expected;

        /**
         * Instantiates a new field addition transformer.
         */
        private FieldAdditionTransformer() {
        }

        @Override
        public byte[] transform(@Nullable ClassLoader loader, @NonNull String className,
                @Nullable Class<?> classBeingRedefined, @Nullable ProtectionDomain protectionDomain,
                @NonNull byte[] classfileBuffer) {
            if (loader == null && classBeingRedefined == null && className != null && className.equals(expected)) {
                ClassReader cr = new ClassReader(classfileBuffer);

                if (isPublic(cr.getAccess())) {
                    return getModifiedJREClassWithAddedFields(cr);
                }
            }

            return null;
        }

        /**
         * Get modified jre class with added fields.
         *
         * @param classReader
         *            the class reader
         *
         * @return the byte[]
         */
        @NonNull
        private static byte[] getModifiedJREClassWithAddedFields(@NonNull ClassReader classReader) {
            ClassWriter cw = new ClassWriter(classReader);

            ClassVisitor cv = new WrappingClassVisitor(cw) {
                @Override
                public void visitEnd() {
                    addField(MockedBridge.MB);
                    addField(FakeBridge.MB);
                    addField(FakeMethodBridge.MB);
                }

                /**
                 * Add field.
                 *
                 * @param mb
                 *            the mb
                 */
                private void addField(@NonNull ClassLoadingBridge mb) {
                    cw.visitField(FIELD_ACCESS, mb.id, "Ljava/lang/reflect/InvocationHandler;", null, null);
                }
            };

            classReader.accept(cv);
            return cw.toByteArray();
        }
    }
}
