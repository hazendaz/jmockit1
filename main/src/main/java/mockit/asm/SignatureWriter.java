/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm;

import mockit.asm.constantPool.AttributeWriter;
import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.util.ByteVector;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;

/**
 * The Class SignatureWriter.
 */
public final class SignatureWriter extends AttributeWriter {
    /** The signature index. */
    @NonNegative
    private final int signatureIndex;

    /**
     * Instantiates a new signature writer.
     *
     * @param cp
     *            the cp
     * @param signature
     *            the signature
     */
    public SignatureWriter(@NonNull ConstantPoolGeneration cp, @NonNull String signature) {
        super(cp, "Signature");
        signatureIndex = cp.newUTF8(signature);
    }

    @NonNegative
    @Override
    public int getSize() {
        return 8;
    }

    @Override
    public void put(@NonNull ByteVector out) {
        super.put(out);
        out.putShort(signatureIndex);
    }
}
