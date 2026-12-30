/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package consumer;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.EngineFilter.includeEngines;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.ServiceLoader;
import java.util.jar.Attributes;
import java.util.jar.JarFile;

import mockit.Injectable;
import mockit.Mock;
import mockit.MockUp;
import mockit.Tested;
import mockit.internal.startup.Startup;

import org.junit.jupiter.api.extension.Extension;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.testng.ITestNGListener;

/** Compiled and launched outside the unit test classpath after the agent JAR is built. */
public final class PackagedAgent {
    /**
     * Instantiates a new packaged agent.
     */
    private PackagedAgent() {
    }

    /**
     * Main.
     *
     * @param args the args
     * @throws Exception the exception
     */
    public static void main(String[] args) throws Exception {
        Path jar = Path.of(args[0]).toRealPath();
        checkSource(jar, Startup.class);
        checkSource(jar, MockUp.class);
        String mode = args[1];
        if ("no-agent".equals(mode)) {
            try {
                Startup.verifyInitialization();
                throw new AssertionError("Startup succeeded without -javaagent");
            } catch (IllegalStateException expected) {
                check(expected.getMessage().equals("JMockit didn't get initialized; please check the -javaagent JVM initialization parameter was used"),
                        expected.toString());
            }
            System.out.println("Verified missing agent diagnostic");
            return;
        }
        try (JarFile file = new JarFile(jar.toFile())) {
            for (String name : new String[] { "META-INF/LICENSE", "META-INF/NOTICE" }) {
                check(file.getEntry(name) != null && file.getEntry(name).getSize() > 0, "Missing or empty " + name);
            }
            Attributes attributes = file.getManifest().getMainAttributes();
            check(Startup.class.getName().equals(attributes.getValue("Premain-Class")), "Wrong Premain-Class");
            for (String flag : new String[] { "Can-Redefine-Classes", "Can-Retransform-Classes" }) {
                check(Boolean.parseBoolean(attributes.getValue(flag)), "Missing manifest capability " + flag);
            }
        }
        Startup.verifyInitialization();
        check(Startup.instrumentation().isRedefineClassesSupported(), "Cannot redefine classes");
        check(Startup.instrumentation().isRetransformClassesSupported(), "Cannot retransform classes");
        checkProvider(jar, Extension.class, "mockit.integration.junit5.JMockitExtension");
        checkProvider(jar, ITestNGListener.class, "mockit.integration.testng.TestNGRunnerDecorator");

        boolean withJacoco = !"standalone".equals(mode);
        if (withJacoco) {
            verifyProbes();
        }
        run("junit-jupiter", Jupiter.class);
        check(new Service().value() == 1, "Fake survived test teardown");
        if (withJacoco) {
            verifyProbes();
        }
        run("junit-vintage", Vintage.class);
        run("testng", TestNG.class);
        System.out.println("Verified packaged JMockit agent " + jar + " (" + mode + ")");
    }

    /**
     * Verify probes.
     *
     * @throws Exception the exception
     */
    private static void verifyProbes() throws Exception {
        // Check that the transformed dependency still records execution after JMockit restores it.
        var init = Arrays.stream(Service.class.getDeclaredMethods())
                .filter(method -> method.isSynthetic() && method.getName().equals("$jacocoInit"))
                .findFirst().orElseThrow(() -> new AssertionError("Service was not instrumented by JaCoCo"));
        check(init.trySetAccessible(), "Cannot access JaCoCo probes");
        boolean[] probes = (boolean[]) init.invoke(null, new Object[init.getParameterCount()]);
        Service service = new Service();
        Arrays.fill(probes, false);
        check(service.value() == 1, "Expected original method");
        for (boolean hit : probes) {
            if (hit) {
                return;
            }
        }
        throw new AssertionError("No JaCoCo probe fired");
    }

    /**
     * Check source.
     *
     * @param jar the jar
     * @param type the type
     * @throws Exception the exception
     */
    private static void checkSource(Path jar, Class<?> type) throws Exception {
        Path actual = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        check(Files.isSameFile(jar, actual), type.getName() + " loaded from " + actual + " instead of " + jar);
    }

    /**
     * Check provider.
     *
     * @param jar the jar
     * @param service the service
     * @param expected the expected
     * @throws Exception the exception
     */
    private static void checkProvider(Path jar, Class<?> service, String expected) throws Exception {
        ServiceLoader.Provider<?> provider = ServiceLoader.load(service).stream()
                .filter(candidate -> expected.equals(candidate.type().getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + service.getName() + " provider " + expected));
        checkSource(jar, provider.type());
    }

    /**
     * Run.
     *
     * @param engine the engine
     * @param fixture the fixture
     */
    private static void run(String engine, Class<?> fixture) {
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request().filters(includeEngines(engine))
                .selectors(selectClass(fixture)).build(), listener);
        TestExecutionSummary result = listener.getSummary();
        if (!result.getFailures().isEmpty()) {
            throw new AssertionError(engine + " failed", result.getFailures().get(0).getException());
        }
        check(result.getTestsFoundCount() == 1 && result.getTestsSucceededCount() == 1,
                engine + " expected one passing test, found " + result.getTestsFoundCount()
                        + ", passed " + result.getTestsSucceededCount());
    }

    /**
     * Check.
     *
     * @param condition the condition
     * @param message the message
     */
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * The Class Service.
     */
    public static class Service {
        /**
         * Instantiates a new service.
         */
        public Service() {
        }

        /**
         * Value.
         *
         * @return the int
         */
        public int value() {
            return 1;
        }
    }

    /**
     * The Class Jupiter.
     */
    public static class Jupiter {
        /**
         * Instantiates a new jupiter.
         */
        public Jupiter() {
        }

        /**
         * Fake.
         *
         * @param value the value
         */
        @org.junit.jupiter.api.Test
        void fake(@Injectable("42") int value) {
            check(value == 42, "Jupiter parameter resolution failed");
            new MockUp<Service>() {
                /**
                 * Value.
                 *
                 * @return the int
                 */
                @Mock
                public int value() {
                    return 2;
                }
            };
            check(new Service().value() == 2, "Fake was not applied");
        }
    }

    /**
     * The Class Vintage.
     */
    public static class Vintage {
        /** The service. */
        @Tested
        Service service;

        /**
         * Instantiates a new vintage.
         */
        public Vintage() {
        }

        /**
         * Inject.
         */
        @org.junit.Test
        public void inject() {
            check(service != null, "JUnit 4 integration inactive");
        }
    }

    /**
     * The Class TestNG.
     */
    public static class TestNG {
        /** The service. */
        @Tested
        Service service;

        /**
         * Instantiates a new test ng.
         */
        public TestNG() {
        }

        /**
         * Inject.
         */
        @org.testng.annotations.Test
        public void inject() {
            check(service != null, "TestNG listener inactive");
        }
    }
}
