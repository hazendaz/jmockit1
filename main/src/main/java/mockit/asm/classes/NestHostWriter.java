/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import mockit.asm.constantPool.AttributeWriter;
import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;

/**
 * The Class NestHostWriter.
 */
final class NestHostWriter extends AttributeWriter {
    /** The host class name index. */
    @NonNegative
    private final int hostClassNameIndex;

    /**
     * Instantiates a new nest host writer.
     *
     * @param cp
     *            the cp
     * @param hostClassName
     *            the host class name
     */
    NestHostWriter(@NonNull ConstantPoolGeneration cp, @NonNull String hostClassName) {
        super(cp, "NestHost");
        hostClassNameIndex = cp.newClass(hostClassName);
    }

    @NonNegative
    @Override
    public int getSize() {
        return 8;
    }

    @Override
    public void put(@NonNull ByteVector out) {
        super.put(out);
        out.putShort(hostClassNameIndex);
    }
}
