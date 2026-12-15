/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.List;

/**
 * This marker interface exists only to guarantee that JMockit can get the bytecode definition of each Proxy class it
 * creates through <code>java.lang.reflect.Proxy</code>. If such a class is created before JMockit is initialized, its
 * bytecode won't be stored in JMockit's cache. And since the JDK uses an internal cache for proxy classes, it won't
 * create a new one, therefore not going through the ProxyRegistrationTransformer. So, by always implementing this
 * additional interface, we can guarantee a new proxy class will be created when JMockit first requests it for a given
 * interface.
 */
public interface EmptyProxy {
    /**
     * The Class Impl.
     */
    final class Impl {
        /**
         * Instantiates a new impl.
         */
        private Impl() {
        }

        /**
         * New empty proxy.
         *
         * @param <E>
         *            the e
         * @param loader
         *            the loader
         * @param interfacesToBeProxied
         *            the interfaces to be proxied
         *
         * @return the e
         */
        @NonNull
        public static <E> E newEmptyProxy(@Nullable ClassLoader loader, @NonNull Type... interfacesToBeProxied) {
            List<Class<?>> interfaces = new ArrayList<>();

            for (Type type : interfacesToBeProxied) {
                addInterface(interfaces, type);
            }

            if (loader == null) {
                // noinspection AssignmentToMethodParameter
                loader = interfaces.get(0).getClassLoader();
            }

            if (loader == EmptyProxy.class.getClassLoader()) {
                interfaces.add(EmptyProxy.class);
            }

            Class<?>[] interfacesArray = interfaces.toArray(new Class<?>[interfaces.size()]);

            // noinspection unchecked
            return (E) Proxy.newProxyInstance(loader, interfacesArray, MockInvocationHandler.INSTANCE);
        }

        /**
         * Add interface.
         *
         * @param interfaces
         *            the interfaces
         * @param type
         *            the type
         */
        private static void addInterface(@NonNull List<Class<?>> interfaces, @NonNull Type type) {
            if (type instanceof Class<?>) {
                interfaces.add((Class<?>) type);
            } else if (type instanceof ParameterizedType) {
                ParameterizedType paramType = (ParameterizedType) type;
                interfaces.add((Class<?>) paramType.getRawType());
            } else if (type instanceof TypeVariable) {
                TypeVariable<?> typeVar = (TypeVariable<?>) type;
                addBoundInterfaces(interfaces, typeVar.getBounds());
            }
        }

        /**
         * Add bound interfaces.
         *
         * @param interfaces
         *            the interfaces
         * @param bounds
         *            the bounds
         */
        private static void addBoundInterfaces(@NonNull List<Class<?>> interfaces, @NonNull Type[] bounds) {
            for (Type bound : bounds) {
                addInterface(interfaces, bound);
            }
        }
    }
}
