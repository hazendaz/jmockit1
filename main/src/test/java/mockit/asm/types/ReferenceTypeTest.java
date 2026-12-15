/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.types;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The Class ReferenceTypeTest.
 */
final class ReferenceTypeTest {

    /**
     * Instantiates a new reference type test.
     */
    ReferenceTypeTest() {
    }

    /**
     * Create from type descriptor for object type.
     */
    @Test
    void createFromTypeDescriptorForObjectType() {
        ReferenceType type = ReferenceType.createFromTypeDescriptor("Ljava/lang/String;");
        assertNotNull(type);
        assertTrue(type instanceof ObjectType);
        assertEquals("java/lang/String", type.getInternalName());
    }

    /**
     * Create from type descriptor for array type.
     */
    @Test
    void createFromTypeDescriptorForArrayType() {
        ReferenceType type = ReferenceType.createFromTypeDescriptor("[Ljava/lang/String;");
        assertNotNull(type);
        assertTrue(type instanceof ArrayType);
    }

    /**
     * Create from type descriptor for method type.
     */
    @Test
    void createFromTypeDescriptorForMethodType() {
        ReferenceType type = ReferenceType.createFromTypeDescriptor("(Ljava/lang/String;)V");
        assertNotNull(type);
        assertTrue(type instanceof MethodType);
    }

    /**
     * Create from type descriptor invalid throws.
     */
    @Test
    void createFromTypeDescriptorInvalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> ReferenceType.createFromTypeDescriptor("InvalidDescriptor"));
    }

    /**
     * Create from internal name for object type.
     */
    @Test
    void createFromInternalNameForObjectType() {
        ReferenceType type = ReferenceType.createFromInternalName("java/lang/String");
        assertNotNull(type);
        assertTrue(type instanceof ObjectType);
        assertEquals("java/lang/String", type.getInternalName());
    }

    /**
     * Create from internal name for array type.
     */
    @Test
    void createFromInternalNameForArrayType() {
        ReferenceType type = ReferenceType.createFromInternalName("[Ljava/lang/String;");
        assertNotNull(type);
        assertTrue(type instanceof ArrayType);
    }

    /**
     * Equals same instance.
     */
    @Test
    void equalsSameInstance() {
        ObjectType type = ObjectType.create("java/lang/String");
        assertEquals(type, type);
    }

    /**
     * Equals null returns false.
     */
    @Test
    void equalsNullReturnsFalse() {
        ObjectType type = ObjectType.create("java/lang/String");
        assertNotEquals(null, type);
    }

    /**
     * Equals non reference type returns false.
     */
    @Test
    void equalsNonReferenceTypeReturnsFalse() {
        ObjectType type = ObjectType.create("java/lang/String");
        assertFalse(type.equals("not a ReferenceType"));
    }

    /**
     * Equals same type descriptor.
     */
    @Test
    void equalsSameTypeDescriptor() {
        ObjectType type1 = ObjectType.create("java/lang/String");
        ObjectType type2 = ObjectType.create("java/lang/String");
        assertEquals(type1, type2);
    }

    /**
     * Equals different type descriptor.
     */
    @Test
    void equalsDifferentTypeDescriptor() {
        ObjectType type1 = ObjectType.create("java/lang/String");
        ObjectType type2 = ObjectType.create("java/lang/Integer");
        assertNotEquals(type1, type2);
    }

    /**
     * Equals different class.
     */
    @Test
    void equalsDifferentClass() {
        ReferenceType objType = ReferenceType.createFromInternalName("java/lang/String");
        ReferenceType arrType = ReferenceType.createFromInternalName("[Ljava/lang/String;");
        assertNotEquals(objType, arrType);
    }

    /**
     * Equals different length.
     */
    @Test
    void equalsDifferentLength() {
        ObjectType type1 = ObjectType.create("java/lang/String");
        ObjectType type2 = ObjectType.create("java/lang/Integer");
        assertNotEquals(type1, type2);
    }

    /**
     * Hash code consistent with equals.
     */
    @Test
    void hashCodeConsistentWithEquals() {
        ObjectType type1 = ObjectType.create("java/lang/String");
        ObjectType type2 = ObjectType.create("java/lang/String");
        assertEquals(type1, type2);
        assertEquals(type1.hashCode(), type2.hashCode());
    }

    /**
     * Hash code different for different types.
     */
    @Test
    void hashCodeDifferentForDifferentTypes() {
        ObjectType type1 = ObjectType.create("java/lang/String");
        ObjectType type2 = ObjectType.create("java/lang/Integer");
        assertNotEquals(type1.hashCode(), type2.hashCode());
    }

    /**
     * Gets the internal name.
     */
    @Test
    void getInternalName() {
        String internalName = "java/util/List";
        ReferenceType type = ReferenceType.createFromInternalName(internalName);
        assertEquals(internalName, type.getInternalName());
    }

    /**
     * Gets the size.
     */
    @Test
    void getSize() {
        ObjectType type = ObjectType.create("java/lang/String");
        assertEquals(1, type.getSize());
    }
}
