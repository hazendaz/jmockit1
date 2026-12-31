/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static java.lang.reflect.Modifier.isFinal;

import static mockit.internal.reflection.FieldReflection.getFieldValue;
import static mockit.internal.reflection.FieldReflection.setFieldValue;
import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Field;

import mockit.Tested;
import mockit.internal.util.TypeConversion;

/**
 * The Class TestedField.
 */
final class TestedField extends TestedObject {
    /** The tested field. */
    @NonNull
    private final Field testedField;
    /** The early instance. */
    @Nullable
    private Object earlyInstance;

    /**
     * Instantiates a new tested field.
     *
     * @param injectionState
     *            the injection state
     * @param field
     *            the field
     * @param metadata
     *            the metadata
     */
    TestedField(@NonNull InjectionState injectionState, @NonNull Field field, @NonNull Tested metadata) {
        super(injectionState, metadata, field.getDeclaringClass(), field.getName(), field.getGenericType(),
                field.getType());
        testedField = field;
    }

    /**
     * Is from base class.
     *
     * @param testClass
     *            the test class
     *
     * @return true, if successful
     */
    boolean isFromBaseClass(@NonNull Class<?> testClass) {
        return testedField.getDeclaringClass() != testClass;
    }

    @Override
    boolean alreadyInstantiated(@NonNull Object testClassInstance) {
        return isAvailableDuringSetup() && getFieldValue(testedField, testClassInstance) != null;
    }

    @Nullable
    @Override
    Object getExistingTestedInstanceIfApplicable(@NonNull Object testClassInstance) {
        Object testedObject = null;

        if (!createAutomatically) {
            Class<?> targetClass = testedField.getType();
            testedObject = getFieldValue(testedField, testClassInstance);

            if (testedObject == null || isNonInstantiableType(targetClass, testedObject)) {
                String providedValue = metadata.value();

                if (!providedValue.isEmpty()) {
                    testedObject = TypeConversion.convertFromString(targetClass, providedValue);
                }

                createAutomatically = testedObject == null && !isFinal(testedField.getModifiers());
            }
        }

        return testedObject;
    }

    @Override
    void setInstance(@NonNull Object testClassInstance, @Nullable Object testedInstance) {
        // A previously registered dependency must not overwrite a user-owned final field.
        if (isFinal(testedField.getModifiers())) {
            return;
        }
        if (isAvailableDuringSetup() && !metadata.global()) {
            if (testedInstance == null && !sameInstance(getFieldValue(testedField, testClassInstance), earlyInstance)) {
                // User teardown replaced the object. Only release the reference we assigned.
                earlyInstance = null;
                createAutomatically = false;
                return;
            }
            earlyInstance = testedInstance;
        }
        setFieldValue(testedField, testClassInstance, testedInstance);
    }
}
