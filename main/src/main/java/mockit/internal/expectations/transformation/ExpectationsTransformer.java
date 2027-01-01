/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.transformation;

import static mockit.internal.util.Utilities.sameInstance;

import java.lang.instrument.ClassFileTransformer;
import java.lang.ref.WeakReference;
import java.security.ProtectionDomain;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.asm.classes.ClassWriter;
import mockit.asm.classes.WrappingClassVisitor;
import mockit.asm.methods.MethodVisitor;
import mockit.asm.methods.MethodWriter;
import mockit.internal.util.ClassNaming;
import mockit.internal.util.VisitInterruptedException;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ExpectationsTransformer.
 */
public final class ExpectationsTransformer implements ClassFileTransformer {
    /** The base classes. */
    private static final Set<String> BASE_CLASSES = Set.of("mockit/Expectations", "mockit/Verifications",
            "mockit/VerificationsInOrder", "mockit/FullVerifications");

    // Instrumentation treats a thrown exception as an unchanged class. Fail before the block can execute.
    /** The failures. */
    private static final CopyOnWriteArrayList<Failure> failures = new CopyOnWriteArrayList<>();

    /**
     * The Class Failure.
     */
    private static final class Failure extends WeakReference<ClassLoader> {
        /** The name. */
        final String name;
        /** The reason. */
        final String reason;
        /** The bootstrap. */
        final boolean bootstrap;

        /**
         * Instantiates a new failure.
         *
         * @param loader
         *            the loader
         * @param className
         *            the class name
         * @param cause
         *            the cause
         */
        Failure(ClassLoader loader, String className, Throwable cause) {
            super(loader);
            bootstrap = loader == null;
            name = className.replace('/', '.');
            reason = cause.toString();
        }
    }

    /**
     * Check transformation.
     *
     * @param block
     *            the block
     */
    public static void checkTransformation(Class<?> block) {
        for (Failure failure : failures) {
            ClassLoader loader = failure.get();
            if (loader == null && !failure.bootstrap) {
                failures.remove(failure);
            } else if (sameInstance(loader, block.getClassLoader()) && failure.name.equals(block.getName())) {
                throw new IllegalStateException(
                        "Failed to transform invocation block " + failure.name + ": " + failure.reason);
            }
        }
    }

    /**
     * Instantiates a new expectations transformer.
     */
    public ExpectationsTransformer() {
    }

    @Override
    public byte @Nullable [] transform(@Nullable ClassLoader loader, @NonNull String className,
            @Nullable Class<?> classBeingRedefined, @Nullable ProtectionDomain protectionDomain,
            byte @NonNull [] classfileBuffer) {
        if (classBeingRedefined == null && protectionDomain != null && className != null) {
            boolean anonymousClass = ClassNaming.isAnonymousClass(className);

            if (anonymousClass && !isJMockitClass(className) && !className.startsWith("org/junit/")) {
                ClassReader cr = new ClassReader(classfileBuffer);
                String superClassName = cr.getSuperName();

                if (!BASE_CLASSES.contains(superClassName)) {
                    return null;
                }

                try {
                    return modifyInvocationsSubclass(cr, className);
                } catch (VisitInterruptedException ignored) {
                    return null;
                } catch (RuntimeException | Error failure) {
                    failures.add(new Failure(loader, className, failure));
                }
            }
        }

        return null;
    }

    /**
     * Is j mockit class.
     *
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    private static boolean isJMockitClass(@NonNull String classDesc) {
        return classDesc.startsWith("mockit/") && (classDesc.startsWith("mockit/internal/")
                || classDesc.startsWith("mockit/coverage/") || classDesc.startsWith("mockit/integration/"));
    }

    /**
     * Modify invocations subclass.
     *
     * @param cr
     *            the cr
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    private static byte @Nullable [] modifyInvocationsSubclass(@NonNull ClassReader cr,
            @NonNull final String classDesc) {
        ClassWriter cw = new ClassWriter(cr);

        ClassVisitor modifier = new WrappingClassVisitor(cw) {
            @Override
            public MethodVisitor visitMethod(int access, @NonNull String name, @NonNull String desc,
                    @Nullable String signature, String @Nullable [] exceptions) {
                MethodWriter mw = cw.visitMethod(access, name, desc, signature, exceptions);

                if (!"<init>".equals(name)) {
                    return mw;
                }

                return new InvocationBlockModifier(mw, classDesc);
            }
        };

        cr.accept(modifier);
        return modifier.toByteArray();
    }
}
