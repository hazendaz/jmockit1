/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static java.lang.reflect.Modifier.isFinal;
import static java.lang.reflect.Modifier.isStatic;

import static mockit.internal.util.Utilities.ensureThatMemberIsAccessible;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Type;

import mockit.internal.util.AutoBoxing;
import mockit.internal.util.Utilities;

/**
 * The Class FieldReflection.
 */
// The caller supplies the expected type of the reflective result through assignment.
@SuppressWarnings("TypeParameterUnusedInFormals")
public final class FieldReflection {
    /**
     * Instantiates a new field reflection.
     */
    private FieldReflection() {
    }

    /**
     * Get field value.
     *
     * @param <T>
     *            the t
     * @param field
     *            the field
     * @param targetObject
     *            the target object
     *
     * @return the t
     */
    @Nullable
    public static <T> T getFieldValue(@NonNull Field field, @Nullable Object targetObject) {
        ensureThatMemberIsAccessible(field);

        try {
            // noinspection unchecked
            return (T) field.get(receiver(field, targetObject));
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Get field.
     *
     * @param <T>
     *            the t
     * @param theClass
     *            the the class
     * @param fieldName
     *            the field name
     * @param targetObject
     *            the target object
     *
     * @return the t
     */
    @Nullable
    public static <T> T getField(@NonNull Class<?> theClass, @NonNull String fieldName, @Nullable Object targetObject) {
        Field field = getDeclaredField(theClass, fieldName, targetObject != null);
        return getFieldValue(field, targetObject);
    }

    /**
     * Get field.
     *
     * @param <T>
     *            the t
     * @param theClass
     *            the the class
     * @param fieldType
     *            the field type
     * @param targetObject
     *            the target object
     *
     * @return the t
     */
    @Nullable
    public static <T> T getField(@NonNull Class<?> theClass, @NonNull Class<T> fieldType,
            @Nullable Object targetObject) {
        Field field = getDeclaredField(theClass, fieldType, targetObject != null, false);
        return getFieldValue(field, targetObject);
    }

    /**
     * Set field.
     *
     * @param theClass
     *            the the class
     * @param targetObject
     *            the target object
     * @param fieldName
     *            the field name
     * @param fieldValue
     *            the field value
     */
    public static void setField(@NonNull Class<?> theClass, @Nullable Object targetObject, @Nullable String fieldName,
            @Nullable Object fieldValue) {
        boolean instanceField = targetObject != null;
        Field field;

        if (fieldName != null) {
            field = getDeclaredField(theClass, fieldName, instanceField);
        } else if (fieldValue != null) {
            field = getDeclaredField(theClass, fieldValue.getClass(), instanceField, true);
        } else {
            throw new IllegalArgumentException("Missing field value when setting field by type");
        }

        setFieldValue(field, targetObject, fieldValue);
    }

    /**
     * Get declared field.
     *
     * @param theClass
     *            the the class
     * @param fieldName
     *            the field name
     * @param instanceField
     *            the instance field
     *
     * @return the field
     */
    @NonNull
    public static Field getDeclaredField(@NonNull Class<?> theClass, @NonNull String fieldName, boolean instanceField) {
        try {
            return theClass.getDeclaredField(fieldName);
        } catch (NoSuchFieldException ignore) {
            Class<?> superClass = theClass.getSuperclass();

            if (superClass != null && superClass != Object.class) {
                // noinspection TailRecursion
                return getDeclaredField(superClass, fieldName, instanceField);
            }

            String kind = instanceField ? "instance" : "static";
            throw new IllegalArgumentException(
                    "No " + kind + " field of name \"" + fieldName + "\" found in " + theClass);
        }
    }

    /**
     * Get declared field.
     *
     * @param theClass
     *            the the class
     * @param desiredType
     *            the desired type
     * @param instanceField
     *            the instance field
     * @param forAssignment
     *            the for assignment
     *
     * @return the field
     */
    @NonNull
    private static Field getDeclaredField(@NonNull Class<?> theClass, @NonNull Type desiredType, boolean instanceField,
            boolean forAssignment) {
        Field found = getDeclaredFieldInSingleClass(theClass, desiredType, instanceField, forAssignment);

        if (found == null) {
            Class<?> superClass = theClass.getSuperclass();

            if (superClass != null && superClass != Object.class) {
                // noinspection TailRecursion
                return getDeclaredField(superClass, desiredType, instanceField, forAssignment);
            }

            StringBuilder errorMsg = new StringBuilder(instanceField ? "Instance" : "Static");
            String typeName = getTypeName(desiredType);
            errorMsg.append(" field of type ").append(typeName).append(" not found in ").append(theClass);
            throw new IllegalArgumentException(errorMsg.toString());
        }

        return found;
    }

    /**
     * Get declared field in single class.
     *
     * @param theClass
     *            the the class
     * @param desiredType
     *            the desired type
     * @param instanceField
     *            the instance field
     * @param forAssignment
     *            the for assignment
     *
     * @return the field
     */
    @Nullable
    private static Field getDeclaredFieldInSingleClass(@NonNull Class<?> theClass, @NonNull Type desiredType,
            boolean instanceField, boolean forAssignment) {
        Field found = null;

        for (Field field : theClass.getDeclaredFields()) {
            if (!field.isSynthetic()) {
                Type fieldType = field.getGenericType();

                if (instanceField != isStatic(field.getModifiers())
                        && isCompatibleFieldType(fieldType, desiredType, forAssignment)) {
                    if (found != null) {
                        String message = errorMessageForMoreThanOneFieldFound(desiredType, instanceField, forAssignment,
                                found, field);
                        throw new IllegalArgumentException(message);
                    }

                    found = field;
                }
            }
        }

        return found;
    }

    /**
     * Is compatible field type.
     *
     * @param fieldType
     *            the field type
     * @param desiredType
     *            the desired type
     * @param forAssignment
     *            the for assignment
     *
     * @return true, if successful
     */
    private static boolean isCompatibleFieldType(@NonNull Type fieldType, @NonNull Type desiredType,
            boolean forAssignment) {
        Class<?> fieldClass = Utilities.getClassType(fieldType);
        Class<?> desiredClass = Utilities.getClassType(desiredType);

        if (ParameterReflection.isSameTypeIgnoringAutoBoxing(desiredClass, fieldClass)) {
            return true;
        }

        if (forAssignment) {
            return fieldClass.isAssignableFrom(desiredClass);
        }

        return desiredClass.isAssignableFrom(fieldClass) || fieldClass.isAssignableFrom(desiredClass);
    }

    /**
     * Error message for more than one field found.
     *
     * @param desiredFieldType
     *            the desired field type
     * @param instanceField
     *            the instance field
     * @param forAssignment
     *            the for assignment
     * @param firstField
     *            the first field
     * @param secondField
     *            the second field
     *
     * @return the string
     */
    private static String errorMessageForMoreThanOneFieldFound(@NonNull Type desiredFieldType, boolean instanceField,
            boolean forAssignment, @NonNull Field firstField, @NonNull Field secondField) {
        return "More than one " + (instanceField ? "instance" : "static") + " field " + (forAssignment ? "to" : "from")
                + " which a value of type " + getTypeName(desiredFieldType)
                + (forAssignment ? " can be assigned" : " can be read") + " exists in "
                + secondField.getDeclaringClass() + ": " + firstField.getName() + ", " + secondField.getName();
    }

    /**
     * Get type name.
     *
     * @param type
     *            the type
     *
     * @return the string
     */
    @NonNull
    private static String getTypeName(@NonNull Type type) {
        Class<?> classType = Utilities.getClassType(type);
        Class<?> primitiveType = AutoBoxing.getPrimitiveType(classType);

        if (primitiveType != null) {
            return primitiveType + " or " + classType.getSimpleName();
        }

        String name = classType.getName();
        return name.startsWith("java.lang.") ? name.substring(10) : name;
    }

    /**
     * Receiver.
     *
     * @param field
     *            the field
     * @param target
     *            the target
     *
     * @return the object
     */
    @Nullable
    private static Object receiver(Field field, @Nullable Object target) {
        if (target == null || isStatic(field.getModifiers()) || field.getDeclaringClass().isInstance(target)) {
            return target;
        }

        // An inner class can omit its enclosing reference entirely if it never uses it.
        Class<?> type = target.getClass();
        Object current = target;
        while (type != null && current != null) {
            Field enclosing = enclosingReference(type);
            if (enclosing == null) {
                type = type.getSuperclass();
                continue;
            }
            current = getFieldValue(enclosing, current);
            if (field.getDeclaringClass().isInstance(current)) {
                return current;
            }
            type = enclosing.getType();
        }
        throw new IllegalArgumentException("No enclosing instance of " + field.getDeclaringClass().getName()
                + " for field " + field.getName() + " on " + target.getClass().getName());
    }

    /**
     * Enclosing reference.
     *
     * @param type
     *            the type
     *
     * @return the field
     */
    @Nullable
    private static Field enclosingReference(Class<?> type) {
        Class<?> outer = type.getEnclosingClass();
        if (outer != null && !isStatic(type.getModifiers())) {
            for (Field candidate : type.getDeclaredFields()) {
                if (candidate.isSynthetic() && !isStatic(candidate.getModifiers()) && candidate.getType() == outer
                        && candidate.getName().startsWith("this$")) {
                    return candidate;
                }
            }
        }
        return null;
    }

    /**
     * Set field value.
     *
     * @param field
     *            the field
     * @param targetObject
     *            the target object
     * @param value
     *            the value
     */
    public static void setFieldValue(@NonNull Field field, @Nullable Object targetObject, @Nullable Object value) {
        ensureThatMemberIsAccessible(field);

        try {
            field.set(receiver(field, targetObject), value);
        } catch (IllegalAccessException e) {
            if (isFinal(field.getModifiers()) && !isStatic(field.getModifiers())) {
                throw new IllegalStateException(
                        "Cannot write final field " + field + ". Supply its value through the constructor instead.", e);
            }
            throw new RuntimeException(e);
        }
    }
}
