/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;

import mockit.asm.classes.ClassReader;
import mockit.internal.state.CachedClassfiles;
import mockit.internal.state.TestRun;

/**
 * The Class ClassFile.
 */
public final class ClassFile {
    /** The class files. */
    private static final ClassValue<byte[]> CLASS_FILES = new ClassValue<>() {
        @Override
        protected byte[] computeValue(Class<?> type) {
            return readBytesFromClassFile(type);
        }
    };

    /**
     * Instantiates a new class file.
     */
    private ClassFile() {
    }

    /**
     * The Class NotFoundException.
     */
    public static final class NotFoundException extends RuntimeException {
        /** The serial version uid. */
        private static final long serialVersionUID = 1L;

        /**
         * Instantiates a new not found exception.
         *
         * @param classNameOrDesc
         *            the class name or desc
         */
        private NotFoundException(@NonNull String classNameOrDesc) {
            super("Unable to find class file for " + classNameOrDesc.replace('/', '.'));
        }
    }

    /**
     * Verify class file found.
     *
     * @param classFile
     *            the class file
     * @param classNameOrDesc
     *            the class name or desc
     */
    private static void verifyClassFileFound(@Nullable InputStream classFile, @NonNull String classNameOrDesc) {
        if (classFile == null) {
            throw new NotFoundException(classNameOrDesc);
        }
    }

    /**
     * Create class reader.
     *
     * @param cl
     *            the cl
     * @param internalClassName
     *            the internal class name
     *
     * @return the class reader
     */
    @Nullable
    public static ClassReader createClassReader(@NonNull ClassLoader cl, @NonNull String internalClassName) {
        String classFileName = internalClassName + ".class";
        InputStream classFile = cl.getResourceAsStream(classFileName);

        if (classFile != null) { // ignore the class if the ".class" file wasn't located
            try {
                byte[] bytecode = readClass(classFile);
                return new ClassReader(bytecode);
            } catch (IOException ignore) {
            }
        }

        return null;
    }

    /**
     * Reads the complete class resource and closes it, including when the read fails.
     *
     * @param stream
     *            the open class resource
     *
     * @return the class file bytes
     *
     * @throws IOException
     *             if reading or closing the resource fails
     */
    @NonNull
    private static byte[] readClass(@NonNull InputStream stream) throws IOException {
        try (stream) {
            return stream.readAllBytes();
        }
    }

    /**
     * Create reader or get from cache.
     *
     * @param aClass
     *            the a class
     *
     * @return the class reader
     */
    @NonNull
    public static ClassReader createReaderOrGetFromCache(@NonNull Class<?> aClass) {
        byte[] cachedClassfile = CachedClassfiles.getClassfile(aClass);

        if (cachedClassfile != null) {
            return new ClassReader(cachedClassfile);
        }

        return new ClassReader(CLASS_FILES.get(aClass));
    }

    /**
     * Create reader from last redefinition if any.
     *
     * @param aClass
     *            the a class
     *
     * @return the class reader
     */
    @NonNull
    public static ClassReader createReaderFromLastRedefinitionIfAny(@NonNull Class<?> aClass) {
        byte[] classfile = TestRun.mockFixture().getRedefinedClassfile(aClass);

        if (classfile == null) {
            classfile = CachedClassfiles.getClassfile(aClass);
        }

        if (classfile != null) {
            return new ClassReader(classfile);
        }

        return new ClassReader(CLASS_FILES.get(aClass));
    }

    /**
     * Get class file.
     *
     * @param internalClassName
     *            the internal class name
     *
     * @return the byte[]
     */
    @NonNull
    public static byte[] getClassFile(@NonNull String internalClassName) {
        byte[] classfileBytes = CachedClassfiles.getClassfile(internalClassName);

        if (classfileBytes == null) {
            classfileBytes = readBytesFromClassFile(internalClassName);
        }

        return classfileBytes;
    }

    /**
     * Get class file.
     *
     * @param loader
     *            the loader
     * @param internalClassName
     *            the internal class name
     *
     * @return the byte[]
     */
    @NonNull
    public static byte[] getClassFile(@Nullable ClassLoader loader, @NonNull String internalClassName) {
        byte[] classfileBytes = CachedClassfiles.getClassfile(loader, internalClassName);

        if (classfileBytes == null) {
            if (loader == null) {
                try {
                    return readBytesFromClassFile(Class.forName(internalClassName.replace('/', '.'), false, null));
                } catch (ClassNotFoundException e) {
                    throw new NotFoundException(internalClassName);
                }
            }
            return readResource(loader.getResourceAsStream(internalClassName + ".class"), internalClassName);
        }

        return classfileBytes;
    }

    /**
     * Get class file.
     *
     * @param aClass
     *            the a class
     *
     * @return the byte[]
     */
    @NonNull
    public static byte[] getClassFile(@NonNull Class<?> aClass) {
        byte[] classfileBytes = CachedClassfiles.getClassfile(aClass);

        if (classfileBytes == null) {
            classfileBytes = readBytesFromClassFile(aClass);
        }

        return classfileBytes;
    }

    /**
     * Read bytes from class file.
     *
     * @param classDesc
     *            the class desc
     *
     * @return the byte[]
     */
    @NonNull
    public static byte[] readBytesFromClassFile(@NonNull String classDesc) {
        if (classDesc.startsWith("java/") || classDesc.startsWith("javax/") || classDesc.startsWith("jakarta/")) {
            byte[] classfile = CachedClassfiles.getClassfile(classDesc);

            if (classfile != null) {
                return classfile;
            }
        }

        InputStream classFile = readClassFromClasspath(classDesc);

        try {
            return readClass(classFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read class file for " + classDesc.replace('/', '.'), e);
        }
    }

    /**
     * Read bytes from class file.
     *
     * @param aClass
     *            the a class
     *
     * @return the byte[]
     */
    @NonNull
    public static byte[] readBytesFromClassFile(@NonNull Class<?> aClass) {
        String classDesc = aClass.getName().replace('.', '/');
        return readResource(aClass.getResourceAsStream("/" + classDesc + ".class"), classDesc);
    }

    /**
     * Read resource.
     *
     * @param stream
     *            the stream
     * @param name
     *            the name
     *
     * @return the byte[]
     */
    private static byte[] readResource(InputStream stream, String name) {
        verifyClassFileFound(stream, name);
        try {
            return readClass(stream);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read class file for " + name, e);
        }
    }

    /**
     * Read class from classpath.
     *
     * @param classDesc
     *            the class desc
     *
     * @return the input stream
     */
    @NonNull
    @SuppressWarnings("IOResourceOpenedButNotSafelyClosed")
    private static InputStream readClassFromClasspath(@NonNull String classDesc) {
        String classFileName = classDesc + ".class";
        ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
        InputStream inputStream = null;

        if (contextClassLoader != null) {
            inputStream = contextClassLoader.getResourceAsStream(classFileName);
        }

        if (inputStream == null) {
            ClassLoader thisClassLoader = ClassFile.class.getClassLoader();

            if (thisClassLoader != contextClassLoader) {
                inputStream = thisClassLoader.getResourceAsStream(classFileName);

                if (inputStream == null) {
                    Class<?> testClass = TestRun.getCurrentTestClass();

                    if (testClass != null) {
                        inputStream = testClass.getClassLoader().getResourceAsStream(classFileName);
                    }
                }
            }
        }

        verifyClassFileFound(inputStream, classDesc);
        return inputStream;
    }
}
