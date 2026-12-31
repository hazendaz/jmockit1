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
     * Both descriptor consumers must reject an object argument without its terminating semicolon.
     */
    @Test
    void rejectsUnterminatedObjectArrayArgument() {
        String invalid = "([[Ljava/lang/String)V";
        assertThrows(IllegalArgumentException.class, () -> JavaType.getArgumentTypes(invalid));
        assertThrows(IllegalArgumentException.class, () -> JavaType.getArgumentsAndReturnSizes(invalid));
    }

    /**
     * Checks parameter boundaries and JVM slot counts against independently decoded method types.
     */
    @Test
    void roundTripsDescriptorsAndCountsSlots() {
        checkDescriptor("()V", 1, 0);
        checkDescriptor("(ZBCSIFJD)J", 11, 2);
        checkDescriptor("([J[[D[[[ILjava/lang/String;[[Ljava/util/Map$Entry;D)[[J", 8, 1);
        checkDescriptor("(Ljava/lang/Long;[[Ljava/lang/Double;J)D", 5, 2);
        checkDescriptor("([[[Z[Ljava/lang/Object;I)Ljava/lang/String;", 4, 1);
    }

    /**
     * Compares each decoded type with the JDK and checks the packed size used by frame computation.
     *
     * @param descriptor
     *            the JVM method descriptor
     * @param argumentSlots
     *            the local variable slots including the implicit receiver
     * @param returnSlots
     *            the stack slots occupied by the return value
     */
    private static void checkDescriptor(String descriptor, int argumentSlots, int returnSlots) {
        var expected = java.lang.invoke.MethodType.fromMethodDescriptorString(descriptor, null);
        JavaType[] parameters = JavaType.getArgumentTypes(descriptor);
        assertEquals(expected.parameterCount(), parameters.length, descriptor);
        StringBuilder rebuilt = new StringBuilder("(");
        for (int i = 0; i < parameters.length; i++) {
            assertEquals(expected.parameterType(i).getTypeName(), parameters[i].getClassName(), descriptor);
            rebuilt.append(parameters[i].getDescriptor());
        }
        JavaType result = JavaType.getReturnType(descriptor);
        assertEquals(expected.returnType().getTypeName(), result.getClassName(), descriptor);
        assertEquals(descriptor, rebuilt.append(')').append(result.getDescriptor()).toString());
        assertEquals(argumentSlots << 2 | returnSlots, JavaType.getArgumentsAndReturnSizes(descriptor), descriptor);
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
