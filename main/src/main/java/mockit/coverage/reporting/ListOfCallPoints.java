/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;
import java.util.regex.Pattern;

import mockit.coverage.CallPoint;

/**
 * The Class ListOfCallPoints.
 */
public final class ListOfCallPoints {
    /** The eol. */
    @NonNull
    private static final String EOL = System.lineSeparator();
    /** The less than char. */
    private static final Pattern LESS_THAN_CHAR = Pattern.compile("<");

    /** The content. */
    @NonNull
    private final StringBuilder content;

    /**
     * Instantiates a new list of call points.
     */
    public ListOfCallPoints() {
        content = new StringBuilder(100);
    }

    /**
     * Insert list of call points.
     *
     * @param callPoints
     *            the call points
     */
    public void insertListOfCallPoints(@Nullable List<CallPoint> callPoints) {
        if (content.length() == 0) {
            content.append(EOL).append("      ");
        }

        content.append("  <ol style='display:none'>");

        if (callPoints == null) {
            content.append("</ol>").append(EOL).append("      ");
            return;
        }

        content.append(EOL);

        CallPoint currentCP = callPoints.get(0);
        appendTestMethod(currentCP.getStackTraceElement());
        appendRepetitionCountIfNeeded(currentCP);

        for (int i = 1, n = callPoints.size(); i < n; i++) {
            CallPoint nextCP = callPoints.get(i);
            StackTraceElement ste = nextCP.getStackTraceElement();

            if (nextCP.isSameTestMethod(currentCP)) {
                content.append(", ").append(ste.getLineNumber());
            } else {
                content.append("</li>").append(EOL);
                appendTestMethod(ste);
            }

            appendRepetitionCountIfNeeded(nextCP);
            currentCP = nextCP;
        }

        content.append("</li>").append(EOL).append("        </ol>").append(EOL).append("      ");
    }

    /**
     * Append test method.
     *
     * @param current
     *            the current
     */
    private void appendTestMethod(@NonNull StackTraceElement current) {
        content.append("          <li>");
        content.append(current.getClassName()).append('#');
        content.append(LESS_THAN_CHAR.matcher(current.getMethodName()).replaceFirst("&lt;")).append(": ");
        content.append(current.getLineNumber());
    }

    /**
     * Append repetition count if needed.
     *
     * @param callPoint
     *            the call point
     */
    private void appendRepetitionCountIfNeeded(@NonNull CallPoint callPoint) {
        int repetitionCount = callPoint.getRepetitionCount();

        if (repetitionCount > 0) {
            content.append('x').append(1 + repetitionCount);
        }
    }

    /**
     * Gets the contents.
     *
     * @return the contents
     */
    @NonNull
    public String getContents() {
        String result = content.toString();
        content.setLength(0);
        return result;
    }
}
