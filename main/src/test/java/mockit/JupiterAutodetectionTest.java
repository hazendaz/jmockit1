/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.Extension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

/**
 * The Class JupiterAutodetectionTest.
 */
public class JupiterAutodetectionTest {
    /** The property. */
    private static final String PROPERTY = "junit.jupiter.extensions.autodetection.enabled";

    /**
     * Instantiates a new jupiter autodetection test.
     */
    public JupiterAutodetectionTest() {
    }

    /**
     * Defaults to automatic discovery.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void defaultsToAutomaticDiscovery(@TempDir Path dir) throws Exception {
        run(dir, true);
    }

    /**
     * Keeps explicit automatic discovery.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void keepsExplicitAutomaticDiscovery(@TempDir Path dir) throws Exception {
        run(dir, true, "-D" + PROPERTY + "=true");
    }

    /**
     * Allows explicit registration without other services.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void allowsExplicitRegistrationWithoutOtherServices(@TempDir Path dir) throws Exception {
        run(dir, false, "-D" + PROPERTY + "=false");
    }

    /**
     * Run.
     *
     * @param dir
     *            the dir
     * @param expected
     *            the expected
     * @param options
     *            the options
     *
     * @throws Exception
     *             the exception
     */
    private static void run(Path dir, boolean expected, String... options) throws Exception {
        Path services = Files.createDirectories(dir.resolve("META-INF/services"));
        Files.writeString(services.resolve(Extension.class.getName()), OtherExtension.class.getName());
        String output = AgentProcess.run(dir, JupiterAutodetectionTest.class.getName(), "", List.of(options));
        org.junit.jupiter.api.Assertions.assertTrue(output.contains("autodetection=" + expected), output);
    }

    /**
     * The Class OtherExtension.
     */
    public static class OtherExtension implements BeforeEachCallback {
        /** The calls. */
        static int calls;

        /**
         * Instantiates a new other extension.
         */
        public OtherExtension() {
        }

        @Override
        public void beforeEach(ExtensionContext context) {
            calls++;
        }
    }

    /**
     * The Class Service.
     */
    static class Service {

        /**
         * Instantiates a new service.
         */
        Service() {
        }
    }

    /**
     * The Class Automatic.
     */
    static class Automatic {
        /** The service. */
        @Tested
        Service service;

        /**
         * Instantiates a new automatic.
         */
        Automatic() {
        }

        /**
         * Injected only when discovered.
         */
        @Test
        void injectedOnlyWhenDiscovered() {
            assertEquals(Boolean.getBoolean(PROPERTY), service != null);
        }
    }

    /**
     * The Class Explicit.
     */
    @ExtendWith(JMockitExtension.class)
    static class Explicit {
        /**
         * Instantiates a new explicit.
         */
        Explicit() {
        }

        /**
         * Always injected.
         *
         * @param value
         *            the value
         */
        @Test
        void alwaysInjected(@Injectable("42") int value) {
            assertEquals(42, value);
        }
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
        // Keep the additional service descriptor local to this launcher.
        Thread thread = Thread.currentThread();
        ClassLoader parent = thread.getContextClassLoader();
        try (var loader = new URLClassLoader(new URL[] { Path.of(".").toUri().toURL() }, parent)) {
            thread.setContextClassLoader(loader);
            var request = LauncherDiscoveryRequestBuilder.request().filters(includeEngines("junit-jupiter"))
                    .selectors(selectClass(Automatic.class), selectClass(Explicit.class)).build();
            var listener = new SummaryGeneratingListener();
            LauncherFactory.create().execute(request, listener);
            var result = listener.getSummary();
            if (!result.getFailures().isEmpty()) {
                throw new AssertionError("Jupiter fixture failed", result.getFailures().get(0).getException());
            }
            assertEquals(2, result.getTestsSucceededCount());
            assertEquals(Boolean.getBoolean(PROPERTY) ? 2 : 0, OtherExtension.calls);
            System.out.println("autodetection=" + System.getProperty(PROPERTY));
        } finally {
            thread.setContextClassLoader(parent);
        }
    }
}
