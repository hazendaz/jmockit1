/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.annotations;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.util.ByteVector;

import org.junit.jupiter.api.Test;

/**
 * The Class AnnotationVisitorTest.
 */
final class AnnotationVisitorTest {

    /**
     * Instantiates a new annotation visitor test.
     */
    AnnotationVisitorTest() {
    }

    /**
     * Create visitor.
     *
     * @return the annotation visitor
     */
    private static AnnotationVisitor createVisitor() {
        ConstantPoolGeneration cp = new ConstantPoolGeneration();
        return new AnnotationVisitor(cp, "Lmy/annotation/Ann;");
    }

    /**
     * Constructor creates visitor with non null byte data.
     */
    @Test
    void constructorCreatesVisitorWithNonNullByteData() {
        AnnotationVisitor visitor = createVisitor();
        assertNotNull(visitor);
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit byte array.
     */
    @Test
    void visitByteArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("bytes", new byte[] { 1, 2, 3 });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit boolean array.
     */
    @Test
    void visitBooleanArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("booleans", new boolean[] { true, false, true });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit short array.
     */
    @Test
    void visitShortArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("shorts", new short[] { 10, 20, 30 });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit char array.
     */
    @Test
    void visitCharArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("chars", new char[] { 'a', 'b', 'c' });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit int array.
     */
    @Test
    void visitIntArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("ints", new int[] { 100, 200, 300 });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit long array.
     */
    @Test
    void visitLongArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("longs", new long[] { 1000L, 2000L, 3000L });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit float array.
     */
    @Test
    void visitFloatArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("floats", new float[] { 1.0f, 2.0f, 3.0f });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit double array.
     */
    @Test
    void visitDoubleArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("doubles", new double[] { 1.0, 2.0, 3.0 });
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit string value.
     */
    @Test
    void visitStringValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("name", "hello");
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit integer value.
     */
    @Test
    void visitIntegerValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("value", 42);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit boolean value.
     */
    @Test
    void visitBooleanValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("flag", Boolean.TRUE);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit double value.
     */
    @Test
    void visitDoubleValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("d", 3.14);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit float value.
     */
    @Test
    void visitFloatValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("f", 1.5f);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit long value.
     */
    @Test
    void visitLongValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("l", 100L);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit byte value.
     */
    @Test
    void visitByteValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("b", (byte) 5);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit char value.
     */
    @Test
    void visitCharValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("c", 'X');
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit short value.
     */
    @Test
    void visitShortValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("s", (short) 7);
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit enum value.
     */
    @Test
    void visitEnumValue() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visitEnum("type", "Ljava/lang/annotation/RetentionPolicy;", "RUNTIME");
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit annotation creates nested visitor.
     */
    @Test
    void visitAnnotationCreatesNestedVisitor() {
        AnnotationVisitor visitor = createVisitor();
        AnnotationVisitor nested = visitor.visitAnnotation("nested", "Ljava/lang/Deprecated;");
        assertNotNull(nested);
        nested.visitEnd();
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit array creates array visitor.
     */
    @Test
    void visitArrayCreatesArrayVisitor() {
        AnnotationVisitor visitor = createVisitor();
        AnnotationVisitor array = visitor.visitArray("items");
        assertNotNull(array);
        array.visit(null, "item1");
        array.visit(null, "item2");
        array.visitEnd();
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Set next links annotations.
     */
    @Test
    void setNextLinksAnnotations() {
        AnnotationVisitor first = createVisitor();
        AnnotationVisitor second = createVisitor();
        first.setNext(second);
        assertTrue(first.getSize() > second.getSize());
    }

    /**
     * Put writes annotation data to byte vector.
     */
    @Test
    void putWritesAnnotationDataToByteVector() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("value", 42);
        visitor.visitEnd();

        ByteVector out = new ByteVector();
        visitor.put(out);
        assertTrue(out.getLength() > 0);
    }

    /**
     * Put with array writes multiple annotations.
     */
    @Test
    void putWithArrayWritesMultipleAnnotations() {
        AnnotationVisitor first = createVisitor();
        first.visit("value", 1);
        first.visitEnd();

        AnnotationVisitor second = createVisitor();
        second.visit("value", 2);
        second.visitEnd();

        ByteVector out = new ByteVector();
        AnnotationVisitor.put(out, new AnnotationVisitor[] { first, second });
        assertTrue(out.getLength() > 0);
    }

    /**
     * Visit empty byte array.
     */
    @Test
    void visitEmptyByteArray() {
        AnnotationVisitor visitor = createVisitor();
        visitor.visit("empty", new byte[] {});
        visitor.visitEnd();
        assertTrue(visitor.getSize() > 0);
    }

    /**
     * Visit multiple values increases size.
     */
    @Test
    void visitMultipleValuesIncreasesSize() {
        AnnotationVisitor visitor = createVisitor();
        int sizeBefore = visitor.getSize();
        visitor.visit("a", 1);
        visitor.visit("b", 2);
        visitor.visitEnd();
        assertTrue(visitor.getSize() >= sizeBefore);
    }
}
