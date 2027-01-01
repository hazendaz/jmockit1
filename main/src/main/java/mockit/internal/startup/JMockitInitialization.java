/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.startup;

import static java.util.Arrays.asList;

import static mockit.internal.util.ClassLoad.loadClassAtStartup;
import static mockit.internal.util.ClassLoad.searchTypeInClasspath;

import java.lang.instrument.Instrumentation;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import mockit.MockUp;
import mockit.coverage.CodeCoverage;
import mockit.integration.junit3.FakeTestResult;
import mockit.integration.junit4.FakeFrameworkMethod;
import mockit.integration.junit4.FakeRunNotifier;
import mockit.internal.reflection.ConstructorReflection;
import mockit.internal.util.StackTrace;

import org.jspecify.annotations.NonNull;

/**
 * The Class JMockitInitialization.
 */
final class JMockitInitialization {
    /**
     * Instantiates a new j mockit initialization.
     */
    private JMockitInitialization() {
    }

    /**
     * Initialize.
     *
     * @param inst
     *            the inst
     * @param activateCoverage
     *            the activate coverage
     */
    static void initialize(@NonNull Instrumentation inst, boolean activateCoverage) {
        if (activateCoverage || CodeCoverage.active()) {
            inst.addTransformer(new CodeCoverage());
        }

        applyInternalStartupFakesAsNeeded();
        applyUserSpecifiedStartupFakesIfAny();
    }

    /**
     * Apply internal startup fakes as needed.
     */
    private static void applyInternalStartupFakesAsNeeded() {
        if (searchTypeInClasspath("junit.framework.TestResult", true) != null) {
            new FakeTestResult();
        }
        if (searchTypeInClasspath("org.junit.runners.model.FrameworkMethod", true) != null
                || searchTypeInClasspath("org.junit.vintage.engine.VintageTestEngine", true) != null) {
            new FakeRunNotifier();
            new FakeFrameworkMethod();
        }

        if (searchTypeInClasspath("org.junit.jupiter.api.extension.Extension", true) != null) {
            // Jupiter discovers every service-loaded extension, so respect a JVM-wide opt-out.
            System.getProperties().putIfAbsent("junit.jupiter.extensions.autodetection.enabled", "true");
        }
    }

    /**
     * Apply user specified startup fakes if any.
     */
    private static void applyUserSpecifiedStartupFakesIfAny() {
        Collection<String> fakeClasses = getFakeClasses();

        for (String fakeClassName : fakeClasses) {
            applyStartupFake(fakeClassName);
        }
    }

    /**
     * Gets the fake classes.
     *
     * @return the fake classes
     */
    @NonNull
    private static Collection<String> getFakeClasses() {
        String commaOrSpaceSeparatedValues = System.getProperty("fakes");

        if (commaOrSpaceSeparatedValues == null) {
            return List.of();
        }

        // noinspection DynamicRegexReplaceableByCompiledPattern
        String[] fakeClassNames = commaOrSpaceSeparatedValues.split("\\s*,\\s*|\\s+");
        Set<String> uniqueClassNames = new HashSet<>(asList(fakeClassNames));
        uniqueClassNames.remove("");
        return uniqueClassNames;
    }

    /**
     * Apply startup fake.
     *
     * @param fakeClassName
     *            the fake class name
     */
    private static void applyStartupFake(@NonNull String fakeClassName) {
        String argument = null;
        int p = fakeClassName.indexOf('=');

        if (p > 0) {
            argument = fakeClassName.substring(p + 1);
            fakeClassName = fakeClassName.substring(0, p);
        }

        try {
            Class<?> fakeClass = loadClassAtStartup(fakeClassName);

            if (MockUp.class.isAssignableFrom(fakeClass)) {
                if (argument == null) {
                    ConstructorReflection.newInstanceUsingDefaultConstructor(fakeClass);
                } else {
                    ConstructorReflection.newInstanceUsingCompatibleConstructor(fakeClass, argument);
                }
            }
        } catch (UnsupportedOperationException ignored) {
            // This JVM does not support the requested startup fake.
        } catch (Throwable unexpectedFailure) {
            StackTrace.filterStackTrace(unexpectedFailure);
            unexpectedFailure.printStackTrace();
        }
    }
}
