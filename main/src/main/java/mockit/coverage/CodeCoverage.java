/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.concurrent.Phaser;

import mockit.asm.metadata.ClassMetadataReader;
import mockit.coverage.data.CoverageData;
import mockit.coverage.modification.ClassModification;
import mockit.coverage.modification.ClassesNotLoaded;
import mockit.internal.startup.Startup;

/**
 * The Class CodeCoverage.
 */
public final class CodeCoverage implements ClassFileTransformer {
    /** The class modification. */
    @NonNull
    private final ClassModification classModification;
    /** The transformations. */
    private final Phaser transformations = new Phaser(1);
    /** The closing. */
    private boolean closing;

    /**
     * Begin transformation.
     *
     * @return true, if successful
     */
    private synchronized boolean beginTransformation() {
        if (closing) {
            return false;
        }
        transformations.register();
        return true;
    }

    /**
     * Main.
     *
     * @param args
     *            the args
     */
    public static void main(@NonNull String[] args) {
        OutputFileGenerator generator = createOutputFileGenerator();
        generator.generateAggregateReportFromInputFiles(args);
    }

    /**
     * Create output file generator.
     *
     * @return the output file generator
     */
    @NonNull
    private static OutputFileGenerator createOutputFileGenerator() {
        OutputFileGenerator generator = new OutputFileGenerator();
        CoverageData.instance().setWithCallPoints(generator.isWithCallPoints());
        return generator;
    }

    /**
     * Active.
     *
     * @return true, if successful
     */
    public static boolean active() {
        String coverageOutput = Configuration.getProperty("output");
        String coverageClasses = Configuration.getProperty("classes");
        return (coverageOutput != null || coverageClasses != null) && !"none".equals(coverageOutput)
                && !"none".equals(coverageClasses);
    }

    /**
     * Instantiates a new code coverage.
     */
    public CodeCoverage() {
        classModification = new ClassModification();
        final OutputFileGenerator outputGenerator = createOutputFileGenerator();
        final CoverageCheck coverageCheck = CoverageCheck.createIfApplicable();

        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override
            public void run() {
                TestRun.terminate();

                try {
                    generateOutput(outputGenerator);
                } catch (RuntimeException | AssertionError failure) {
                    if (coverageCheck != null) {
                        try {
                            coverageCheck.verifyThresholds(true);
                        } catch (RuntimeException | AssertionError checkFailure) {
                            failure.addSuppressed(checkFailure);
                        }
                    }
                    throw failure;
                }

                if (coverageCheck != null) {
                    coverageCheck.verifyThresholds(false);
                }
            }
        });
    }

    /**
     * Generate output.
     *
     * @param generator
     *            the generator
     */
    private void generateOutput(OutputFileGenerator generator) {
        boolean generate = generator.isOutputToBeGenerated();
        try {
            if (generate && classModification.shouldConsiderClassesNotLoaded()) {
                new ClassesNotLoaded(classModification).gatherCoverageData();
            }
        } finally {
            synchronized (this) {
                closing = true;
            }
            Startup.instrumentation().removeTransformer(this);
            // Wait without holding a lock needed by recursive class loading.
            transformations.arriveAndAwaitAdvance();
        }
        if (generate) {
            generator.generate();
        }
    }

    @Nullable
    @Override
    public byte[] transform(@Nullable ClassLoader loader, @Nullable String internalClassName,
            @Nullable Class<?> classBeingRedefined, @Nullable ProtectionDomain protectionDomain,
            @NonNull byte[] originalClassfile) {
        if (loader == null || classBeingRedefined != null || protectionDomain == null || !beginTransformation()) {
            return null;
        }

        try {
            String name = internalClassName == null ? new ClassMetadataReader(originalClassfile).getThisClass()
                    : internalClassName;
            String className = name.replace('/', '.');
            return classModification.modifyClass(className, loader, protectionDomain, originalClassfile);
        } finally {
            transformations.arriveAndDeregister();
        }
    }
}
