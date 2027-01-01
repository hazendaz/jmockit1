/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import mockit.internal.startup.Startup;

/** Runs a test program in a bounded JVM with the current build of the agent. */
public final class AgentProcess {
    /**
     * Instantiates a new agent process.
     */
    private AgentProcess() {
    }

    /**
     * Run.
     *
     * @param dir
     *            the dir
     * @param program
     *            the program
     * @param options
     *            the options
     * @param properties
     *            the properties
     *
     * @return the string
     *
     * @throws Exception
     *             the exception
     */
    public static String run(Path dir, String program, String options, List<String> properties) throws Exception {
        return run(dir, program, options, properties, System.getProperty("java.class.path"));
    }

    /**
     * Run.
     *
     * @param dir
     *            the dir
     * @param program
     *            the program
     * @param options
     *            the options
     * @param properties
     *            the properties
     * @param classPath
     *            the class path
     *
     * @return the string
     *
     * @throws Exception
     *             the exception
     */
    public static String run(Path dir, String program, String options, List<String> properties, String classPath)
            throws Exception {
        // The current build's classes are on the child class path even before Maven packages the agent.
        Manifest manifest = new Manifest();
        Attributes attributes = manifest.getMainAttributes();
        attributes.putValue("Manifest-Version", "1.0");
        attributes.putValue("Premain-Class", Startup.class.getName());
        attributes.putValue("Can-Redefine-Classes", "true");
        attributes.putValue("Can-Retransform-Classes", "true");
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(dir.resolve("agent.jar")), manifest)) {
            jar.finish();
        }
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        // Include the isolated launches in Maven's report. Leave application fixtures untouched.
        Path destination = Path.of("target", "jacoco.exec").toAbsolutePath();
        for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            String[] agent = argument.split("=destfile=", 2);
            if (argument.startsWith("-javaagent:") && argument.contains("org.jacoco.agent-") && agent.length == 2
                    && !agent[1].contains(",") && destination.equals(Path.of(agent[1]))) {
                command.add(argument + ",append=true,includes=mockit.*");
            }
        }
        command.add("-javaagent:agent.jar" + options);
        command.addAll(properties);
        command.addAll(List.of("-cp", classPath, program));
        Path log = dir.resolve("child.log");
        Process child = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        try {
            assertTrue(child.waitFor(45, TimeUnit.SECONDS), "Child JVM timed out");
            String output = Files.readString(log);
            assertEquals(0, child.exitValue(), output);
            return output;
        } finally {
            child.destroyForcibly();
        }
    }
}
