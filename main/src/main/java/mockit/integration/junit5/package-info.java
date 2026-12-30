/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
/**
 * Integrates JMockit with JUnit Jupiter through {@link mockit.integration.junit5.JMockitExtension}. Start the test JVM
 * with the JMockit agent. Jupiter can discover the extension automatically or register it explicitly with
 * {@code @ExtendWith(JMockitExtension.class)}.
 * <h2>Parameters and setup</h2> The extension resolves parameters annotated with {@link mockit.Mocked},
 * {@link mockit.Injectable}, {@link mockit.Capturing} or {@link mockit.Tested} on the current test method and on
 * {@code @BeforeAll}, {@code @BeforeEach}, {@code @AfterEach} and {@code @AfterAll} methods. Constructor parameters are
 * unsupported. Each method receives its own arguments. Use a field to share an object between setup and the test.
 * <h2>Verification and cleanup</h2> After the test body, JMockit verifies recorded expectations and fake invocation
 * counts before rolling back method-local fakes. Fakes applied in {@code @BeforeEach} remain in scope through
 * {@code @AfterEach}. Use {@link mockit.Tested#availableDuringSetup()} for tested fields needed during both callbacks.
 * If setup fails, the extension also attempts cleanup when the test body was skipped.
 * <h2>Isolation</h2> Class redefinitions affect the entire JVM. Run tests sequentially within a JVM and use separate
 * JVMs for parallel tests. Worker threads may replay calls during a test. Join them before verification and keep
 * recording, verification and lifecycle callbacks on the test thread.
 */
package mockit.integration.junit5;
