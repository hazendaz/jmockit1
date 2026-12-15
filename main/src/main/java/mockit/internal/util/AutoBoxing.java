/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The Class AutoBoxing.
 */
public final class AutoBoxing {
    /** The primitive to wrapper. */
    private static final Map<Class<?>, Class<?>> PRIMITIVE_TO_WRAPPER = new HashMap<>();
    /** The wrapper to primitive. */
    private static final Map<Class<?>, Class<?>> WRAPPER_TO_PRIMITIVE = new HashMap<>();

    static {
        WRAPPER_TO_PRIMITIVE.put(Boolean.class, boolean.class);
        WRAPPER_TO_PRIMITIVE.put(Character.class, char.class);
        WRAPPER_TO_PRIMITIVE.put(Byte.class, byte.class);
        WRAPPER_TO_PRIMITIVE.put(Short.class, short.class);
        WRAPPER_TO_PRIMITIVE.put(Integer.class, int.class);
        WRAPPER_TO_PRIMITIVE.put(Float.class, float.class);
        WRAPPER_TO_PRIMITIVE.put(Long.class, long.class);
        WRAPPER_TO_PRIMITIVE.put(Double.class, double.class);

        PRIMITIVE_TO_WRAPPER.put(boolean.class, Boolean.class);
        PRIMITIVE_TO_WRAPPER.put(char.class, Character.class);
        PRIMITIVE_TO_WRAPPER.put(byte.class, Byte.class);
        PRIMITIVE_TO_WRAPPER.put(short.class, Short.class);
        PRIMITIVE_TO_WRAPPER.put(int.class, Integer.class);
        PRIMITIVE_TO_WRAPPER.put(float.class, Float.class);
        PRIMITIVE_TO_WRAPPER.put(long.class, Long.class);
        PRIMITIVE_TO_WRAPPER.put(double.class, Double.class);
    }

    /**
     * Instantiates a new auto boxing.
     */
    private AutoBoxing() {
    }

    /**
     * Is wrapper of primitive type.
     *
     * @param type
     *            the type
     *
     * @return true, if successful
     */
    public static boolean isWrapperOfPrimitiveType(@NonNull Class<?> type) {
        return WRAPPER_TO_PRIMITIVE.containsKey(type);
    }

    /**
     * Get primitive type.
     *
     * @param wrapperType
     *            the wrapper type
     *
     * @return the class
     */
    @Nullable
    public static Class<?> getPrimitiveType(@NonNull Class<?> wrapperType) {
        return WRAPPER_TO_PRIMITIVE.get(wrapperType);
    }

    /**
     * Get wrapper type.
     *
     * @param primitiveType
     *            the primitive type
     *
     * @return the class
     */
    @Nullable
    public static Class<?> getWrapperType(@NonNull Class<?> primitiveType) {
        return PRIMITIVE_TO_WRAPPER.get(primitiveType);
    }
}
