/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import mockit.internal.util.TestMethod;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ParameterNames.
 */
public final class ParameterNames {
    /** The names. */
    private static final ClassValue<AtomicReference<Map<String, String[]>>> NAMES = new ClassValue<>() {
        @Override
        protected AtomicReference<Map<String, String[]>> computeValue(Class<?> type) {
            return new AtomicReference<>();
        }
    };

    /**
     * Instantiates a new parameter names.
     */
    private ParameterNames() {
    }

    /**
     * Has names for class.
     *
     * @param type
     *            the declaring class
     *
     * @return true, if successful
     */
    public static boolean hasNamesForClass(@NonNull Class<?> type) {
        return NAMES.get(type).get() != null;
    }

    // Publish a complete class at once, including classes without any parameter metadata.
    /**
     * Register.
     *
     * @param type
     *            the type
     * @param methods
     *            the methods
     */
    public static void register(Class<?> type, Map<String, String[]> methods) {
        NAMES.get(type).compareAndSet(null, Map.copyOf(methods));
    }

    /**
     * Get name.
     *
     * @param method
     *            the method
     * @param index
     *            the index
     *
     * @return the string
     */
    @NonNull
    public static String getName(@NonNull TestMethod method, @NonNegative int index) {
        String name = getName(method.testClass, method.testMethodDesc, index);
        return name == null ? "param" + index : name;
    }

    /**
     * Get name.
     *
     * @param type
     *            the declaring class
     * @param methodDesc
     *            the method desc
     * @param index
     *            the index
     *
     * @return the string
     */
    @Nullable
    public static String getName(@NonNull Class<?> type, @NonNull String methodDesc, @NonNegative int index) {
        Map<String, String[]> methods = NAMES.get(type).get();
        String[] parameters = methods == null ? null : methods.get(methodDesc);
        return parameters == null || index >= parameters.length ? null : parameters[index];
    }
}
