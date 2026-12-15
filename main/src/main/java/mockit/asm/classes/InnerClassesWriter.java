/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.asm.constantPool.AttributeWriter;
import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class InnerClassesWriter.
 */
final class InnerClassesWriter extends AttributeWriter {
    /** The inner classes. */
    @NonNull
    private final ByteVector innerClasses;
    /** The inner classes count. */
    @NonNegative
    private int innerClassesCount;

    /**
     * Instantiates a new inner classes writer.
     *
     * @param cp
     *            the cp
     */
    InnerClassesWriter(@NonNull ConstantPoolGeneration cp) {
        super(cp, "InnerClasses");
        innerClasses = new ByteVector();
    }

    /**
     * Add.
     *
     * @param name
     *            the name
     * @param outerName
     *            the outer name
     * @param innerName
     *            the inner name
     * @param access
     *            the access
     */
    void add(@NonNull String name, @Nullable String outerName, @Nullable String innerName, int access) {
        innerClasses.putShort(cp.newClass(name));
        innerClasses.putShort(outerName == null ? 0 : cp.newClass(outerName));
        innerClasses.putShort(innerName == null ? 0 : cp.newUTF8(innerName));
        innerClasses.putShort(access);
        innerClassesCount++;
    }

    @NonNegative
    @Override
    public int getSize() {
        return 8 + innerClasses.getLength();
    }

    @Override
    public void put(@NonNull ByteVector out) {
        put(out, 2 + innerClasses.getLength());
        out.putShort(innerClassesCount);
        out.putByteVector(innerClasses);
    }
}
