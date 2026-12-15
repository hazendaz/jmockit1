/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.jvmConstants;

/**
 * Types for the argument of a NEWARRAY instruction.
 */
public interface ArrayElementType {
    /** The boolean. */
    int BOOLEAN = 4;
    /** The char. */
    int CHAR = 5;
    /** The float. */
    int FLOAT = 6;
    /** The double. */
    int DOUBLE = 7;
    /** The byte. */
    int BYTE = 8;
    /** The short. */
    int SHORT = 9;
    /** The int. */
    int INT = 10;
    /** The long. */
    int LONG = 11;
}
