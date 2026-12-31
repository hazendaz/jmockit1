/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;

import mockit.Tested;
import mockit.asm.metadata.ClassMetadataReader;

/** Decide once per loaded class, without retransformation or initialization of the test class. */
public final class JUnitTestClass {
    /** The participates. */
    private static final ClassValue<Boolean> PARTICIPATES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            if (type == Object.class) {
                return false;
            }
            try {
                if (referencesJMockit(type, type.getName().replace('.', '/')) || usesTestedAnnotation(type)) {
                    return true;
                }
                if (type.isMemberClass() && !java.lang.reflect.Modifier.isStatic(type.getModifiers())
                        && usesJMockit(type.getEnclosingClass())) {
                    return true;
                }
                for (Class<?> contract : type.getInterfaces()) {
                    if (usesJMockit(contract)) {
                        return true;
                    }
                }
                Class<?> parent = type.getSuperclass();
                return parent != null && usesJMockit(parent);
            } catch (IOException | LinkageError | SecurityException unavailable) {
                // Preserve the existing lifecycle when a custom loader cannot expose the class.
                return true;
            }
        }
    };

    /**
     * Instantiates a new j unit test class.
     */
    private JUnitTestClass() {
    }

    /**
     * Uses j mockit.
     *
     * @param type
     *            the type
     *
     * @return true, if successful
     */
    public static boolean usesJMockit(Class<?> type) {
        return type == null || PARTICIPATES.get(type);
    }

    /**
     * References j mockit.
     *
     * @param type
     *            the type
     * @param name
     *            the name
     *
     * @return true, if successful
     *
     * @throws IOException
     *             the io exception
     */
    private static boolean referencesJMockit(Class<?> type, String name) throws IOException {
        // A test can delegate all mocking to a helper whose anonymous subclass is the only
        // direct reference to JMockit. Walk resources once per name, even for cyclic helpers.
        var pending = new ArrayDeque<String>();
        var seen = new HashSet<String>();
        pending.add(name);
        seen.add(name);
        while (!pending.isEmpty()) {
            String current = pending.remove();
            try (InputStream input = type.getResourceAsStream("/" + current + ".class")) {
                if (input == null) {
                    if (current.equals(name) || current.startsWith(name + '$')) {
                        return true;
                    }
                    continue;
                }
                byte[] code = input.readAllBytes();
                if (new String(code, StandardCharsets.ISO_8859_1).contains("mockit/")) {
                    return true;
                }
                for (String owner : new ClassMetadataReader(code).getReferencedClassNames()) {
                    if (seen.add(owner) && isPotentialHelper(owner)) {
                        pending.add(owner);
                    }
                }
            }
        }
        return false;
    }

    /**
     * Avoids walking through framework internals when looking for helpers.
     *
     * @param name
     *            internal class name from the constant pool
     *
     * @return whether to inspect this class for delegated mocking outside the JDK and test frameworks
     */
    private static boolean isPotentialHelper(String name) {
        return !name.startsWith("[") && !name.startsWith("java/") && !name.startsWith("jdk/")
                && !name.startsWith("sun/") && !name.startsWith("com/sun/") && !name.startsWith("org/junit/")
                && !name.startsWith("junit/") && !name.startsWith("org/mockito/") && !name.startsWith("org/hamcrest/");
    }

    /**
     * Uses tested annotation.
     *
     * @param type
     *            the type
     *
     * @return true, if successful
     */
    private static boolean usesTestedAnnotation(Class<?> type) {
        for (Field field : type.getDeclaredFields()) {
            for (Annotation annotation : field.getDeclaredAnnotations()) {
                if (annotation.annotationType().isAnnotationPresent(Tested.class)) {
                    return true;
                }
            }
        }
        return false;
    }
}
