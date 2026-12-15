/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.util.StackTrace;

import org.objenesis.ObjenesisHelper;

/**
 * Factory for the creation of new mocked instances, and for obtaining/clearing the last instance created. There are
 * separate subclasses dedicated to mocked interfaces and mocked classes.
 */
public abstract class InstanceFactory {

    /** The concrete class. */
    @NonNull
    private final Class<?> concreteClass;
    /** The last instance. */
    @Nullable
    Object lastInstance;

    /**
     * Instantiates a new instance factory.
     *
     * @param concreteClass
     *            the concrete class
     */
    InstanceFactory(@NonNull Class<?> concreteClass) {
        this.concreteClass = concreteClass;
    }

    /**
     * New uninitialized concrete class instance.
     *
     * @param <T>
     *            the t
     *
     * @return the t
     */
    @NonNull
    @SuppressWarnings("unchecked")
    final <T> T newUninitializedConcreteClassInstance() {
        try {
            return (T) ObjenesisHelper.newInstance(concreteClass);
        } catch (Exception e) {
            StackTrace.filterStackTrace(e);
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * Create.
     *
     * @return the object
     */
    @NonNull
    public abstract Object create();

    /**
     * Gets the last instance.
     *
     * @return the last instance
     */
    @Nullable
    public final Object getLastInstance() {
        return lastInstance;
    }

    /**
     * Clear last instance.
     */
    public abstract void clearLastInstance();

    /**
     * The Class InterfaceInstanceFactory.
     */
    static final class InterfaceInstanceFactory extends InstanceFactory {
        /** The empty proxy. */
        @Nullable
        private Object emptyProxy;

        /**
         * Instantiates a new interface instance factory.
         *
         * @param emptyProxy
         *            the empty proxy
         */
        InterfaceInstanceFactory(@NonNull Object emptyProxy) {
            super(emptyProxy.getClass());
            this.emptyProxy = emptyProxy;
        }

        @NonNull
        @Override
        public Object create() {
            if (emptyProxy == null) {
                emptyProxy = newUninitializedConcreteClassInstance();
            }

            lastInstance = emptyProxy;
            return emptyProxy;
        }

        @Override
        public void clearLastInstance() {
            emptyProxy = null;
            lastInstance = null;
        }
    }

    /**
     * The Class ClassInstanceFactory.
     */
    static final class ClassInstanceFactory extends InstanceFactory {
        /**
         * Instantiates a new class instance factory.
         *
         * @param concreteClass
         *            the concrete class
         */
        ClassInstanceFactory(@NonNull Class<?> concreteClass) {
            super(concreteClass);
        }

        @Override
        @NonNull
        public Object create() {
            lastInstance = newUninitializedConcreteClassInstance();
            return lastInstance;
        }

        @Override
        public void clearLastInstance() {
            lastInstance = null;
        }
    }
}
