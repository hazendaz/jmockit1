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
        try (InputStream input = type.getResourceAsStream("/" + name + ".class")) {
            if (input == null) {
                return true;
            }
            byte[] code = input.readAllBytes();
            String bytes = new String(code, StandardCharsets.ISO_8859_1);
            if (bytes.contains("mockit/")) {
                return true;
            }
            // Anonymous Expectations and MockUp subclasses may be the only reference in the method body.
            if (bytes.contains(name + '$')) {
                for (String nested : new ClassMetadataReader(code).getNestedClassNames()) {
                    if (referencesJMockit(type, nested)) {
                        return true;
                    }
                }
            }
            return false;
        }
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
