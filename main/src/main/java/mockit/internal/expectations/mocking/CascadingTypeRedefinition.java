/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Type;

/**
 * The Class CascadingTypeRedefinition.
 */
public final class CascadingTypeRedefinition extends BaseTypeRedefinition {
    /** The mocked type. */
    @NonNull
    private final Type mockedType;

    /**
     * Instantiates a new cascading type redefinition.
     *
     * @param cascadingMethodName
     *            the cascading method name
     * @param mockedType
     *            the mocked type
     */
    public CascadingTypeRedefinition(@NonNull String cascadingMethodName, @NonNull Type mockedType) {
        super(new MockedType(cascadingMethodName, mockedType));
        this.mockedType = mockedType;
    }

    /**
     * Redefine type.
     *
     * @return the instance factory
     */
    @Nullable
    public InstanceFactory redefineType() {
        return redefineType(mockedType);
    }
}
