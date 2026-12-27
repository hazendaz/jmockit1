/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import mockit.internal.startup.Startup;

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

    /** The class loaders and classfiles. */
    @NonNull
    private final Map<ClassLoader, Map<String, byte[]>> classLoadersAndClassfiles;
    /** The class being cached. */
    @Nullable
    private Class<?> classBeingCached;

    /**
     * Instantiates a new cached classfiles.
     */
    private CachedClassfiles() {
        classLoadersAndClassfiles = new WeakHashMap<>(2);
    }

    @Nullable
    @Override
    public byte[] transform(@Nullable ClassLoader loader, String classDesc,
            @Nullable Class<?> classBeingRedefinedOrRetransformed, @Nullable ProtectionDomain protectionDomain,
            @NonNull byte[] classfileBuffer) {
        // can be null for Java 8 lambdas
        if (classDesc != null && classBeingRedefinedOrRetransformed != null
                && classBeingRedefinedOrRetransformed == classBeingCached) {
            addClassfile(loader, classDesc, classfileBuffer);
            classBeingCached = null;
        }

        return null;
    }

    /**
     * Add classfile.
     *
     * @param loader
     *            the loader
     * @param classDesc
     *            the class desc
     * @param classfile
     *            the classfile
     */
    private void addClassfile(@Nullable ClassLoader loader, @NonNull String classDesc, @NonNull byte[] classfile) {
        Map<String, byte[]> classfiles = getClassfiles(loader);
        classfiles.put(classDesc, classfile);
    }

    /**
     * Get classfiles.
     *
     * @param loader
     *            the loader
     *
     * @return the map
     */
    @NonNull
    private Map<String, byte[]> getClassfiles(@Nullable ClassLoader loader) {
        return classLoadersAndClassfiles.computeIfAbsent(loader, k -> new HashMap<>(100));
    }

    /**
     * Find classfile.
     *
     * @param aClass
     *            the a class
     *
     * @return the byte[]
     */
    @Nullable
    private byte[] findClassfile(@NonNull Class<?> aClass) {
        String className = aClass.getName();

        // Discards an invalid numerical suffix from a synthetic Java 8 class, if detected.
        int p = className.indexOf('/');
        if (p > 0) {
            className = className.substring(0, p);
        }

        Map<String, byte[]> classfiles = getClassfiles(aClass.getClassLoader());
        return classfiles.get(className.replace('.', '/'));
    }

    /**
     * Get classfile.
     *
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    @Nullable
    public static synchronized byte[] getClassfile(@NonNull String classDesc) {
        return INSTANCE.findClassfile(classDesc);
    }

    /**
     * Find classfile.
     *
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    @Nullable
    private byte[] findClassfile(@NonNull String classDesc) {
        byte[] classfile = null;

        for (Map<String, byte[]> classfiles : classLoadersAndClassfiles.values()) {
            classfile = classfiles.get(classDesc);

            if (classfile != null) {
                return classfile;
            }
        }

        Class<?> desiredClass = Startup.getClassIfLoaded(classDesc);

        if (desiredClass != null) {
            cacheClassfile(desiredClass);
            ClassLoader classLoader = desiredClass.getClassLoader();
            classfile = INSTANCE.findClassfile(classLoader, classDesc);
        }

        return classfile;
    }

    /**
     * Find classfile.
     *
     * @param loader
     *            the loader
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    @Nullable
    private synchronized byte[] findClassfile(@Nullable ClassLoader loader, @NonNull String classDesc) {
        Map<String, byte[]> classfiles = getClassfiles(loader);
        return classfiles.get(classDesc);
    }

    /**
     * Get classfile.
     *
     * @param aClass
     *            the a class
     *
     * @return the byte[]
     */
    @Nullable
    public static synchronized byte[] getClassfile(@NonNull Class<?> aClass) {
        byte[] cached = INSTANCE.findClassfile(aClass);
        if (cached != null) {
            return cached;
        }

        INSTANCE.cacheClassfile(aClass);
        return INSTANCE.findClassfile(aClass);
    }

    /**
     * Cache classfile.
     *
     * @param aClass
     *            the a class
     */
    private void cacheClassfile(@NonNull Class<?> aClass) {
        // Verification can trigger another cache lookup before transform receives the outer class.
        Class<?> previous = classBeingCached;
        classBeingCached = aClass;
        try {
            Startup.retransformClass(aClass);
        } finally {
            classBeingCached = previous;
        }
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
    @Nullable
    public static byte[] getClassfile(@Nullable ClassLoader loader, @NonNull String internalClassName) {
        return INSTANCE.findClassfile(loader, internalClassName);
    }

    /**
     * Add classfile.
     *
     * @param aClass
     *            the a class
     * @param classfile
     *            the classfile
     */
    public static void addClassfile(@NonNull Class<?> aClass, @NonNull byte[] classfile) {
        INSTANCE.addClassfile(aClass.getClassLoader(), aClass.getName().replace('.', '/'), classfile);
    }
}
