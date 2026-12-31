/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * A Java field or method type. This class can be used to make it easier to manipulate type and method descriptors.
 */
@SuppressWarnings("ClassReferencesSubclass")
public abstract class JavaType {
    /** The no args. */
    private static final JavaType[] NO_ARGS = {};

    /**
     * The length of the internal name of this Java type.
     */
    @NonNegative
    final int len;

    /**
     * Constructs a Java type.
     *
     * @param len
     *            the length of this descriptor.
     */
    JavaType(@NonNegative int len) {
        this.len = len;
    }

    /**
     * Returns the Java type corresponding to the given type descriptor.
     *
     * @param typeDescriptor
     *            a field or method type descriptor.
     *
     * @return the java type
     */
    @NonNull
    public static JavaType getType(@NonNull String typeDescriptor) {
        return getType(typeDescriptor.toCharArray(), 0);
    }

    /**
     * Returns the Java types corresponding to the argument types of the given method descriptor.
     *
     * @param methodDescriptor
     *            the method descriptor
     *
     * @return the java type[]
     */
    @NonNull
    public static JavaType[] getArgumentTypes(@NonNull String methodDescriptor) {
        int argCount = 0;
        int offset = 1;
        while (methodDescriptor.charAt(offset) != ')') {
            argCount++;
            offset = nextArgumentOffset(methodDescriptor, offset);
        }
        if (argCount == 0) {
            return NO_ARGS;
        }

        char[] buf = methodDescriptor.toCharArray();
        JavaType[] argTypes = new JavaType[argCount];
        offset = 1;

        for (int i = 0; i < argCount; i++) {
            JavaType argType = getType(buf, offset);
            argTypes[i] = argType;
            offset += argType.len + (argType instanceof ObjectType ? 2 : 0);
        }

        return argTypes;
    }

    /**
     * Returns the Java type corresponding to the return type of the given method descriptor.
     *
     * @param methodDescriptor
     *            the method descriptor
     *
     * @return the java type
     */
    @NonNull
    public static JavaType getReturnType(@NonNull String methodDescriptor) {
        char[] buf = methodDescriptor.toCharArray();
        return getType(buf, methodDescriptor.indexOf(')') + 1);
    }

    /**
     * Computes the JVM slot counts without allocating argument types.
     *
     * @param desc
     *            the method descriptor
     *
     * @return the argument slots including the receiver in the upper bits and the return slots in the low two bits
     */
    public static int getArgumentsAndReturnSizes(@NonNull String desc) {
        int argumentSlots = 1;
        int offset = 1;
        while (desc.charAt(offset) != ')') {
            // Arrays occupy one reference slot, even when their elements are long or double.
            argumentSlots += isDoubleSizePrimitiveType(desc.charAt(offset)) ? 2 : 1;
            offset = nextArgumentOffset(desc, offset);
        }

        char result = desc.charAt(offset + 1);
        int returnSlots = result == 'V' ? 0 : isDoubleSizePrimitiveType(result) ? 2 : 1;
        return argumentSlots << 2 | returnSlots;
    }

    /**
     * Advances past one argument in an erased JVM descriptor. Generic signatures have their own type arguments.
     *
     * @param desc
     *            the method descriptor
     * @param offset
     *            the start of the argument
     *
     * @return the start of the next argument or the closing parenthesis
     */
    @NonNegative
    private static int nextArgumentOffset(@NonNull String desc, @NonNegative int offset) {
        int element = offset + getArrayDimensions(desc, offset);
        if (desc.charAt(element) != 'L') {
            return element + 1;
        }

        int end = desc.indexOf(';', element);
        if (end < 0) {
            throw new IllegalArgumentException("Unterminated object type in " + desc);
        }
        return end + 1;
    }

    /**
     * Counts the array prefix shared by JVM descriptors and generic signatures.
     *
     * @param descriptor
     *            a descriptor or signature containing the type
     * @param offset
     *            the start of the type
     *
     * @return the number of dimensions, or zero for a scalar
     */
    @NonNegative
    public static int getArrayDimensions(@NonNull String descriptor, @NonNegative int offset) {
        int element = offset;
        while (descriptor.charAt(element) == '[') {
            element++;
        }
        return element - offset;
    }

    /**
     * Checks whether a primitive value occupies two JVM slots.
     *
     * @param typeCode
     *            the first character of the type descriptor
     *
     * @return true for long or double
     */
    private static boolean isDoubleSizePrimitiveType(char typeCode) {
        return typeCode == 'D' || typeCode == 'J';
    }

    /**
     * Returns the Java type corresponding to the given type descriptor. For method descriptors, <code>buf</code> is
     * supposed to contain nothing more than the descriptor itself.
     *
     * @param buf
     *            a buffer containing a type descriptor.
     * @param off
     *            the offset of this descriptor in the previous buffer.
     *
     * @return the java type
     */
    @NonNull
    static JavaType getType(@NonNull char[] buf, @NonNegative int off) {
        PrimitiveType primitiveType = PrimitiveType.getPrimitiveType(buf[off]);

        if (primitiveType != null) {
            return primitiveType;
        }

        return ReferenceType.getReferenceType(buf, off);
    }

    /**
     * Returns the binary name of the class corresponding to this type. This method must not be used on method types.
     *
     * @return the class name
     */
    @NonNull
    public abstract String getClassName();

    // ------------------------------------------------------------------------
    // Conversion to type descriptors
    // ------------------------------------------------------------------------

    /**
     * Returns the descriptor corresponding to this Java type.
     *
     * @return the descriptor
     */
    @NonNull
    public final String getDescriptor() {
        StringBuilder buf = new StringBuilder();
        getDescriptor(buf);
        return buf.toString();
    }

    /**
     * Appends the descriptor corresponding to this Java type to the given string buffer.
     *
     * @param typeDesc
     *            the string builder to which the descriptor must be appended
     */
    abstract void getDescriptor(@NonNull StringBuilder typeDesc);

    // -------------------------------------------------------------------------------------------------------
    // Direct conversion from classes to type descriptors, and vice-versa, without intermediate JavaType objects
    // -------------------------------------------------------------------------------------------------------

    /**
     * Returns the internal name of the given class. The internal name of a class is its fully qualified name, as
     * returned by Class.getName(), where '.' are replaced by '/'.
     *
     * @param aClass
     *            an object or array class
     *
     * @return the string
     */
    @NonNull
    public static String getInternalName(@NonNull Class<?> aClass) {
        return aClass.getName().replace('.', '/');
    }

    /**
     * Returns the descriptor corresponding to the given constructor.
     *
     * @param constructor
     *            the constructor
     *
     * @return the string
     */
    @NonNull
    public static String getConstructorDescriptor(@NonNull Constructor<?> constructor) {
        StringBuilder buf = getMemberDescriptor(constructor.getParameterTypes());
        buf.append('V');
        return buf.toString();
    }

    /**
     * Get member descriptor.
     *
     * @param parameterTypes
     *            the parameter types
     *
     * @return the string builder
     */
    @NonNull
    private static StringBuilder getMemberDescriptor(@NonNull Class<?>[] parameterTypes) {
        StringBuilder buf = new StringBuilder();
        buf.append('(');

        for (Class<?> parameterType : parameterTypes) {
            getDescriptor(buf, parameterType);
        }

        buf.append(')');
        return buf;
    }

    /**
     * Returns the descriptor corresponding to the given method.
     *
     * @param method
     *            the method
     *
     * @return the string
     */
    @NonNull
    public static String getMethodDescriptor(@NonNull Method method) {
        StringBuilder buf = getMemberDescriptor(method.getParameterTypes());
        getDescriptor(buf, method.getReturnType());
        return buf.toString();
    }

    /**
     * Appends the descriptor of the given class to the given string builder.
     *
     * @param buf
     *            the buf
     * @param aClass
     *            the a class
     */
    private static void getDescriptor(@NonNull StringBuilder buf, @NonNull Class<?> aClass) {
        Class<?> d = aClass;

        while (true) {
            if (d.isPrimitive()) {
                char typeCode = PrimitiveType.getPrimitiveType(d).getTypeCode();
                buf.append(typeCode);
                return;
            }
            if (!d.isArray()) {
                ReferenceType.getDescriptor(buf, d);
                return;
            }
            buf.append('[');
            d = d.getComponentType();
        }
    }

    // ------------------------------------------------------------------------
    // Corresponding size and opcodes
    // ------------------------------------------------------------------------

    /**
     * Returns the size of values of this type. This method must not be used for method types.
     *
     * @return the size of values of this type, i.e., 2 for <code>long</code> and <code>double</code>, 0 for
     *         <code>void</code> and 1 otherwise.
     */
    @NonNegative
    public abstract int getSize();

    /**
     * Returns a JVM instruction opcode adapted to this Java type. This method must not be used for method types.
     *
     * @param opcode
     *            a JVM instruction opcode. This opcode must be one of ILOAD, ISTORE, IALOAD, IASTORE, IADD, ISUB, IMUL,
     *            IDIV, IREM, INEG, ISHL, ISHR, IUSHR, IAND, IOR, IXOR and IRETURN.
     *
     * @return an opcode that is similar to the given opcode, but adapted to this Java type. For example, if this type
     *         is <code>float</code> and <code>opcode</code> is IRETURN, this method returns FRETURN.
     */
    public abstract int getOpcode(int opcode);

    /**
     * Gets the load opcode.
     *
     * @return the load opcode
     */
    public abstract int getLoadOpcode();

    /**
     * Gets the const opcode.
     *
     * @return the const opcode
     */
    public abstract int getConstOpcode();

    /**
     * Returns a string representation of this type.
     *
     * @return the descriptor of this type.
     */
    @Override
    public final String toString() {
        return getDescriptor();
    }
}
