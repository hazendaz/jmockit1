/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static java.util.regex.Pattern.compile;

import static mockit.internal.util.GeneratedClasses.isExternallyGeneratedSubclass;
import static mockit.internal.util.Utilities.sameInstance;

import java.net.URL;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.regex.Pattern;

import mockit.coverage.Configuration;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class ClassSelection.
 */
final class ClassSelection {
    /** The this class name. */
    private static final String THIS_CLASS_NAME = ClassSelection.class.getName();
    /** The this class loader. */
    private static final ClassLoader THIS_CLASS_LOADER = ClassSelection.class.getClassLoader();
    /** The csv. */
    private static final Pattern CSV = compile(",");
    /** The dot. */
    private static final Pattern DOT = compile("\\.");
    /** The star. */
    private static final Pattern STAR = compile("\\*");
    /** The test class name. */
    private static final Pattern TEST_CLASS_NAME = compile(".+Test(\\$.+)?");

    /** The loaded only. */
    boolean loadedOnly;
    /** The classes to include. */
    @Nullable
    private Pattern classesToInclude;
    /** The classes to exclude. */
    @Nullable
    private Pattern classesToExclude;

    /**
     * Instantiates a new class selection.
     */
    ClassSelection() {
        readConfiguration();
    }

    /**
     * New matcher for class selection.
     *
     * @param specification
     *            the specification
     *
     * @return the matcher
     */
    @Nullable
    private static Pattern newMatcherForClassSelection(@NonNull String specification) {
        if (specification.isEmpty()) {
            return null;
        }

        String[] specs = CSV.split(specification, 0);
        StringBuilder finalRegexBuilder = new StringBuilder();
        String sep = "";

        for (String spec : specs) {
            String regex = null;

            if (spec.indexOf('\\') >= 0) {
                regex = spec;
            } else if (!spec.isEmpty()) {
                regex = DOT.matcher(spec).replaceAll("\\.");
                regex = STAR.matcher(regex).replaceAll(".*");
                regex = regex.replace('?', '.');
            }

            if (regex != null) {
                finalRegexBuilder.append(sep).append(regex);
                sep = "|";
            }
        }

        String finalRegex = finalRegexBuilder.toString();
        return finalRegex.isEmpty() ? null : compile(finalRegex);
    }

    /**
     * Is selected.
     *
     * @param className
     *            the class name
     * @param protectionDomain
     *            the protection domain
     *
     * @return true, if successful
     */
    boolean isSelected(@NonNull String className, @NonNull ProtectionDomain protectionDomain) {
        CodeSource codeSource = protectionDomain.getCodeSource();

        if (codeSource == null || isIneligibleForSelection(className)
                || !canAccessJMockitFromClassToBeMeasured(protectionDomain)) {
            return false;
        }

        URL location = findLocationInCodeSource(className, protectionDomain);

        if (location == null) {
            return false;
        }

        if (isClassExcludedFromCoverage(className)) {
            return false;
        }

        if (classesToInclude != null) {
            return classesToInclude.matcher(className).matches();
        }

        return !isClassFromExternalLibrary(location);
    }

    /**
     * Is ineligible for selection.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    private static boolean isIneligibleForSelection(@NonNull String className) {
        return className.charAt(0) == '[' || className.startsWith("mockit.") || className.startsWith("org.hamcrest.")
                || className.startsWith("org.junit.") || className.startsWith("junit.")
                || className.startsWith("org.testng.") || className.startsWith("org.apache.maven.surefire.")
                || isExternallyGeneratedSubclass(className);
    }

    /**
     * Can access j mockit from class to be measured.
     *
     * @param protectionDomain
     *            the protection domain
     *
     * @return true, if successful
     */
    private static boolean canAccessJMockitFromClassToBeMeasured(@NonNull ProtectionDomain protectionDomain) {
        ClassLoader loaderOfClassToBeMeasured = protectionDomain.getClassLoader();

        if (loaderOfClassToBeMeasured == null) {
            return false;
        }
        try {
            Class<?> thisClass = loaderOfClassToBeMeasured.loadClass(THIS_CLASS_NAME);
            return thisClass == ClassSelection.class;
        } catch (ClassNotFoundException ignore) {
            return false;
        }
    }

    /**
     * Find location in code source.
     *
     * @param className
     *            the class name
     * @param protectionDomain
     *            the protection domain
     *
     * @return the url
     */
    @Nullable
    private static URL findLocationInCodeSource(@NonNull String className, @NonNull ProtectionDomain protectionDomain) {
        URL location = protectionDomain.getCodeSource().getLocation();

        if (location == null) {
            if (sameInstance(protectionDomain.getClassLoader(), THIS_CLASS_LOADER)) {
                return null; // it's likely a dynamically generated class
            }

            // It's from a custom class loader, so it may exist in the classpath.
            String classFileName = className.replace('.', '/') + ".class";
            location = THIS_CLASS_LOADER.getResource(classFileName);
        }

        return location;
    }

    /**
     * Is class excluded from coverage.
     *
     * @param className
     *            the class name
     *
     * @return true, if successful
     */
    private boolean isClassExcludedFromCoverage(@NonNull String className) {
        return (classesToExclude != null && classesToExclude.matcher(className).matches())
                || TEST_CLASS_NAME.matcher(className).matches();
    }

    /**
     * Is class from external library.
     *
     * @param location
     *            the location
     *
     * @return true, if successful
     */
    private static boolean isClassFromExternalLibrary(@NonNull URL location) {
        if ("jar".equals(location.getProtocol())) {
            return true;
        }

        String path = location.getPath();
        return path.endsWith(".jar") || path.endsWith("/.cp/") || path.endsWith("/test-classes/");
    }

    /**
     * Read configuration.
     */
    private void readConfiguration() {
        String classes = Configuration.getProperty("classes", "");
        loadedOnly = "loaded".equals(classes);
        classesToInclude = loadedOnly ? null : newMatcherForClassSelection(classes);

        String excludes = Configuration.getProperty("excludes", "");
        classesToExclude = newMatcherForClassSelection(excludes);

    }
}
