/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package integration.tests.loops;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;

/**
 * The Class ForStatements.
 */
public class ForStatements {
    /**
     * Instantiates a new for statements.
     */
    public ForStatements() {
    }

    /**
     * For in separate lines.
     */
    void forInSeparateLines() {
        for (int i = 0; i < 2; i++) {
            System.gc();
        }
    }

    /**
     * For in single line.
     *
     * @param i
     *            the i
     */
    void forInSingleLine(int i) {
        // @formatter:off
        for (; i < 2; i++) { System.gc(); }
        // @formatter:on
    }

    /**
     * For each array element.
     *
     * @param values
     *            the values
     *
     * @return the int
     */
    int forEachArrayElement(int... values) {
        int sum = 0;

        for (int value : values) {
            sum += value;
        }

        return sum;
    }

    /**
     * For each collection element.
     *
     * @param values
     *            the values
     *
     * @return the string
     */
    String forEachCollectionElement(List<String> values) {
        StringBuilder result = new StringBuilder();

        for (String value : values) {
            result.append(value);
        }

        return result.toString();
    }

    /**
     * For using iterator.
     *
     * @param values
     *            the values
     */
    void forUsingIterator(Collection<? extends Number> values) {
        for (Iterator<? extends Number> itr = values.iterator(); itr.hasNext();) {
            Number value = itr.next();

            if (value.intValue() == 0) {
                itr.remove();
            }
        }
    }

    /**
     * For with break and continue.
     *
     * @param i
     *            the i
     *
     * @return the int
     */
    int forWithBreakAndContinue(int i) {
        for (; i < 2; i++) {
            if (i == 1) {
                i = 3;
                continue;
            }

            if (i < 0) {
                break;
            }
        }

        return i;
    }

    /**
     * Nested for.
     *
     * @param list
     *            the list
     */
    void nestedFor(List<Integer> list) {
        for (Integer i : list) {
            for (int j = 0; j < i; j++) {
                i++;
            }
        }
    }

    /**
     * For with nested if which returns.
     *
     * @param valueToSearch
     *            the value to search
     * @param values
     *            the values
     *
     * @return true, if successful
     */
    boolean forWithNestedIfWhichReturns(int valueToSearch, int... values) {
        for (int value : values) {
            if (value == valueToSearch) {
                return true;
            }
        }

        return false;
    }
}
