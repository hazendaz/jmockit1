/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import mockit.internal.state.TestRun;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ClassLoad.
 */
public final class ClassLoad {
    /** The object. */
    public static final String OBJECT = "java/lang/Object";

    /** The this cl. */
    private static final ClassLoader THIS_CL = ClassLoad.class.getClassLoader();
    /** The loaded classes. */
    private static final Map<Class<?>, Boolean> LOADED_CLASSES = new WeakHashMap<>();
    /** The super classes. */
    private static final Map<String, String> SUPER_CLASSES = new ConcurrentHashMap<>();

    /**
     * Instantiates a new class load.
     */
    private ClassLoad() {
    }

    /**
     * Register loaded class.
     *
     * @param aClass
     *            the a class
     */
    public static synchronized void registerLoadedClass(@NonNull Class<?> aClass) {
        LOADED_CLASSES.put(aClass, Boolean.TRUE);
    }

    /**
     * Registered class.
     *
     * @param name
     *            the name
     *
     * @return the class
     */
    private static synchronized Class<?> registeredClass(String name) {
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        Class<?> match = null;
        boolean ambiguous = false;
        for (Class<?> type : LOADED_CLASSES.keySet()) {
            if (name.equals(type.getName())) {
                if (sameInstance(type.getClassLoader(), context)) {
                    return type;
                }
                ambiguous |= match != null;
                match = type;
            }
        }
        return ambiguous ? null : match;
    }

    /**
     * Load by internal name.
     *
     * @param <T>
     *            the t
     * @param internalClassName
     *            the internal class name
     *
     * @return the class
     */
    @NonNull
    public static <T> Class<T> loadByInternalName(@NonNull String internalClassName) {
        return loadClass(internalClassName.replace('/', '.'));
    }

    /**
     * Load class.
     *
     * @param <T>
     *            the t
     * @param className
     *            the class name
     *
     * @return the class
     */
    @NonNull
    public static <T> Class<T> loadClass(@NonNull String className) {
        @Nullable
        Class<?> loadedClass = registeredClass(className);

        if (loadedClass == null) {
            try {
                loadedClass = loadClassFromAClassLoader(className);
            } catch (LinkageError e) {
                e.printStackTrace();
                throw e;
            }
        }

        // noinspection unchecked
        return (Class<T>) loadedClass;
    }

    /**
     * Load class from a class loader.
     *
     * @param className
     *            the class name
     *
     * @return the class
     */
    @NonNull
    private static Class<?> loadClassFromAClassLoader(@NonNull String className) {
        Class<?> loadedClass = loadClass(null, className);

        if (loadedClass == null) {
            if (className.startsWith("mockit.")) {
                loadedClass = loadClass(THIS_CL, className);
            }

            if (loadedClass == null) {
                Class<?> testClass = TestRun.getCurrentTestClass();
                loadedClass = testClass == null ? null : loadClass(testClass.getClassLoader(), className);

                if (loadedClass == null) {
                    ClassLoader contextCL = Thread.currentThread().getContextClassLoader();
                    loadedClass = loadClass(contextCL, className);

                    if (loadedClass == null) {
                        throw new IllegalArgumentException("No class with name \"" + className + "\" found");
                    }
                }
            }
        }

        return loadedClass;
    }

    /**
     * Load class at startup.
     *
     * @param <T>
     *            the t
     * @param className
     *            the class name
     *
     * @return the class
     */
    @NonNull
    public static <T> Class<T> loadClassAtStartup(@NonNull String className) {
        ClassLoader contextCL = Thread.currentThread().getContextClassLoader();
        Class<?> loadedClass;

        try {
            loadedClass = loadClass(contextCL, className);

            if (loadedClass == null) {
                loadedClass = loadClass(THIS_CL, className);

                if (loadedClass == null) {
                    throw new IllegalArgumentException("No class with name \"" + className + "\" found");
                }
            }
        } catch (LinkageError e) {
            e.printStackTrace();
            throw e;
        }

        // noinspection unchecked
        return (Class<T>) loadedClass;
    }

    /**
     * Load class.
     *
     * @param loader
     *            the loader
     * @param className
     *            the class name
     *
     * @return the class
     */
    @Nullable
    public static Class<?> loadClass(@Nullable ClassLoader loader, @NonNull String className) {
        try {
            return Class.forName(className, false, loader);
        } catch (ClassNotFoundException ignore) {
            return null;
        }
    }

    /**
     * Load from loader.
     *
     * @param <T>
     *            the t
     * @param loader
     *            the loader
     * @param className
     *            the class name
     *
     * @return the class
     */
    @NonNull
    public static <T> Class<T> loadFromLoader(@Nullable ClassLoader loader, @NonNull String className) {
        try {
            // noinspection unchecked
            return (Class<T>) Class.forName(className, false, loader);
        } catch (ClassNotFoundException ignore) {
            throw new IllegalArgumentException("No class with name \"" + className + "\" found");
        }
    }

    /**
     * Search type in classpath.
     *
     * @param <T>
     *            the t
     * @param typeName
     *            the type name
     *
     * @return the class
     */
    @Nullable
    public static <T> Class<? extends T> searchTypeInClasspath(@NonNull String typeName) {
        return searchTypeInClasspath(typeName, false);
    }

    /**
     * Search type in classpath.
     *
     * @param <T>
     *            the t
     * @param typeName
     *            the type name
     * @param initializeType
     *            the initialize type
     *
     * @return the class
     */
    @Nullable
    public static <T> Class<? extends T> searchTypeInClasspath(@NonNull String typeName, boolean initializeType) {
        // noinspection OverlyBroadCatchBlock
        try {
            // noinspection unchecked
            return (Class<? extends T>) Class.forName(typeName, initializeType, THIS_CL);
        } catch (Throwable ignore) {
            return null;
        }
    }

    /**
     * Add super class.
     *
     * @param classInternalName
     *            the class internal name
     * @param superClassInternalName
     *            the super class internal name
     */
    public static void addSuperClass(@NonNull String classInternalName, @NonNull String superClassInternalName) {
        SUPER_CLASSES.put(classInternalName.intern(), superClassInternalName.intern());
    }

    /**
     * Get super class.
     *
     * @param classInternalName
     *            the class internal name
     *
     * @return the string
     */
    @NonNull
    public static String getSuperClass(@NonNull String classInternalName) {
        String classDesc = classInternalName.intern();
        String superName = SUPER_CLASSES.computeIfAbsent(classDesc, key -> {
            Class<?> theClass = loadByInternalName(key);
            Class<?> superClass = theClass.getSuperclass();
            return superClass != null ? superClass.getName().replace('.', '/').intern() : null;
        });
        return superName == null ? OBJECT : superName;
    }

    /**
     * Which is super class.
     *
     * @param internalClassName1
     *            the internal class name1
     * @param internalClassName2
     *            the internal class name2
     *
     * @return the string
     */
    @Nullable
    public static String whichIsSuperClass(@NonNull String internalClassName1, @NonNull String internalClassName2) {
        String class1 = actualSuperClass(internalClassName1, internalClassName2);

        if (class1 != null) {
            return class1;
        }

        return actualSuperClass(internalClassName2, internalClassName1);
    }

    /**
     * Actual super class.
     *
     * @param candidateSuperClass
     *            the candidate super class
     * @param candidateSubclass
     *            the candidate subclass
     *
     * @return the string
     */
    @Nullable
    private static String actualSuperClass(@NonNull String candidateSuperClass, @NonNull String candidateSubclass) {
        String subclass = candidateSubclass;

        while (true) {
            String superClass = getSuperClass(subclass);

            if (superClass.equals(OBJECT)) {
                return null;
            }

            if (superClass.equals(candidateSuperClass)) {
                return candidateSuperClass;
            }

            subclass = superClass;
        }
    }

    /**
     * Is class loader with no direct access.
     *
     * @param classLoader
     *            the class loader
     *
     * @return true, if successful
     */
    public static boolean isClassLoaderWithNoDirectAccess(@Nullable ClassLoader classLoader) {
        return classLoader == null
                || (!sameInstance(classLoader, THIS_CL) && !sameInstance(classLoader.getParent(), THIS_CL));
    }

    /**
     * Get class loader with access.
     *
     * @param classToBeAccessed
     *            the class to be accessed
     *
     * @return the class loader
     */
    public static ClassLoader getClassLoaderWithAccess(@NonNull Class<?> classToBeAccessed) {
        ClassLoader cl = classToBeAccessed.getClassLoader();
        return isClassLoaderWithNoDirectAccess(cl) ? THIS_CL : cl;
    }
}
