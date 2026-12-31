/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import java.lang.reflect.Type;

import mockit.internal.expectations.MockingFilters;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class TypeRedefinition.
 */
class TypeRedefinition extends BaseTypeRedefinition {
    /**
     * Instantiates a new type redefinition.
     *
     * @param typeMetadata
     *            the type metadata
     */
    TypeRedefinition(@NonNull MockedType typeMetadata) {
        super(typeMetadata);
    }

    /**
     * Redefine type.
     *
     * @return the instance factory
     */
    @Nullable
    final InstanceFactory redefineType() {
        // noinspection ConstantConditions
        Class<?> classToMock = typeMetadata.getClassType();

        if (MockingFilters.isSubclassOfUnmockable(classToMock)) {
            String mockSource = typeMetadata.field == null ? "mock parameter" : "mock field";
            throw new IllegalArgumentException(
                    classToMock + " is not mockable (" + mockSource + " \"" + typeMetadata.getName() + "\")");
        }

        Type declaredType = typeMetadata.getDeclaredType();
        return redefineType(declaredType);
    }
}
