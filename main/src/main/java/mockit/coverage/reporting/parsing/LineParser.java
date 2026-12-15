/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.parsing;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.coverage.reporting.parsing.LineElement.ElementType;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Parses a source line into one or more consecutive segments, identifying which ones contain Java code and which ones
 * contain only comments. Block comments initiated in a previous line are kept track of until the end of the block is
 * reached.
 */
public final class LineParser {
    /** The separators. */
    private static final String SEPARATORS = ".,;()";

    /** The line num. */
    @NonNegative
    private int lineNum;
    /** The line. */
    private String line;
    /** The initial element. */
    @Nullable
    private LineElement initialElement;
    /** The in comments. */
    private boolean inComments;

    // Helper fields:
    /** The current element. */
    @Nullable
    private LineElement currentElement;
    /** The line length. */
    @NonNegative
    private int lineLength;
    /** The start pos. */
    private int startPos;
    /** The in code element. */
    private boolean inCodeElement;
    /** The pos. */
    @NonNegative
    private int pos;
    /** The curr char. */
    private int currChar;

    /**
     * Instantiates a new line parser.
     */
    public LineParser() {
    }

    /**
     * Gets the number.
     *
     * @return the number
     */
    @NonNegative
    public int getNumber() {
        return lineNum;
    }

    /**
     * Checks if is in comments.
     *
     * @return true, if successful
     */
    public boolean isInComments() {
        return inComments;
    }

    /**
     * Checks if is blank line.
     *
     * @return true, if successful
     */
    public boolean isBlankLine() {
        int n = line.length();

        for (int i = 0; i < n; i++) {
            char c = line.charAt(i);

            if (!Character.isWhitespace(c)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Gets the initial element.
     *
     * @return the initial element
     */
    @NonNull
    public LineElement getInitialElement() {
        assert initialElement != null;
        return initialElement;
    }

    /**
     * Parse.
     *
     * @param lineToParse
     *            the line to parse
     *
     * @return true, if successful
     */
    boolean parse(@NonNull String lineToParse) {
        lineNum++;
        initialElement = null;
        currentElement = null;
        line = lineToParse;
        lineLength = lineToParse.length();
        startPos = inComments ? 0 : -1;
        inCodeElement = false;

        for (pos = 0; pos < lineLength; pos++) {
            currChar = lineToParse.codePointAt(pos);

            if (parseComment()) {
                break;
            }

            parseSeparatorsAndCode();
        }

        if (startPos >= 0) {
            addFinalElement();
        } else if (initialElement == null) {
            initialElement = new LineElement(ElementType.SEPARATOR, "");
            return false;
        }

        return !inComments && !isBlankLine();
    }

    /**
     * Parse separators and code.
     */
    private void parseSeparatorsAndCode() {
        boolean separator = isSeparator();

        if (separator && !inCodeElement) {
            startNewElementIfNotYetStarted();
        } else if (!separator && !inCodeElement) {
            if (startPos >= 0) {
                addElement();
            }

            inCodeElement = true;
            startPos = pos;
        } else if (separator) {
            addElement();
            inCodeElement = false;
            startPos = pos;
        }
    }

    /**
     * Checks if is separator.
     *
     * @return true, if successful
     */
    private boolean isSeparator() {
        return Character.isWhitespace(currChar) || SEPARATORS.indexOf(currChar) >= 0;
    }

    /**
     * Start new element if not yet started.
     */
    private void startNewElementIfNotYetStarted() {
        if (startPos < 0) {
            startPos = pos;
        }
    }

    /**
     * Parse comment.
     *
     * @return true, if successful
     */
    private boolean parseComment() {
        if (inComments && parseUntilEndOfLineOrEndOfComment()) {
            return true;
        }

        while (currChar == '/' && pos < lineLength - 1) {
            int c2 = line.codePointAt(pos + 1);

            if (c2 == '/') {
                endCodeElementIfPending();
                startNewElementIfNotYetStarted();
                inComments = true;
                addFinalElement();
                inComments = false;
                startPos = -1;
                return true;
            }
            if (c2 != '*') {
                break;
            }
            endCodeElementIfPending();
            startNewElementIfNotYetStarted();
            inComments = true;
            pos += 2;

            if (parseUntilEndOfLineOrEndOfComment()) {
                return true;
            }
        }

        return false;
    }

    /**
     * End code element if pending.
     */
    private void endCodeElementIfPending() {
        if (inCodeElement) {
            addElement();
            startPos = pos;
            inCodeElement = false;
        }
    }

    /**
     * Parse until end of line or end of comment.
     *
     * @return true, if successful
     */
    private boolean parseUntilEndOfLineOrEndOfComment() {
        while (pos < lineLength) {
            currChar = line.codePointAt(pos);

            if (currChar == '*' && pos < lineLength - 1 && line.codePointAt(pos + 1) == '/') {
                pos += 2;
                addElement();
                startPos = -1;
                inComments = false;
                break;
            }

            pos++;
        }

        if (pos < lineLength) {
            currChar = line.codePointAt(pos);
            return false;
        }

        return true;
    }

    /**
     * Add final element.
     */
    private void addFinalElement() {
        String text = line.substring(startPos);
        addElement(text);
    }

    /**
     * Add element.
     */
    private void addElement() {
        String text = pos > 0 ? line.substring(startPos, pos) : line.substring(startPos);
        addElement(text);
    }

    /**
     * Add element.
     *
     * @param text
     *            the text
     */
    private void addElement(@NonNull String text) {
        ElementType type;

        if (inComments) {
            type = ElementType.COMMENT;
        } else if (inCodeElement) {
            type = ElementType.CODE;
        } else {
            type = ElementType.SEPARATOR;
        }

        LineElement newElement = new LineElement(type, text);

        if (initialElement == null) {
            initialElement = newElement;
        } else {
            assert currentElement != null;
            currentElement.setNext(newElement);
        }

        currentElement = newElement;
    }
}
