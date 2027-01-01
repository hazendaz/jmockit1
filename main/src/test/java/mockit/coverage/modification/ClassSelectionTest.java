/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.MalformedURLException;
import java.net.URI;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

/**
 * The Class ClassSelectionTest.
 */
@ResourceLock(Resources.SYSTEM_PROPERTIES)
final class ClassSelectionTest {
    /**
     * Instantiates a new class selection test.
     */
    ClassSelectionTest() {
    }

    /**
     * Domain.
     *
     * @param location
     *            the location
     * @param loader
     *            the loader
     *
     * @return the protection domain
     *
     * @throws MalformedURLException
     *             the malformed url exception
     */
    private static ProtectionDomain domain(String location, ClassLoader loader) throws MalformedURLException {
        CodeSource source = new CodeSource(location == null ? null : URI.create(location).toURL(),
                (Certificate[]) null);
        return new ProtectionDomain(source, null, loader, null);
    }

    /**
     * Selection.
     *
     * @param classes
     *            the classes
     * @param excludes
     *            the excludes
     *
     * @return the class selection
     */
    private static ClassSelection selection(String classes, String excludes) {
        String oldClasses = System.setProperty("coverage-classes", classes);
        String oldExcludes = System.setProperty("coverage-excludes", excludes);
        try {
            return new ClassSelection();
        } finally {
            restore("coverage-classes", oldClasses);
            restore("coverage-excludes", oldExcludes);
        }
    }

    /**
     * Restore.
     *
     * @param key
     *            the key
     * @param value
     *            the value
     */
    private static void restore(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }

    /**
     * Defaults to application classes visible to the agent.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void defaultsToApplicationClassesVisibleToTheAgent() throws Exception {
        ClassSelection selection = selection("", "");
        ClassLoader loader = getClass().getClassLoader();
        String app = "file:/app/classes/";
        assertTrue(selection.isSelected("shop.Order", domain(app, loader)));
        assertFalse(selection.loadedOnly);
        for (String path : new String[] { "file:/lib.jar", "jar:file:/lib.jar!/", "file:/app/.cp/",
                "file:/app/test-classes/", null }) {
            assertFalse(selection.isSelected("shop.Order", domain(path, loader)), path);
        }
        assertFalse(selection.isSelected("shop.Order", domain(app, null)));
        assertFalse(selection.isSelected("shop.Order", domain(app, ClassLoader.getPlatformClassLoader())));
        assertFalse(selection.isSelected("shop.Order", new ProtectionDomain(null, null)));
    }

    /**
     * Explicit includes can select library classes but exclusions take priority.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void explicitIncludesCanSelectLibraryClassesButExclusionsTakePriority() throws Exception {
        ClassSelection selection = selection("shop.*,,api.V?,lib\\.Item[0-9]+", "shop.internal.*");
        ProtectionDomain library = domain("file:/lib.jar", getClass().getClassLoader());
        assertTrue(selection.isSelected("shop.Order", library));
        assertTrue(selection.isSelected("api.V1", library));
        assertTrue(selection.isSelected("lib.Item12", library));
        assertFalse(selection.isSelected("api.V11", library));
        assertFalse(selection.isSelected("shop.internal.Order", library));
        assertFalse(selection.isSelected("shop.OrderTest$Nested", library));
    }

    /**
     * Loaded mode still filters test infrastructure.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void loadedModeStillFiltersTestInfrastructure() throws Exception {
        ClassSelection selection = selection("loaded", "");
        assertTrue(selection.loadedOnly);
        ProtectionDomain app = domain("file:/app/classes/", getClass().getClassLoader());
        assertTrue(selection.isSelected("shop.Order", app));
        for (String name : new String[] { "[I", "mockit.Mock", "org.hamcrest.Matcher", "org.junit.Assert",
                "junit.framework.TestCase", "org.testng.Assert", "org.apache.maven.surefire.Runner",
                "shop.OrderTest" }) {
            assertFalse(selection.isSelected(name, app), name);
        }
    }
}
