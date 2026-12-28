/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage;

import java.nio.file.Files;
import java.nio.file.Path;

/** Resolve class-derived names only under a caller-selected directory. */
public final class CoveragePaths {
    /**
     * Instantiates a new coverage paths.
     */
    private CoveragePaths() {
    }

    /**
     * Is relative name.
     *
     * @param name
     *            the name
     *
     * @return true, if successful
     */
    public static boolean isRelativeName(String name) {
        if (name.isEmpty() || name.startsWith("/") || name.indexOf('\\') >= 0 || name.indexOf(':') >= 0) {
            return false;
        }
        for (String part : name.split("/", -1)) {
            if (part.isEmpty() || part.endsWith(".") || part.endsWith(" ") || part.indexOf(0) >= 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Resolve.
     *
     * @param root
     *            the root
     * @param name
     *            the name
     *
     * @return the path
     */
    public static Path resolve(Path root, String name) {
        if (!isRelativeName(name)) {
            throw new IllegalArgumentException("Invalid coverage path: " + name);
        }
        Path path = root;
        for (Path part : Path.of(name)) {
            path = path.resolve(part);
            if (Files.isSymbolicLink(path)) {
                throw new IllegalArgumentException("Symbolic link in coverage path: " + path);
            }
        }
        return path;
    }
}
