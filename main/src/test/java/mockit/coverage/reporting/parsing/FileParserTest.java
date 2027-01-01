/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.reporting.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class FileParserTest.
 */
final class FileParserTest {
    /** The parser. */
    private final FileParser parser = new FileParser();

    /**
     * Instantiates a new file parser test.
     */
    FileParserTest() {
    }

    /**
     * Restores enclosing class and ignores class literals.
     */
    @Test
    void restoresEnclosingClassAndIgnoresClassLiterals() {
        parser.parseCurrentLine("class Outer");
        parser.parseCurrentLine("{");
        parser.parseCurrentLine("    static class Inner {");
        assertEquals("Inner", parser.getCurrentlyPendingClass());
        parser.parseCurrentLine("        Class<?> type = String.class;");
        assertEquals("Inner", parser.getCurrentlyPendingClass());
        parser.parseCurrentLine("    }");
        assertEquals("Outer", parser.getCurrentlyPendingClass());
        parser.parseCurrentLine("}");
        assertNull(parser.getCurrentlyPendingClass());
    }

    /**
     * Recognizes code after multiline and adjacent comments.
     */
    @Test
    void recognizesCodeAfterMultilineAndAdjacentComments() {
        assertFalse(parser.parseCurrentLine("   "));
        assertFalse(parser.parseCurrentLine("/* class Hidden {"));
        assertTrue(parser.lineParser.isInComments());
        assertTrue(parser.parseCurrentLine("} *//* next */class Visible {"));
        assertEquals("Visible", parser.getCurrentlyPendingClass());
        String division = "int ratio = a/b/* divisor */;// end";
        assertTrue(parser.parseCurrentLine(division));
        assertEquals(division, parser.lineParser.getInitialElement().toString());
        assertFalse(parser.lineParser.isInComments());
    }

    /**
     * Locates branch boundaries after nested calls and inside loops.
     */
    @Test
    void locatesBranchBoundariesAfterNestedCallsAndInsideLoops() {
        assertEquals("run", boundary("if (ready(value)) run();"));
        assertEquals("step", boundary("while (hasNext()) step();"));
        assertEquals(":", boundary("for (Item item : items) use(item);"));
        assertEquals(";", boundary("for (int i = 0; i < n; i++) next();").trim());
        assertEquals("||", boundary("return a || b;"));
        assertEquals("?", boundary("return a ? b : c;"));
    }

    /**
     * Boundary.
     *
     * @param line
     *            the line
     *
     * @return the string
     */
    private String boundary(String line) {
        parser.parseCurrentLine(line);
        LineElement first = parser.lineParser.getInitialElement();
        return first.findNextBranchingPoint().getText();
    }
}
