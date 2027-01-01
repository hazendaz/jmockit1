/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import java.io.IOException;

import org.jspecify.annotations.NonNull;

/**
 * Provides utility methods to extract and filter stack trace information.
 */
public final class StackTrace {
    /** The throwable. */
    @NonNull
    private final Throwable throwable;
    /** The elements. */
    private StackTraceElement @NonNull [] elements;

    /**
     * Instantiates a new stack trace.
     *
     * @param throwable
     *            the throwable
     */
    public StackTrace(@NonNull Throwable throwable) {
        this.throwable = throwable;
        elements = throwable.getStackTrace();
    }

    /**
     * Gets the depth.
     *
     * @return the depth
     */
    public int getDepth() {
        return elements.length;
    }

    /**
     * Get element.
     *
     * @param index
     *            the index
     *
     * @return the stack trace element
     */
    @NonNull
    public StackTraceElement getElement(int index) {
        return elements[index];
    }

    /**
     * Filter stack trace.
     *
     * @param t
     *            the t
     */
    public static void filterStackTrace(@NonNull Throwable t) {
        new StackTrace(t).filter();
    }

    /**
     * Filter.
     */
    public void filter() {
        StackTraceElement[] filteredST = new StackTraceElement[elements.length];
        int i = 0;

        for (StackTraceElement ste : elements) {
            if (ste.getFileName() != null) {
                String where = ste.getClassName();

                if (!isJDKOr3rdPartyLibraryInternalMethod(ste) && !isTestFrameworkMethod(where)
                        && !isJMockitMethod(where)) {
                    filteredST[i] = ste;
                    i++;
                }
            }
        }

        StackTraceElement[] newStackTrace = new StackTraceElement[i];
        System.arraycopy(filteredST, 0, newStackTrace, 0, i);
        throwable.setStackTrace(newStackTrace);
        elements = newStackTrace;

        Throwable cause = throwable.getCause();

        if (cause != null) {
            new StackTrace(cause).filter();
        }
    }

    /**
     * Is jdk or3rd party library internal method.
     *
     * @param ste
     *            the ste
     *
     * @return true, if successful
     */
    private static boolean isJDKOr3rdPartyLibraryInternalMethod(@NonNull StackTraceElement ste) {
        String className = ste.getClassName();

        return (className.startsWith("sun.") && !ste.isNativeMethod()) || className.startsWith("jdk.")
                || className.startsWith("java.util.") || className.contains(".reflect.")
                || className.contains(".surefire.") || className.contains(".gradle.")
                || className.contains(".intellij.") || className.contains(".jdt.");
    }

    /**
     * Is test framework method.
     *
     * @param where
     *            the where
     *
     * @return true, if successful
     */
    private static boolean isTestFrameworkMethod(@NonNull String where) {
        return where.startsWith("org.junit.") || where.startsWith("org.testng.");
    }

    /**
     * Is j mockit method.
     *
     * @param where
     *            the where
     *
     * @return true, if successful
     */
    private static boolean isJMockitMethod(@NonNull String where) {
        if (!where.startsWith("mockit.")) {
            return false;
        }

        int p = where.indexOf('$');

        if (p < 0) {
            int q = where.lastIndexOf("Test");
            return q < 0 || q + 4 < where.length();
        }

        int q = where.lastIndexOf("Test", p - 4);

        if (q < 0) {
            return true;
        }

        q += 4;
        return q < where.length() && where.charAt(q) != '$';
    }

    /**
     * Print.
     *
     * @param output
     *            the output
     */
    public void print(@NonNull Appendable output) {
        String previousFileName = null;
        int previousLineNumber = 0;
        String sep = "";

        for (int i = 0, d = getDepth(); i < d; i++) {
            StackTraceElement ste = elements[i];

            if (ste.getLineNumber() != previousLineNumber || !ste.getFileName().equals(previousFileName)) {
                try {
                    output.append(sep).append("\tat ").append(ste.toString());
                } catch (IOException ignore) {
                    // Stack trace formatting is best effort.
                }
                sep = "\n";
                previousFileName = ste.getFileName();
                previousLineNumber = ste.getLineNumber();
            }
        }
    }
}
