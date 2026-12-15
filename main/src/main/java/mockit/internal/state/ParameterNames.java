/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import mockit.internal.util.TestMethod;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ParameterNames.
 */
public final class ParameterNames {
    /** The classes to methods to parameters. */
    private static final Map<String, Map<String, String[]>> classesToMethodsToParameters = new HashMap<>();

    /**
     * Instantiates a new parameter names.
     */
    private ParameterNames() {
    }

    /**
     * Has names for class.
     *
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    public static boolean hasNamesForClass(@NonNull String classDesc) {
        return classesToMethodsToParameters.containsKey(classDesc);
    }

    /**
     * Register.
     *
     * @param classDesc
     *            the class desc
     * @param memberName
     *            the member name
     * @param memberDesc
     *            the member desc
     * @param names
     *            the names
     */
    public static void register(@NonNull String classDesc, @NonNull String memberName, @NonNull String memberDesc,
            @NonNull String[] names) {
        Map<String, String[]> methodsToParameters = classesToMethodsToParameters.get(classDesc);

        if (methodsToParameters == null) {
            methodsToParameters = new HashMap<>();
            classesToMethodsToParameters.put(classDesc, methodsToParameters);
        }

        String methodKey = memberName + memberDesc;
        methodsToParameters.put(methodKey, names);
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
        String name = getName(method.testClassDesc, method.testMethodDesc, index);
        return name == null ? "param" + index : name;
    }

    /**
     * Get name.
     *
     * @param classDesc
     *            the class desc
     * @param methodDesc
     *            the method desc
     * @param index
     *            the index
     *
     * @return the string
     */
    @Nullable
    public static String getName(@NonNull String classDesc, @NonNull String methodDesc, @NonNegative int index) {
        Map<String, String[]> methodsToParameters = classesToMethodsToParameters.get(classDesc);

        if (methodsToParameters == null) {
            return null;
        }

        String[] parameterNames = methodsToParameters.get(methodDesc);
        return parameterNames[index];
    }
}
