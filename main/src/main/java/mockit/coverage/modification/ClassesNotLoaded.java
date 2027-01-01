/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.HashSet;
import java.util.Set;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;

/**
 * Finds and loads all classes that should also be measured, but were not loaded until now.
 */
public final class ClassesNotLoaded {
    /** The class modification. */
    @NonNull
    private final ClassModification classModification;
    /** The first pos after parent dir. */
    @NonNegative
    private int firstPosAfterParentDir;

    /**
     * Instantiates a new classes not loaded.
     *
     * @param classModification
     *            the class modification
     */
    public ClassesNotLoaded(@NonNull ClassModification classModification) {
        this.classModification = classModification;
    }

    /**
     * Gather coverage data.
     */
    public void gatherCoverageData() {
        Set<ProtectionDomain> protectionDomainsSoFar = new HashSet<>(
                classModification.protectionDomainsWithUniqueLocations);

        for (ProtectionDomain pd : protectionDomainsSoFar) {
            URI location;
            try {
                location = pd.getCodeSource().getLocation().toURI();
                File classPathEntry = Path.of(location).toFile();

                if (!classPathEntry.getPath().endsWith(".jar")) {
                    firstPosAfterParentDir = classPathEntry.getPath().length() + 1;
                    loadAdditionalClasses(classPathEntry, pd);
                }
            } catch (URISyntaxException e) {
                // Do nothing at this point
            }
        }
    }

    /**
     * Load additional classes.
     *
     * @param classPathEntry
     *            the class path entry
     * @param protectionDomain
     *            the protection domain
     */
    private void loadAdditionalClasses(@NonNull File classPathEntry, @NonNull ProtectionDomain protectionDomain) {
        File[] filesInDir = classPathEntry.listFiles();

        if (filesInDir != null) {
            for (File fileInDir : filesInDir) {
                if (fileInDir.isDirectory()) {
                    loadAdditionalClasses(fileInDir, protectionDomain);
                } else {
                    loadAdditionalClass(fileInDir.getPath(), protectionDomain);
                }
            }
        }
    }

    /**
     * Load additional class.
     *
     * @param filePath
     *            the file path
     * @param protectionDomain
     *            the protection domain
     */
    private void loadAdditionalClass(@NonNull String filePath, @NonNull ProtectionDomain protectionDomain) {
        int p = filePath.lastIndexOf(".class");

        if (p > 0) {
            String relativePath = filePath.substring(firstPosAfterParentDir, p);
            String className = relativePath.replace(File.separatorChar, '.');

            if (classModification.isToBeConsideredForCoverage(className, protectionDomain)) {
                loadClass(className, protectionDomain);
            }
        }
    }

    /**
     * Load class.
     *
     * @param className
     *            the class name
     * @param protectionDomain
     *            the protection domain
     */
    private static void loadClass(@NonNull String className, @NonNull ProtectionDomain protectionDomain) {
        try {
            Class.forName(className, false, protectionDomain.getClassLoader());
        } catch (ClassNotFoundException | NoClassDefFoundError ignore) {
            // The class may be unavailable to this protection domain.
        }
    }
}
