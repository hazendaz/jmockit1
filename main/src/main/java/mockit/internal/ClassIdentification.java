/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import static mockit.internal.util.Utilities.sameInstance;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Identifies a class by its loader and name rather than by the <code>Class</code> object, which isn't available during
 * initial class transformation.
 */
public final class ClassIdentification {
    /** The loader. */
    @Nullable
    public final ClassLoader loader;
    /** The name. */
    @NonNull
    public final String name;

    /**
     * Instantiates a new class identification.
     *
     * @param loader
     *            the loader
     * @param name
     *            the name
     */
    public ClassIdentification(@Nullable ClassLoader loader, @NonNull String name) {
        this.loader = loader;
        this.name = name;
    }

    /**
     * Gets the loaded class.
     *
     * @return the loaded class
     */
    @NonNull
    public Class<?> getLoadedClass() {
        try {
            return Class.forName(name, false, loader);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        ClassIdentification other = (ClassIdentification) o;
        return sameInstance(loader, other.loader) && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return loader == null ? name.hashCode() : 31 * loader.hashCode() + name.hashCode();
    }
}
