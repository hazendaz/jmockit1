/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import static mockit.internal.util.Utilities.sameInstance;

import java.lang.instrument.ClassFileTransformer;
import java.lang.ref.WeakReference;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.internal.startup.Startup;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Holds a map of internal class names to the corresponding class files (bytecode arrays), for the classes that have
 * already been loaded during the test run. These classfiles are not necessarily the same as those stored in the
 * corresponding ".class" files available from the runtime classpath. If any third-party {@link ClassFileTransformer}s
 * are active, those original classfiles may have been modified before being loaded by the JVM. JMockit installs a
 * <code>ClassFileTransformer</code> of its own which saves all potentially modified classfiles here.
 * <p>
 * This bytecode cache allows classes to be mocked and un-mocked correctly, even in the presence of other bytecode
 * modification agents such as the AspectJ load-time weaver.
 */
public final class CachedClassfiles implements ClassFileTransformer {
    /** The instance. */
    @NonNull
    public static final CachedClassfiles INSTANCE = new CachedClassfiles();

    /**
     * The Class LoaderCache.
     */
    private static final class LoaderCache extends WeakReference<ClassLoader> {
        /** The definitions. */
        final Map<String, byte[]> definitions = new HashMap<>();

        /**
         * Instantiates a new loader cache.
         *
         * @param loader
         *            the loader
         */
        LoaderCache(ClassLoader loader) {
            super(loader);
        }
    }

    /** The loaders. */
    private final List<LoaderCache> loaders = new ArrayList<>();
    /** The bootstrap. */
    private final Map<String, byte[]> bootstrap = new HashMap<>();
    /** The class being cached. */
    private static final ThreadLocal<Class<?>> CLASS_BEING_CACHED = new ThreadLocal<>();

    /**
     * Instantiates a new cached classfiles.
     */
    private CachedClassfiles() {
    }

    @Override
    public byte @Nullable [] transform(@Nullable ClassLoader loader, String classDesc, @Nullable Class<?> type,
            @Nullable ProtectionDomain protectionDomain, byte @NonNull [] classfileBuffer) {
        if (classDesc != null && type != null && type == CLASS_BEING_CACHED.get()) {
            addClassfile(loader, classDesc, classfileBuffer);
            CLASS_BEING_CACHED.remove();
        }
        return null;
    }

    // Only called under the cache monitor. Loader identity must not depend on user-defined equals/hashCode.
    /**
     * Definitions.
     *
     * @param loader
     *            the loader
     * @param create
     *            the create
     *
     * @return the map
     */
    private Map<String, byte[]> definitions(ClassLoader loader, boolean create) {
        if (loader == null) {
            return bootstrap;
        }
        Map<String, byte[]> found = null;
        for (int i = loaders.size() - 1; i >= 0; i--) {
            LoaderCache cache = loaders.get(i);
            ClassLoader owner = cache.get();
            if (owner == null) {
                loaders.remove(i);
            } else if (sameInstance(owner, loader)) {
                found = cache.definitions;
            }
        }
        if (found != null) {
            return found;
        }
        if (!create) {
            return Map.of();
        }
        LoaderCache cache = new LoaderCache(loader);
        loaders.add(cache);
        return cache.definitions;
    }

    /**
     * Add classfile.
     *
     * @param loader
     *            the loader
     * @param name
     *            the name
     * @param bytes
     *            the bytes
     */
    private synchronized void addClassfile(ClassLoader loader, String name, byte[] bytes) {
        definitions(loader, true).put(name, bytes);
    }

    /**
     * Get classfile.
     *
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    public static byte @Nullable [] getClassfile(@NonNull String classDesc) {
        byte[] cached = getClassfile(Thread.currentThread().getContextClassLoader(), classDesc);
        if (cached != null) {
            return cached;
        }
        Class<?> type = Startup.getClassIfLoaded(classDesc);
        return type == null ? null : getClassfile(type);
    }

    /**
     * Get classfile.
     *
     * @param type
     *            the type
     *
     * @return the byte[]
     */
    public static byte @Nullable [] getClassfile(@NonNull Class<?> type) {
        ClassLoader loader = type.getClassLoader();
        String name = type.getName().replace('.', '/');
        byte[] cached = getClassfile(loader, name);
        if (cached != null) {
            return cached;
        }

        // Retransformation calls back synchronously and can itself trigger a nested lookup.
        Class<?> previous = CLASS_BEING_CACHED.get();
        if (previous == type) {
            return null;
        }
        CLASS_BEING_CACHED.set(type);
        try {
            if (!Startup.retransformClass(type)) {
                return null;
            }
        } finally {
            if (previous == null) {
                CLASS_BEING_CACHED.remove();
            } else {
                CLASS_BEING_CACHED.set(previous);
            }
        }
        return getClassfile(loader, name);
    }

    /**
     * Get classfile.
     *
     * @param loader
     *            the loader
     * @param internalClassName
     *            the internal class name
     *
     * @return the byte[]
     */
    public static byte @Nullable [] getClassfile(@Nullable ClassLoader loader, @NonNull String internalClassName) {
        synchronized (INSTANCE) {
            return INSTANCE.definitions(loader, false).get(internalClassName);
        }
    }

    /**
     * Add classfile.
     *
     * @param type
     *            the type
     * @param classfile
     *            the classfile
     */
    public static void addClassfile(@NonNull Class<?> type, byte @NonNull [] classfile) {
        INSTANCE.addClassfile(type.getClassLoader(), type.getName().replace('.', '/'), classfile);
    }
}
