/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;

import mockit.asm.types.ArrayType;
import mockit.asm.types.JavaType;
import mockit.asm.types.PrimitiveType;

/**
 * The Class TypeDescriptor.
 */
public final class TypeDescriptor {
    /** The no parameters. */
    private static final Class<?>[] NO_PARAMETERS = {};

    /**
     * Instantiates a new type descriptor.
     */
    private TypeDescriptor() {
    }

    /**
     * Get parameter types.
     *
     * @param methodDesc
     *            the method desc
     *
     * @return the class
     */
    @NonNull
    public static Class<?>[] getParameterTypes(@NonNull String methodDesc) {
        JavaType[] paramTypes = JavaType.getArgumentTypes(methodDesc);

        if (paramTypes.length == 0) {
            return NO_PARAMETERS;
        }

        Class<?>[] paramClasses = new Class<?>[paramTypes.length];

        for (int i = 0; i < paramTypes.length; i++) {
            paramClasses[i] = getClassForType(paramTypes[i]);
        }

        return paramClasses;
    }

    /**
     * Get return type.
     *
     * @param methodSignature
     *            the method signature
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getReturnType(@NonNull String methodSignature) {
        String methodDesc = methodDescriptionWithoutTypeArguments(methodSignature);
        JavaType returnType = JavaType.getReturnType(methodDesc);
        return getClassForType(returnType);
    }

    /**
     * Method description without type arguments.
     *
     * @param methodSignature
     *            the method signature
     *
     * @return the string
     */
    @NonNull
    private static String methodDescriptionWithoutTypeArguments(@NonNull String methodSignature) {
        while (true) {
            int p = methodSignature.indexOf('<');

            if (p < 0) {
                return methodSignature;
            }

            String firstPart = methodSignature.substring(0, p);
            int q = methodSignature.indexOf('>', p) + 1;

            if (methodSignature.charAt(q) == '.') { // in case there is an inner class
                methodSignature = firstPart + '$' + methodSignature.substring(q + 1);
            } else {
                methodSignature = firstPart + methodSignature.substring(q);
            }
        }
    }

    /**
     * Get class for type.
     *
     * @param type
     *            the type
     *
     * @return the class
     */
    @NonNull
    public static Class<?> getClassForType(@NonNull JavaType type) {
        if (type instanceof PrimitiveType) {
            return ((PrimitiveType) type).getType();
        }

        String className;

        if (type instanceof ArrayType) {
            className = type.getDescriptor().replace('/', '.');
        } else {
            className = type.getClassName();
        }

        return ClassLoad.loadClass(className);
    }
}
