/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.TypeVariable;

import mockit.internal.state.TestRun;

/**
 * The Class FieldTypeRedefinition.
 */
final class FieldTypeRedefinition extends TypeRedefinition {
    /** The use partial mocking. */
    private boolean usePartialMocking;

    /**
     * Instantiates a new field type redefinition.
     *
     * @param typeMetadata
     *            the type metadata
     */
    FieldTypeRedefinition(@NonNull MockedType typeMetadata) {
        super(typeMetadata);
    }

    /**
     * Redefine type for tested field.
     *
     * @return true, if successful
     */
    boolean redefineTypeForTestedField() {
        usePartialMocking = true;
        return redefineTypeForFieldNotSet();
    }

    @Override
    void configureClassModifier(@NonNull MockedClassModifier modifier) {
        if (usePartialMocking) {
            modifier.useDynamicMocking();
        }
    }

    /**
     * Redefine type for final field.
     *
     * @return true, if successful
     */
    @SuppressWarnings("ConstantConditions")
    boolean redefineTypeForFinalField() {
        if (targetClass == TypeVariable.class || (!typeMetadata.injectable && targetClass.isInterface())) {
            String mockFieldName = typeMetadata.getName();
            throw new IllegalArgumentException("Final mock field \"" + mockFieldName + "\" must be of a class type");
        }

        return redefineTypeForFieldNotSet();
    }

    /**
     * Redefine type for field not set.
     *
     * @return true, if successful
     */
    private boolean redefineTypeForFieldNotSet() {
        boolean redefined = redefineMethodsAndConstructorsInTargetType();

        if (redefined) {
            TestRun.mockFixture().registerMockedClass(targetClass);
        }

        return redefined;
    }
}
