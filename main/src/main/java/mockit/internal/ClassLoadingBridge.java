/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.InvocationHandler;
import java.net.URL;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.locks.ReentrantLock;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

import mockit.internal.expectations.mocking.MockedBridge;
import mockit.internal.faking.FakeBridge;
import mockit.internal.faking.FakeMethodBridge;
import mockit.internal.util.ClassLoad;
import mockit.internal.util.StackTrace;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ClassLoadingBridge.
 */
public abstract class ClassLoadingBridge implements InvocationHandler {
    /** The empty args. */
    private static final Object[] EMPTY_ARGS = {};
    /** The lock. */
    private static final ReentrantLock LOCK = new ReentrantLock();
    /** The fields set. */
    private static boolean fieldsSet;
    /** The host jre class name. */
    public static String hostJREClassName;

    /** The id. */
    public final String id;

    /**
     * The instance is stored in a place directly accessible through the Java SE API, so that it can be recovered from
     * any class loader.
     *
     * @param id
     *            the id
     */
    protected ClassLoadingBridge(@NonNull String id) {
        this.id = id;
    }

    /**
     * Not to be mocked.
     *
     * @param instance
     *            the instance
     * @param classDesc
     *            the class desc
     *
     * @return true, if successful
     */
    protected static boolean notToBeMocked(@Nullable Object instance, @NonNull String classDesc) {
        return ((instance == null && "java/lang/System".equals(classDesc))
                || (instance != null && instanceOfClassThatParticipatesInClassLoading(instance.getClass())))
                && wasCalledDuringClassLoading();
    }

    /**
     * Instance of class that participates in class loading.
     *
     * @param aClass
     *            the a class
     *
     * @return true, if successful
     */
    public static boolean instanceOfClassThatParticipatesInClassLoading(@NonNull Class<?> aClass) {
        return aClass == File.class || aClass == URL.class || aClass == FileInputStream.class
                || aClass == Manifest.class || JarFile.class.isAssignableFrom(aClass)
                || JarEntry.class.isAssignableFrom(aClass) || Vector.class.isAssignableFrom(aClass)
                || Hashtable.class.isAssignableFrom(aClass);
    }

    /**
     * Was called during class loading.
     *
     * @return true, if successful
     */
    private static boolean wasCalledDuringClassLoading() {
        if (LOCK.isHeldByCurrentThread()) {
            return true;
        }

        LOCK.lock();

        try {
            StackTrace st = new StackTrace(new Throwable());
            int n = st.getDepth();

            for (int i = 3; i < n; i++) {
                StackTraceElement ste = st.getElement(i);

                if ("ClassLoader.java".equals(ste.getFileName())
                        && "loadClass getResource loadLibrary".contains(ste.getMethodName())) {
                    return true;
                }
            }

            return false;
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Extract arguments.
     *
     * @param startingIndex
     *            the starting index
     * @param args
     *            the args
     *
     * @return the object[]
     */
    @NonNull
    protected static Object[] extractArguments(@NonNegative int startingIndex, @NonNull Object[] args) {
        if (args.length > startingIndex) {
            Object[] targetMemberArgs = new Object[args.length - startingIndex];
            System.arraycopy(args, startingIndex, targetMemberArgs, 0, targetMemberArgs.length);
            return targetMemberArgs;
        }

        return EMPTY_ARGS;
    }

    /**
     * Gets the host class name.
     *
     * @return the host class name
     */
    @NonNull
    static synchronized String getHostClassName() {
        if (!fieldsSet) {
            setBridgeFields();
            fieldsSet = true;
        }

        return hostJREClassName;
    }

    /**
     * Set bridge fields.
     */
    private static void setBridgeFields() {
        Class<?> hostClass = ClassLoad.loadByInternalName(hostJREClassName);
        setBridgeField(hostClass, MockedBridge.MB);
        setBridgeField(hostClass, FakeBridge.MB);
        setBridgeField(hostClass, FakeMethodBridge.MB);
    }

    /**
     * Set bridge field.
     *
     * @param hostClass
     *            the host class
     * @param bridge
     *            the bridge
     */
    private static void setBridgeField(@NonNull Class<?> hostClass, @NonNull ClassLoadingBridge bridge) {
        try {
            hostClass.getDeclaredField(bridge.id).set(null, bridge);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot install " + bridge.id + " on " + hostClass.getName(), e);
        }
    }
}
