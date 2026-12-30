/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

/**
 * The Class OptionalInjectionTest.
 */
class OptionalInjectionTest {
    /**
     * Instantiates a new optional injection test.
     */
    OptionalInjectionTest() {
    }

    /**
     * Optional apis are independent.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void optionalApisAreIndependent(@TempDir Path dir) throws Exception {
        Path source = dir.resolve("QualifiedCase.java");
        try (var in = getClass().getResourceAsStream("/fixtures/QualifiedCase.java")) {
            Files.copy(in, source);
        }
        String cp = System.getProperty("java.class.path");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-proc:none", "-g:none", "-cp", cp,
                "-d", dir.toString(), source.toString()));
        for (String apis : List.of("none", "javax", "jakarta", "javax,jakarta")) {
            String filtered = Arrays.stream(cp.split(File.pathSeparator)).filter(entry -> {
                String jar = Path.of(entry).getFileName().toString();
                if (jar.startsWith("jakarta.")) {
                    return apis.contains("jakarta");
                }
                return apis.contains("javax") || !(jar.startsWith("javax.") || jar.startsWith("cdi-api-"));
            }).collect(Collectors.joining(File.pathSeparator));
            AgentProcess.run(dir, getClass().getName(), "", List.of("-Dapis=" + apis),
                    dir + File.pathSeparator + filtered);
        }
    }

    /**
     * The Class Pair.
     */
    static class Pair {
        /** The first. */
        final Runnable first;
        /** The second. */
        final Runnable second;

        /**
         * Instantiates a new pair.
         *
         * @param right
         *            the right
         * @param left
         *            the left
         */
        Pair(Runnable right, Runnable left) {
            first = right;
            second = left;
        }
    }

    /**
     * The Class Resource.
     */
    static class Resource {
        /** The closed. */
        int closed;

        /**
         * Instantiates a new resource.
         */
        Resource() {
        }

        /**
         * Close.
         */
        @javax.annotation.PreDestroy
        @jakarta.annotation.PreDestroy
        void close() {
            closed++;
        }
    }

    /**
     * The Class Lifecycle.
     */
    static class Lifecycle {
        /** The left. */
        @Injectable
        Runnable left;
        /** The right. */
        @Injectable
        Runnable right;
        /** The pair. */
        @Tested(availableDuringSetup = true)
        Pair pair;
        /** The first. */
        @Tested(fullyInitialized = true)
        Resource first;
        /** The second. */
        @Tested(fullyInitialized = true)
        Resource second;
        /** The one. */
        Resource one;
        /** The two. */
        Resource two;

        /**
         * Instantiates a new lifecycle.
         */
        Lifecycle() {
        }

        /**
         * Check names.
         */
        @BeforeEach
        void checkNames() {
            assertNotSame(left, right);
            assertSame(right, pair.first);
            assertSame(left, pair.second);
        }

        /**
         * Exercise.
         */
        @RepeatedTest(2)
        void exercise() {
            assertNotSame(first, second);
            one = first;
            two = second;
            assertEquals(0, one.closed);
            assertEquals(0, two.closed);
            new Expectations() {
                {
                    right.run();
                    times = 1;
                }
            };
            pair.first.run();
        }

        /**
         * Check cleanup.
         */
        @AfterEach
        void checkCleanup() {
            int expected = "none".equals(System.getProperty("apis")) ? 0 : 1;
            assertEquals(expected, one.closed);
            assertEquals(expected, two.closed);
        }
    }

    /**
     * Main.
     *
     * @param args
     *            the args
     */
    public static void main(String[] args) {
        String apis = System.getProperty("apis");
        ClassLoader loader = OptionalInjectionTest.class.getClassLoader();
        for (String api : List.of("javax", "jakarta")) {
            for (String name : List.of("inject/Named", "annotation/PreDestroy", "persistence/EntityManager")) {
                assertEquals(apis.contains(api), loader.getResource(api + "/" + name + ".class") != null, api + name);
            }
        }
        var listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(
                LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                        .selectors(selectClass(Lifecycle.class), selectClass("fixture.QualifiedCase")).build(),
                listener);
        var summary = listener.getSummary();
        // Without debug names or either qualifier API there is no safe way to choose between the two mocks.
        boolean none = apis.equals("none");
        if (summary.getTotalFailureCount() > (none ? 1 : 0)) {
            throw new AssertionError(apis, summary.getFailures().get(0).getException());
        }
        assertEquals(none ? 1 : 0, summary.getTotalFailureCount(), apis);
        assertEquals(none ? 2 : 3, summary.getTestsSucceededCount(), apis);
        if (none) {
            var failure = summary.getFailures().get(0);
            assertEquals("usesQualifiersWithoutParameterNames()", failure.getTestIdentifier().getDisplayName());
            assertEquals(IllegalArgumentException.class, failure.getException().getClass());
            assertTrue(failure.getException().getMessage().contains("No constructor in tested class"));
        }
    }
}
