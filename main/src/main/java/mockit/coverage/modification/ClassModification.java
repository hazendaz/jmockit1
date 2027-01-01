/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static mockit.internal.util.Utilities.sameInstance;

import java.security.ProtectionDomain;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import mockit.asm.classes.ClassReader;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ClassModification.
 */
public final class ClassModification {
    /**
     * The Class LoaderState.
     */
    static final class LoaderState {
        /** The modified. */
        final Set<String> modified = ConcurrentHashMap.newKeySet();
        /** The inner classes. */
        final Map<String, byte[]> innerClasses = new ConcurrentHashMap<>();

        /**
         * Instantiates a new loader state.
         */
        LoaderState() {
        }
    }

    /** The loaders. */
    private final IdentityHashMap<ClassLoader, LoaderState> loaders = new IdentityHashMap<>();

    /**
     * State for.
     *
     * @param loader
     *            the loader
     *
     * @return the loader state
     */
    private synchronized LoaderState stateFor(ClassLoader loader) {
        return loaders.computeIfAbsent(loader, ignored -> new LoaderState());
    }

    /** The protection domains with unique locations. */
    @NonNull
    final List<ProtectionDomain> protectionDomainsWithUniqueLocations;
    /** The class selection. */
    @NonNull
    private final ClassSelection classSelection;

    /**
     * Instantiates a new class modification.
     */
    public ClassModification() {
        protectionDomainsWithUniqueLocations = new CopyOnWriteArrayList<>();
        classSelection = new ClassSelection();
    }

    /**
     * Should consider classes not loaded.
     *
     * @return true, if successful
     */
    public boolean shouldConsiderClassesNotLoaded() {
        return !classSelection.loadedOnly;
    }

    /**
     * Is to be considered for coverage.
     *
     * @param className
     *            the class name
     * @param protectionDomain
     *            the protection domain
     *
     * @return true, if successful
     */
    boolean isToBeConsideredForCoverage(@NonNull String className, @NonNull ProtectionDomain protectionDomain) {
        return classSelection.isSelected(className, protectionDomain)
                && !stateFor(protectionDomain.getClassLoader()).modified.contains(className);
    }

    /**
     * Modify class.
     *
     * @param className
     *            the class name
     * @param protectionDomain
     *            the protection domain
     * @param originalClassfile
     *            the original classfile
     *
     * @return the byte[]
     */
    public byte @Nullable [] modifyClass(@NonNull String className, @NonNull ProtectionDomain protectionDomain,
            byte @NonNull [] originalClassfile) {
        return modifyClass(className, protectionDomain.getClassLoader(), protectionDomain, originalClassfile);
    }

    /**
     * Modify class.
     *
     * @param className
     *            the class name
     * @param loader
     *            the loader
     * @param pd
     *            the pd
     * @param original
     *            the original
     *
     * @return the byte[]
     */
    @SuppressWarnings("CatchAndPrintStackTrace")
    public byte @Nullable [] modifyClass(String className, ClassLoader loader, ProtectionDomain pd, byte[] original) {
        if (loader == null || !classSelection.isSelected(className, pd)) {
            return null;
        }
        LoaderState state = stateFor(loader);
        if (!state.modified.add(className)) {
            return null;
        }
        try {
            byte[] modified = state.innerClasses.remove(className);
            if (modified == null) {
                ClassReader reader = new ClassReader(original);
                CoverageModifier modifier = new CoverageModifier(reader, loader, state);
                reader.accept(modifier);
                modified = modifier.toByteArray();
            }
            registerModifiedClass(pd);
            return modified;
        } catch (VisitInterruptedException ignored) {
            // The class has no usable coverage metadata.
        } catch (RuntimeException | AssertionError | ClassCircularityError e) {
            e.printStackTrace();
        }
        state.modified.remove(className);
        return null;
    }

    /**
     * Register modified class.
     *
     * @param pd
     *            the pd
     */
    private void registerModifiedClass(ProtectionDomain pd) {

        if (pd.getClassLoader() != null && pd.getCodeSource() != null && pd.getCodeSource().getLocation() != null) {
            addProtectionDomainIfHasUniqueNewPath(pd);
        }
    }

    /**
     * Add protection domain if has unique new path.
     *
     * @param newPD
     *            the new pd
     */
    private synchronized void addProtectionDomainIfHasUniqueNewPath(@NonNull ProtectionDomain newPD) {
        String newPath = newPD.getCodeSource().getLocation().getPath();

        for (int i = protectionDomainsWithUniqueLocations.size() - 1; i >= 0; i--) {
            ProtectionDomain previousPD = protectionDomainsWithUniqueLocations.get(i);
            if (!sameInstance(previousPD.getClassLoader(), newPD.getClassLoader())) {
                continue;
            }
            String previousPath = previousPD.getCodeSource().getLocation().getPath();

            if (previousPath.startsWith(newPath)) {
                return;
            }
            if (newPath.startsWith(previousPath)) {
                protectionDomainsWithUniqueLocations.set(i, newPD);
                return;
            }
        }

        protectionDomainsWithUniqueLocations.add(newPD);
    }
}
