/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.jvmConstants;

import static mockit.asm.jvmConstants.ClassVersion.V5;

/**
 * Defines the JVM and ASM-specific access flags for classes, fields, methods, and method parameters.
 */
public final class Access {
    // Constants for standard JVM access flags.
    /** The public. */
    public static final int PUBLIC = 0x0001; // class, field, method
    /** The private. */
    @SuppressWarnings("unused")
    public static final int PRIVATE = 0x0002; // class, field, method
    /** The protected. */
    public static final int PROTECTED = 0x0004; // class, field, method
    /** The static. */
    public static final int STATIC = 0x0008; // field, method
    /** The final. */
    public static final int FINAL = 0x0010; // class, field, method, parameter
    /** The super. */
    public static final int SUPER = 0x0020; // class (also, a SYNCHRONIZED method)
    /** The bridge. */
    public static final int BRIDGE = 0x0040; // method (also, a VOLATILE field)
    /** The varargs. */
    public static final int VARARGS = 0x0080; // method (also, a TRANSIENT field)
    /** The native. */
    public static final int NATIVE = 0x0100; // method
    /** The interface. */
    public static final int INTERFACE = 0x0200; // class
    /** The abstract. */
    public static final int ABSTRACT = 0x0400; // class, method
    /** The synthetic. */
    public static final int SYNTHETIC = 0x1000; // class, field, method, parameter
    /** The annotation. */
    public static final int ANNOTATION = 0x2000; // class
    /** The enum. */
    public static final int ENUM = 0x4000; // class(?) field inner

    // Constants for pseudo access flags.
    /** The deprecated. */
    private static final int DEPRECATED = 0x20000; // class, field, method
    /** The constructor. */
    public static final int CONSTRUCTOR = 0x80000; // method

    // Other constants /////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * To distinguish between the synthetic attribute and the synthetic access flag.
     */
    private static final int SYNTHETIC_ATTRIBUTE = 0x40000; // class, field, method

    /**
     * Factor to convert from SYNTHETIC_ATTRIBUTE to SYNTHETIC.
     */
    private static final int TO_SYNTHETIC = SYNTHETIC_ATTRIBUTE / SYNTHETIC;

    // Helper methods //////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Instantiates a new access.
     */
    private Access() {
    }

    /**
     * Is deprecated.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    public static boolean isDeprecated(int access) {
        return (access & DEPRECATED) != 0;
    }

    /**
     * Is synthetic.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    public static boolean isSynthetic(int access) {
        return (access & SYNTHETIC) != 0;
    }

    /**
     * Is synthetic.
     *
     * @param access
     *            the access
     * @param classVersion
     *            the class version
     *
     * @return true, if successful
     */
    public static boolean isSynthetic(int access, int classVersion) {
        return isSynthetic(access) && ((access & SYNTHETIC_ATTRIBUTE) != 0 || classVersion < V5);
    }

    /**
     * Is constructor.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    public static boolean isConstructor(int access) {
        return (access & CONSTRUCTOR) != 0;
    }

    /**
     * Compute flag.
     *
     * @param access
     *            the access
     * @param baseMask
     *            the base mask
     *
     * @return the int
     */
    public static int computeFlag(int access, int baseMask) {
        int mask = baseMask | DEPRECATED | SYNTHETIC_ATTRIBUTE | (access & SYNTHETIC_ATTRIBUTE) / TO_SYNTHETIC;
        return access & ~mask;
    }

    /**
     * As deprecated.
     *
     * @param access
     *            the access
     *
     * @return the int
     */
    public static int asDeprecated(int access) {
        return access | DEPRECATED;
    }

    /**
     * As synthetic.
     *
     * @param access
     *            the access
     *
     * @return the int
     */
    public static int asSynthetic(int access) {
        return access | SYNTHETIC | SYNTHETIC_ATTRIBUTE;
    }
}
