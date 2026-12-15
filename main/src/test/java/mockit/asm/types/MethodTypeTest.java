/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * The Class MethodTypeTest.
 */
final class MethodTypeTest {

    /**
     * Instantiates a new method type test.
     */
    MethodTypeTest() {
    }

    /**
     * Create from method descriptor.
     */
    @Test
    void createFromMethodDescriptor() {
        MethodType type = MethodType.create("(Ljava/lang/String;I)V");
        assertNotNull(type);
    }

    /**
     * Gets the internal name.
     */
    @Test
    void getInternalName() {
        MethodType type = MethodType.create("(I)V");
        assertEquals("(I)V", type.getInternalName());
    }

    /**
     * Gets the class name throws.
     */
    @Test
    void getClassNameThrows() {
        MethodType type = MethodType.create("(I)V");
        assertThrows(UnsupportedOperationException.class, type::getClassName);
    }

    /**
     * Gets the size throws.
     */
    @Test
    void getSizeThrows() {
        MethodType type = MethodType.create("(I)V");
        assertThrows(UnsupportedOperationException.class, type::getSize);
    }

    /**
     * Gets the opcode throws.
     */
    @Test
    void getOpcodeThrows() {
        MethodType type = MethodType.create("(I)V");
        assertThrows(UnsupportedOperationException.class, () -> type.getOpcode(0));
    }
}
