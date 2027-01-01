/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Shared factories outlive individual tests, including tests in nested runner executions. */
public final class PersistenceResources implements AutoCloseable {
    /** The managers. */
    private static final IdentityHashMap<Object, Runnable> managers = new IdentityHashMap<>();
    /** The factories. */
    private static final IdentityHashMap<Object, Runnable> factories = new IdentityHashMap<>();
    /** The runs. */
    private static int runs;
    /** The closed. */
    private boolean closed;

    /**
     * Instantiates a new persistence resources.
     */
    private PersistenceResources() {
    }

    /**
     * Owns.
     *
     * @param dependency
     *            the dependency
     *
     * @return true, if successful
     */
    static synchronized boolean owns(Object dependency) {
        return managers.containsKey(dependency) || factories.containsKey(dependency);
    }

    /**
     * Open run.
     *
     * @return the persistence resources
     */
    public static synchronized PersistenceResources openRun() {
        runs++;
        return new PersistenceResources();
    }

    /**
     * Factory.
     *
     * @param <F>
     *            the f
     * @param key
     *            the key
     * @param create
     *            the create
     * @param close
     *            the close
     *
     * @return the f
     */
    static synchronized <F> F factory(InjectionPoint key, Supplier<F> create, Consumer<F> close) {
        F existing = InjectionState.getGlobalDependency(key);
        if (existing != null) {
            return existing;
        }
        F factory = create.get();
        InjectionState.saveGlobalDependency(key, factory);
        factories.putIfAbsent(factory, () -> close.accept(factory));
        return factory;
    }

    /**
     * Register.
     *
     * @param manager
     *            the manager
     * @param close
     *            the close
     */
    static synchronized void register(Object manager, Runnable close) {
        managers.putIfAbsent(manager, close);
    }

    /**
     * Release.
     *
     * @param owned
     *            the owned
     */
    static void release(Iterable<Object> owned) {
        List<Runnable> actions = new ArrayList<>();
        synchronized (PersistenceResources.class) {
            for (Object manager : owned) {
                Runnable close = managers.remove(manager);
                if (close != null) {
                    actions.add(close);
                }
            }
        }
        closeAll(actions);
    }

    @Override
    public void close() {
        List<Runnable> actions;
        synchronized (PersistenceResources.class) {
            if (closed) {
                return;
            }
            closed = true;
            if (--runs != 0) {
                return;
            }
            actions = new ArrayList<>(managers.values());
            actions.addAll(factories.values());
            InjectionState.removeOwnedGlobals(factories, managers);
            managers.clear();
            factories.clear();
        }
        closeAll(actions);
    }

    /**
     * Close all.
     *
     * @param actions
     *            the actions
     */
    private static void closeAll(List<Runnable> actions) {
        Throwable first = null;
        for (Runnable close : actions) {
            try {
                close.run();
            } catch (RuntimeException | Error failure) {
                if (first == null) {
                    first = failure;
                } else if (!sameInstance(first, failure)) {
                    first.addSuppressed(failure);
                }
            }
        }
        if (first instanceof Error) {
            throw (Error) first;
        }
        if (first != null) {
            throw (RuntimeException) first;
        }
    }
}
