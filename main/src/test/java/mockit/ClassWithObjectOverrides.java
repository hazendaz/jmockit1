/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static mockit.internal.util.Utilities.sameInstance;

/**
 * The Class ClassWithObjectOverrides.
 */
public final class ClassWithObjectOverrides implements Cloneable {

    /** The text. */
    private final StringBuilder text;

    /**
     * Instantiates a new class with object overrides.
     *
     * @param text
     *            the text
     */
    public ClassWithObjectOverrides(String text) {
        this.text = new StringBuilder(text);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ClassWithObjectOverrides && sameInstance(text, ((ClassWithObjectOverrides) o).text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text.toString();
    }

    @SuppressWarnings({ "FinalizeDeclaration", "deprecation", "removal", "Finalize" })
    @Override
    protected void finalize() throws Throwable {
        super.finalize();
        text.setLength(0);
    }

    @Override
    public ClassWithObjectOverrides clone() {
        try {
            return (ClassWithObjectOverrides) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    /**
     * Gets the int value.
     *
     * @return the int value
     */
    int getIntValue() {
        return -1;
    }

    /**
     * Do something.
     */
    @SuppressWarnings("DoNotCallSuggester")
    void doSomething() {
        throw new RuntimeException();
    }

    /**
     * Do something.
     *
     * @param arg
     *            the arg
     *
     * @return the int
     */
    int doSomething(Object arg) {
        return arg.hashCode();
    }
}
