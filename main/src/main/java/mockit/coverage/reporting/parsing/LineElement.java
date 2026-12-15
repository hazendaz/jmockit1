/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.parsing;

import static java.util.Arrays.asList;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

/**
 * The Class LineElement.
 */
public final class LineElement implements Iterable<LineElement> {
    /** The conditional operators. */
    private static final List<String> CONDITIONAL_OPERATORS = asList("||", "&&", ":", "else", "?");
    /** The open tag. */
    private static final Pattern OPEN_TAG = Pattern.compile("<");
    /** The last element reached. */
    private static final NoSuchElementException LAST_ELEMENT_REACHED = new NoSuchElementException();

    /**
     * The Enum ElementType.
     */
    enum ElementType {
        /** The code. */
        CODE,
        /** The comment. */
        COMMENT,
        /** The separator. */
        SEPARATOR
    }

    /**
     * The Enum ConditionalStatement.
     */
    enum ConditionalStatement {
        /** The if. */
        IF("if"),
        /** The for. */
        FOR("for"),
        /** The while. */
        WHILE("while");

        /** The keyword. */
        @NonNull
        private final String keyword;

        /**
         * Instantiates a new conditional statement.
         *
         * @param keyword
         *            the keyword
         */
        ConditionalStatement(@NonNull String keyword) {
            this.keyword = keyword;
        }

        /**
         * Find.
         *
         * @param keyword
         *            the keyword
         *
         * @return the conditional statement
         */
        @Nullable
        static ConditionalStatement find(@NonNull String keyword) {
            for (ConditionalStatement statement : values()) {
                if (statement.keyword.equals(keyword)) {
                    return statement;
                }
            }

            return null;
        }
    }

    /** The type. */
    @NonNull
    private final ElementType type;
    /** The text. */
    @NonNull
    private final String text;
    /** The opening tag. */
    @Nullable
    private String openingTag;
    /** The closing tag. */
    @Nullable
    private String closingTag;
    /** The next. */
    @Nullable
    private LineElement next;

    /** The conditional statement. */
    @Nullable
    private ConditionalStatement conditionalStatement;
    /** The parentheses balance. */
    private int parenthesesBalance;

    /**
     * Instantiates a new line element.
     *
     * @param type
     *            the type
     * @param text
     *            the text
     */
    LineElement(@NonNull ElementType type, @NonNull String text) {
        this.type = type;
        this.text = OPEN_TAG.matcher(text).replaceAll("&lt;");
    }

    /**
     * Checks if is code.
     *
     * @return true, if successful
     */
    public boolean isCode() {
        return type == ElementType.CODE;
    }

    /**
     * Checks if is comment.
     *
     * @return true, if successful
     */
    public boolean isComment() {
        return type == ElementType.COMMENT;
    }

    /**
     * Is keyword.
     *
     * @param keyword
     *            the keyword
     *
     * @return true, if successful
     */
    public boolean isKeyword(@NonNull String keyword) {
        return isCode() && text.equals(keyword);
    }

    /**
     * Checks if is dot separator.
     *
     * @return true, if successful
     */
    boolean isDotSeparator() {
        return type == ElementType.SEPARATOR && text.charAt(0) == '.';
    }

    /**
     * Gets the text.
     *
     * @return the text
     */
    @NonNull
    public String getText() {
        return text;
    }

    /**
     * Gets the next.
     *
     * @return the next
     */
    @Nullable
    public LineElement getNext() {
        return next;
    }

    /**
     * Sets the next.
     *
     * @param next
     *            the next
     */
    void setNext(@Nullable LineElement next) {
        this.next = next;
    }

    /**
     * Gets the next code element.
     *
     * @return the next code element
     */
    @Nullable
    public LineElement getNextCodeElement() {
        if (next != null) {
            for (LineElement element : next) {
                if (element.isCode()) {
                    return element;
                }
            }
        }

        return null;
    }

    /**
     * Wrap text.
     *
     * @param desiredOpeningTag
     *            the desired opening tag
     * @param desiredClosingTag
     *            the desired closing tag
     */
    public void wrapText(@NonNull String desiredOpeningTag, @NonNull String desiredClosingTag) {
        openingTag = desiredOpeningTag;
        closingTag = desiredClosingTag;
    }

    /**
     * Append until next code element.
     *
     * @param line
     *            the line
     *
     * @return the line element
     */
    @Nullable
    public LineElement appendUntilNextCodeElement(@NonNull StringBuilder line) {
        LineElement element = this;

        while (!element.isCode()) {
            element.appendText(line);
            element = element.next;

            if (element == null) {
                break;
            }

            copyConditionalTrackingState(element);
        }

        return element;
    }

    /**
     * Copy conditional tracking state.
     *
     * @param destination
     *            the destination
     */
    private void copyConditionalTrackingState(@NonNull LineElement destination) {
        destination.conditionalStatement = conditionalStatement;
        destination.parenthesesBalance = parenthesesBalance;
    }

    /**
     * Append text.
     *
     * @param line
     *            the line
     */
    private void appendText(@NonNull StringBuilder line) {
        if (openingTag == null) {
            line.append(text);
        } else {
            line.append(openingTag).append(text).append(closingTag);
        }
    }

    /**
     * Find next branching point.
     *
     * @return the line element
     */
    @Nullable
    public LineElement findNextBranchingPoint() {
        if (conditionalStatement == null) {
            conditionalStatement = ConditionalStatement.find(text);
        }

        if (isBranchingElement()) {
            if (next != null) {
                copyConditionalTrackingState(next);
            }

            return this;
        }

        if (conditionalStatement != null) {
            int balance = getParenthesisBalance();
            parenthesesBalance += balance;

            if (balance != 0 && parenthesesBalance == 0) {
                return next;
            }
        }

        if (next == null) {
            return null;
        }

        copyConditionalTrackingState(next);

        // noinspection TailRecursion
        return next.findNextBranchingPoint();
    }

    /**
     * Checks if is branching element.
     *
     * @return true, if successful
     */
    public boolean isBranchingElement() {
        if (conditionalStatement == ConditionalStatement.FOR) {
            int p = text.indexOf(':');

            if (p < 0) {
                p = text.indexOf(';');
            }

            return p >= 0 && text.trim().length() == 1;
        }

        return CONDITIONAL_OPERATORS.contains(text);
    }

    /**
     * Gets the parenthesis balance.
     *
     * @return the parenthesis balance
     */
    private int getParenthesisBalance() {
        int balance = 0;
        int p = text.indexOf('(');

        while (p >= 0) {
            balance++;
            p = text.indexOf('(', p + 1);
        }

        int q = text.indexOf(')');

        while (q >= 0) {
            balance--;
            q = text.indexOf(')', q + 1);
        }

        return balance;
    }

    /**
     * Find word.
     *
     * @param word
     *            the word
     *
     * @return the line element
     */
    @Nullable
    public LineElement findWord(@NonNull String word) {
        for (LineElement element : this) {
            if (element.isCode() && word.equals(element.text)) {
                return element;
            }
        }

        return null;
    }

    /**
     * Gets the brace balance until end of line.
     *
     * @return the brace balance until end of line
     */
    int getBraceBalanceUntilEndOfLine() {
        int balance = 0;

        for (LineElement element : this) {
            balance += element.getBraceBalance();
        }

        return balance;
    }

    /**
     * Gets the brace balance.
     *
     * @return the brace balance
     */
    private int getBraceBalance() {
        if (isCode() && text.length() == 1) {
            char c = text.charAt(0);

            if (c == '{') {
                return 1;
            }
            if (c == '}') {
                return -1;
            }
        }

        return 0;
    }

    /**
     * Append all before.
     *
     * @param line
     *            the line
     * @param elementToStopBefore
     *            the element to stop before
     */
    public void appendAllBefore(@NonNull StringBuilder line, @Nullable LineElement elementToStopBefore) {
        LineElement elementToPrint = this;

        do {
            elementToPrint.appendText(line);
            elementToPrint = elementToPrint.next;
        } while (elementToPrint != null && elementToPrint != elementToStopBefore);
    }

    @NonNull
    @Override
    public Iterator<LineElement> iterator() {
        return new Iterator<>() {
            /** The current. */
            @Nullable
            private LineElement current = LineElement.this;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @NonNull
            @Override
            public LineElement next() {
                if (current == null) {
                    throw LAST_ELEMENT_REACHED;
                }

                LineElement nextElement = current;
                current = current.next;

                return nextElement;
            }

            @Override
            public void remove() {
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder line = new StringBuilder(200);

        for (LineElement element : this) {
            element.appendText(line);
        }

        return line.toString();
    }
}
