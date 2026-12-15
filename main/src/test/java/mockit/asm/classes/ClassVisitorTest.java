/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassVisitorTest.
 */
final class ClassVisitorTest {

    /**
     * The Class TestClassVisitor.
     */
    static class TestClassVisitor extends ClassVisitor {
        /**
         * Instantiates a new test class visitor.
         */
        TestClassVisitor() {
            super();
        }
    }

    /**
     * Instantiates a new class visitor test.
     */
    ClassVisitorTest() {
    }

    /**
     * Visit does nothing.
     */
    @Test
    void visitDoesNothing() {
        TestClassVisitor visitor = new TestClassVisitor();
        ClassInfo info = new ClassInfo();
        // Should not throw
        visitor.visit(52, 0, "java/lang/Object", info);
    }

    /**
     * Visit inner class does nothing.
     */
    @Test
    void visitInnerClassDoesNothing() {
        TestClassVisitor visitor = new TestClassVisitor();
        // Should not throw
        visitor.visitInnerClass("java/lang/Object$1", "java/lang/Object", null, 0);
    }

    /**
     * Visit field returns null.
     */
    @Test
    void visitFieldReturnsNull() {
        TestClassVisitor visitor = new TestClassVisitor();
        var result = visitor.visitField(0, "myField", "I", null, null);
        assertNull(result);
    }

    /**
     * Visit method returns null.
     */
    @Test
    void visitMethodReturnsNull() {
        TestClassVisitor visitor = new TestClassVisitor();
        var result = visitor.visitMethod(0, "myMethod", "()V", null, null);
        assertNull(result);
    }

    /**
     * To byte array returns null.
     */
    @Test
    void toByteArrayReturnsNull() {
        TestClassVisitor visitor = new TestClassVisitor();
        var result = visitor.toByteArray();
        assertNull(result);
    }
}
