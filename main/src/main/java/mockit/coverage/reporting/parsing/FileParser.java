/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.parsing;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Class FileParser.
 */
public final class FileParser {
    /**
     * The Class PendingClass.
     */
    private static final class PendingClass {
        /** The class name. */
        @NonNull
        final String className;
        /** The brace balance. */
        int braceBalance;

        /**
         * Instantiates a new pending class.
         *
         * @param className
         *            the class name
         */
        PendingClass(@NonNull String className) {
            this.className = className;
        }
    }

    /** The line parser. */
    @NonNull
    public final LineParser lineParser = new LineParser();
    /** The current classes. */
    @NonNull
    public final List<PendingClass> currentClasses = new ArrayList<>(2);

    /** The current class. */
    @Nullable
    private PendingClass currentClass;
    /** The opening brace for class found. */
    private boolean openingBraceForClassFound;
    /** The current brace balance. */
    private int currentBraceBalance;

    /**
     * Instantiates a new file parser.
     */
    public FileParser() {
    }

    /**
     * Parse current line.
     *
     * @param line
     *            the line
     *
     * @return true, if successful
     */
    public boolean parseCurrentLine(@NonNull String line) {
        if (!lineParser.parse(line)) {
            return false;
        }

        LineElement firstElement = lineParser.getInitialElement();
        LineElement classDeclaration = findClassNameInNewClassDeclaration();

        if (classDeclaration != null) {
            firstElement = classDeclaration;
            registerStartOfClassDeclaration(classDeclaration);
        }

        if (currentClass != null) {
            detectPotentialEndOfClassDeclaration(firstElement);
        }

        return true;
    }

    /**
     * Find class name in new class declaration.
     *
     * @return the line element
     */
    @Nullable
    private LineElement findClassNameInNewClassDeclaration() {
        LineElement previous = null;

        for (LineElement element : lineParser.getInitialElement()) {
            if (element.isKeyword("class") && (previous == null || !previous.isDotSeparator())) {
                return element.getNextCodeElement();
            }

            previous = element;
        }

        return null;
    }

    /**
     * Register start of class declaration.
     *
     * @param elementWithClassName
     *            the element with class name
     */
    private void registerStartOfClassDeclaration(@NonNull LineElement elementWithClassName) {
        String className = elementWithClassName.getText();

        if (currentClass != null) {
            currentClass.braceBalance = currentBraceBalance;
        }

        currentClass = new PendingClass(className);
        currentClasses.add(currentClass);
        currentBraceBalance = 0;
    }

    /**
     * Detect potential end of class declaration.
     *
     * @param firstElement
     *            the first element
     */
    private void detectPotentialEndOfClassDeclaration(@NonNull LineElement firstElement) {
        // TODO: how to deal with classes defined entirely in one line?
        currentBraceBalance += firstElement.getBraceBalanceUntilEndOfLine();

        if (!openingBraceForClassFound && currentBraceBalance > 0) {
            openingBraceForClassFound = true;
        } else if (openingBraceForClassFound && currentBraceBalance == 0) {
            restorePreviousPendingClassIfAny();
        }
    }

    /**
     * Restore previous pending class if any.
     */
    private void restorePreviousPendingClassIfAny() {
        currentClasses.remove(currentClass);

        if (currentClasses.isEmpty()) {
            currentClass = null;
        } else {
            currentClass = currentClasses.get(currentClasses.size() - 1);
            currentBraceBalance = currentClass.braceBalance;
        }
    }

    /**
     * Gets the currently pending class.
     *
     * @return the currently pending class
     */
    @Nullable
    public String getCurrentlyPendingClass() {
        return currentClass == null ? null : currentClass.className;
    }
}
