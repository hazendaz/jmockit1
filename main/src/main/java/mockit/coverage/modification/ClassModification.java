/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import mockit.asm.classes.ClassReader;

/**
 * The Class ClassModification.
 */
public final class ClassModification {
    /** The modified classes. */
    @NonNull
    private final Set<String> modifiedClasses;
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
        modifiedClasses = new HashSet<>();
        protectionDomainsWithUniqueLocations = new ArrayList<>();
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
        return !modifiedClasses.contains(className) && classSelection.isSelected(className, protectionDomain);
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
    @Nullable
    public byte[] modifyClass(@NonNull String className, @NonNull ProtectionDomain protectionDomain,
            @NonNull byte[] originalClassfile) {
        if (isToBeConsideredForCoverage(className, protectionDomain)) {
            try {
                byte[] modifiedClassfile = modifyClassForCoverage(className, originalClassfile);
                registerModifiedClass(className, protectionDomain);
                return modifiedClassfile;
            } catch (VisitInterruptedException ignore) {
                // Ignore the class if the modification was refused for some reason.
            } catch (RuntimeException | AssertionError | ClassCircularityError e) {
                e.printStackTrace();
            }
        }

        return null;
    }

    /**
     * Modify class for coverage.
     *
     * @param className
     *            the class name
     * @param classBytecode
     *            the class bytecode
     *
     * @return the byte[]
     */
    @NonNull
    private static byte[] modifyClassForCoverage(@NonNull String className, @NonNull byte[] classBytecode) {
        byte[] modifiedBytecode = CoverageModifier.recoverModifiedByteCodeIfAvailable(className);

        if (modifiedBytecode != null) {
            return modifiedBytecode;
        }

        ClassReader cr = new ClassReader(classBytecode);
        CoverageModifier modifier = new CoverageModifier(cr);
        cr.accept(modifier);
        return modifier.toByteArray();
    }

    /**
     * Register modified class.
     *
     * @param className
     *            the class name
     * @param pd
     *            the pd
     */
    private void registerModifiedClass(@NonNull String className, @NonNull ProtectionDomain pd) {
        modifiedClasses.add(className);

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
    private void addProtectionDomainIfHasUniqueNewPath(@NonNull ProtectionDomain newPD) {
        String newPath = newPD.getCodeSource().getLocation().getPath();

        for (int i = protectionDomainsWithUniqueLocations.size() - 1; i >= 0; i--) {
            ProtectionDomain previousPD = protectionDomainsWithUniqueLocations.get(i);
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
