/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class LenientEqualityMatcher.
 */
public final class LenientEqualityMatcher extends EqualityMatcher {
    /** The instance map. */
    @NonNull
    private final Map<Object, Object> instanceMap;

    /**
     * Instantiates a new lenient equality matcher.
     *
     * @param equalArg
     *            the equal arg
     * @param instanceMap
     *            the instance map
     */
    public LenientEqualityMatcher(@Nullable Object equalArg, @NonNull Map<Object, Object> instanceMap) {
        super(equalArg);
        this.instanceMap = instanceMap;
    }

    @Override
    public boolean matches(@Nullable Object argValue) {
        if (argValue == null) {
            return object == null;
        }
        if (object == null) {
            return false;
        }
        if (sameInstance(argValue, object) || sameInstance(instanceMap.get(argValue), object)) {
            return true;
        }

        return areEqualWhenNonNull(argValue, object);
    }
}
