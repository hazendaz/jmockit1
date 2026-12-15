/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * The Class MultiValuedProvider.
 */
final class MultiValuedProvider extends InjectionProvider {
    /** The individual providers. */
    @NonNull
    private final List<InjectionProvider> individualProviders;

    /**
     * Instantiates a new multi valued provider.
     *
     * @param elementType
     *            the element type
     */
    MultiValuedProvider(@NonNull Type elementType) {
        super(elementType, "");
        individualProviders = new ArrayList<>();
    }

    /**
     * Add injectable.
     *
     * @param provider
     *            the provider
     */
    void addInjectable(@NonNull InjectionProvider provider) {
        individualProviders.add(provider);
    }

    @NonNull
    @Override
    public Class<?> getClassOfDeclaredType() {
        return getClassType(declaredType);
    }

    @NonNull
    @Override
    public Object getValue(@Nullable Object owner) {
        List<Object> values = new ArrayList<>(individualProviders.size());

        for (InjectionProvider provider : individualProviders) {
            Object value = provider.getValue(owner);
            values.add(value);
        }

        return values;
    }
}
