/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.classGeneration;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.util.Utilities;

/**
 * The Class MockedTypeInfo.
 */
public final class MockedTypeInfo {
    /** The generic type map. */
    @NonNull
    public final GenericTypeReflection genericTypeMap;
    /** The implementation signature. */
    @NonNull
    public final String implementationSignature;

    /**
     * Instantiates a new mocked type info.
     *
     * @param mockedType
     *            the mocked type
     */
    public MockedTypeInfo(@NonNull Type mockedType) {
        Class<?> mockedClass = Utilities.getClassType(mockedType);
        genericTypeMap = new GenericTypeReflection(mockedClass, mockedType);

        String signature = getGenericClassSignature(mockedType);
        String classDesc = mockedClass.getName().replace('.', '/');
        implementationSignature = 'L' + classDesc + signature;
    }

    /**
     * Get generic class signature.
     *
     * @param mockedType
     *            the mocked type
     *
     * @return the string
     */
    @NonNull
    private static String getGenericClassSignature(@NonNull Type mockedType) {
        StringBuilder signature = new StringBuilder(100);

        if (mockedType instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) mockedType;
            Type[] typeArguments = parameterizedType.getActualTypeArguments();

            if (typeArguments.length > 0) {
                signature.append('<');

                for (Type typeArg : typeArguments) {
                    if (typeArg instanceof Class<?>) {
                        Class<?> classArg = (Class<?>) typeArg;
                        signature.append('L').append(classArg.getName().replace('.', '/')).append(';');
                    } else {
                        signature.append('*');
                    }
                }

                signature.append('>');
            }
        }

        signature.append(';');
        return signature.toString();
    }
}
