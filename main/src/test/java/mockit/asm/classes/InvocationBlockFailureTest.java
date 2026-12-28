/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import mockit.Expectations;
import mockit.internal.ClassFile;
import mockit.internal.expectations.transformation.ExpectationsTransformer;

import org.junit.jupiter.api.Test;

/**
 * The Class InvocationBlockFailureTest.
 */
final class InvocationBlockFailureTest {
    /**
     * The Class Block$1.
     */
    static final class Block$1 extends Expectations {

        /**
         * Instantiates a new block 1.
         */
        Block$1() {
        }
    }

    /**
     * Instantiates a new invocation block failure test.
     */
    InvocationBlockFailureTest() {
    }

    /**
     * Failed transformation stops the block before recording.
     */
    @Test
    void failedTransformationStopsTheBlockBeforeRecording() {
        Class<?> type = Block$1.class;
        byte[] bytes = ClassFile.readBytesFromClassFile(type);
        // Keep the superclass readable but truncate the body the modifier needs.
        byte[] truncated = Arrays.copyOf(bytes, new ClassReader(bytes).header + 6);
        ExpectationsTransformer transformer = new ExpectationsTransformer();
        String name = type.getName().replace('.', '/');
        assertNull(transformer.transform(type.getClassLoader(), name, null, type.getProtectionDomain(), truncated));
        IllegalStateException failure = assertThrows(IllegalStateException.class, Block$1::new);
        assertTrue(failure.getMessage().contains(type.getName()));
    }
}
