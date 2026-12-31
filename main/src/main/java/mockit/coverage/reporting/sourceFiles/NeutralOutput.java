/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.sourceFiles;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.io.PrintWriter;

import mockit.coverage.reporting.parsing.LineElement;
import mockit.coverage.reporting.parsing.LineParser;

/**
 * The Class NeutralOutput.
 */
final class NeutralOutput {
    /** The output. */
    @NonNull
    private final PrintWriter output;
    /** The previous line in imports. */
    private boolean previousLineInImports;
    /** The previous line in comments. */
    private boolean previousLineInComments;
    /** The line indentation. */
    @Nullable
    private String lineIndentation;
    /** The blank lines pending. */
    private boolean blankLinesPending;

    /**
     * Instantiates a new neutral output.
     *
     * @param output
     *            the output
     */
    NeutralOutput(@NonNull PrintWriter output) {
        this.output = output;
    }

    /**
     * Write line without coverage info.
     *
     * @param lineParser
     *            the line parser
     *
     * @return true, if successful
     */
    boolean writeLineWithoutCoverageInfo(@NonNull LineParser lineParser) {
        if (previousLineInComments || !previousLineInImports) {
            if (writeLineInComments(lineParser) || writeLineInImports(lineParser)) {
                return true;
            }
        } else if (writeLineInImports(lineParser) || writeLineInComments(lineParser)) {
            return true;
        }

        if (lineParser.isBlankLine()) {
            blankLinesPending = true;
            return true;
        }

        writeBlankLineIfPending();
        return false;
    }

    /**
     * Write line in comments.
     *
     * @param lineParser
     *            the line parser
     *
     * @return true, if successful
     */
    private boolean writeLineInComments(@NonNull LineParser lineParser) {
        LineElement initialElement = lineParser.getInitialElement();

        if (lineParser.isInComments()
                || (previousLineInComments && initialElement.isComment() && initialElement.getNext() == null)) {
            String lineText = initialElement.toString();

            if (previousLineInComments) {
                output.println();
            } else {
                writeOpeningForCollapsibleBlockOfLines();
                output.write("      <td class='cm' onclick='shLns(this)'><div>");
                extractLineIndentation(lineText);
                previousLineInComments = true;
            }

            output.write(lineText);
            return true;
        }
        if (previousLineInComments) {
            output.append("</div><span>").append(lineIndentation).println("/*...*/</span></td>");
            output.println("    </tr>");
            previousLineInComments = false;
        }

        return false;
    }

    /**
     * Write opening for collapsible block of lines.
     */
    private void writeOpeningForCollapsibleBlockOfLines() {
        writeBlankLineIfPending();
        output.println("    <tr>");
        output.println("      <td></td><td></td>");
    }

    /**
     * Write blank line if pending.
     */
    private void writeBlankLineIfPending() {
        if (blankLinesPending) {
            output.println("    <tr><td></td><td></td><td></td></tr>");
            blankLinesPending = false;
        }
    }

    /**
     * Extract line indentation.
     *
     * @param lineText
     *            the line text
     */
    private void extractLineIndentation(@NonNull String lineText) {
        int indentationSize = 0;

        for (int i = 0; i < lineText.length(); i++, indentationSize++) {
            if (lineText.charAt(i) > ' ') {
                break;
            }
        }

        lineIndentation = lineText.substring(0, indentationSize);
    }

    /**
     * Write line in imports.
     *
     * @param lineParser
     *            the line parser
     *
     * @return true, if successful
     */
    private boolean writeLineInImports(@NonNull LineParser lineParser) {
        LineElement initialElement = lineParser.getInitialElement();
        boolean isImport = initialElement.isKeyword("import");

        if ((!previousLineInImports && isImport) || (previousLineInImports && (isImport || lineParser.isBlankLine()))) {
            String lineText = initialElement.toString();

            if (previousLineInImports) {
                output.println();
                blankLinesPending = !isImport;
            } else {
                writeOpeningForCollapsibleBlockOfLines();
                output.write("      <td><pre class='ims pp' onclick='shLns(this)'><div>");
                previousLineInImports = true;
            }

            output.write(lineText);
            return true;
        }
        if (previousLineInImports) {
            output.println("</div><span>import ...</span></pre></td>");
            output.println("    </tr>");
            previousLineInImports = false;
        }

        return false;
    }
}
