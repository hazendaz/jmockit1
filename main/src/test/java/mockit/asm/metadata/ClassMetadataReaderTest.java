/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.metadata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;

import mockit.internal.ClassFile;

import org.junit.jupiter.api.Test;

/**
 * The Class ClassMetadataReaderTest.
 */
final class ClassMetadataReaderTest {

    /**
     * Instantiates a new class metadata reader test.
     */
    ClassMetadataReaderTest() {
    }

    /**
     * Get bytes for.
     *
     * @param clazz
     *            the clazz
     *
     * @return the byte[]
     */
    private static byte[] getBytesFor(Class<?> clazz) {
        return ClassFile.readBytesFromClassFile(clazz);
    }

    /**
     * Read version of string class.
     */
    @Test
    void readVersionOfStringClass() {
        byte[] code = getBytesFor(String.class);
        int version = ClassMetadataReader.readVersion(code);
        assertTrue(version >= 52, "Expected at least Java 8 bytecode version");
    }

    /**
     * Constructor with code only.
     */
    @Test
    void constructorWithCodeOnly() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        assertNotNull(reader);
    }

    /**
     * Constructor with attributes.
     */
    @Test
    void constructorWithAttributes() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code,
                EnumSet.of(ClassMetadataReader.Attribute.Annotations));
        assertNotNull(reader);
    }

    /**
     * Gets the version for string class.
     */
    @Test
    void getVersionForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        int version = reader.getVersion();
        assertTrue(version >= 52);
    }

    /**
     * Gets the access flags for string class.
     */
    @Test
    void getAccessFlagsForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        int flags = reader.getAccessFlags();
        assertTrue(flags > 0);
    }

    /**
     * Gets the this class for string class.
     */
    @Test
    void getThisClassForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        String thisClass = reader.getThisClass();
        assertEquals("java/lang/String", thisClass);
    }

    /**
     * Gets the super class for string class.
     */
    @Test
    void getSuperClassForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        String superClass = reader.getSuperClass();
        assertEquals("java/lang/Object", superClass);
    }

    /**
     * Gets the interfaces for string class.
     */
    @Test
    void getInterfacesForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        String[] interfaces = reader.getInterfaces();
        assertNotNull(interfaces);
        assertTrue(interfaces.length > 0);
    }

    /**
     * Gets the fields for string class.
     */
    @Test
    void getFieldsForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        List<ClassMetadataReader.FieldInfo> fields = reader.getFields();
        assertNotNull(fields);
        assertFalse(fields.isEmpty());
    }

    /**
     * Gets the methods for string class.
     */
    @Test
    void getMethodsForStringClass() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        List<ClassMetadataReader.MethodInfo> methods = reader.getMethods();
        assertNotNull(methods);
        assertFalse(methods.isEmpty());
    }

    /**
     * Gets the annotations for deprecated class.
     */
    @Test
    void getAnnotationsForDeprecatedClass() {
        byte[] code = getBytesFor(Deprecated.class);
        ClassMetadataReader reader = new ClassMetadataReader(code,
                EnumSet.of(ClassMetadataReader.Attribute.Annotations));
        List<ClassMetadataReader.AnnotationInfo> annotations = reader.getAnnotations();
        assertNotNull(annotations);
    }

    /**
     * Field info has name and desc.
     */
    @Test
    void fieldInfoHasNameAndDesc() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        List<ClassMetadataReader.FieldInfo> fields = reader.getFields();
        assertNotNull(fields);
        for (ClassMetadataReader.FieldInfo field : fields) {
            assertNotNull(field.name);
            assertNotNull(field.desc);
        }
    }

    /**
     * Method info has name and desc.
     */
    @Test
    void methodInfoHasNameAndDesc() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        List<ClassMetadataReader.MethodInfo> methods = reader.getMethods();
        assertNotNull(methods);
        boolean hasConstructor = false;
        boolean hasMethod = false;
        for (ClassMetadataReader.MethodInfo method : methods) {
            assertNotNull(method.name);
            assertNotNull(method.desc);
            if (method.isConstructor()) {
                hasConstructor = true;
            }
            if (method.isMethod()) {
                hasMethod = true;
            }
        }
        assertTrue(hasConstructor);
        assertTrue(hasMethod);
    }

    /**
     * Read class with signature attribute.
     */
    @Test
    void readClassWithSignatureAttribute() {
        byte[] code = getBytesFor(java.util.ArrayList.class);
        ClassMetadataReader reader = new ClassMetadataReader(code, EnumSet.of(ClassMetadataReader.Attribute.Signature));
        assertNotNull(reader.getThisClass());
    }

    /**
     * Gets the methods with parameter names.
     */
    @Test
    void getMethodsWithParameterNames() {
        byte[] code = getBytesFor(String.class);
        ClassMetadataReader reader = new ClassMetadataReader(code,
                EnumSet.of(ClassMetadataReader.Attribute.Parameters));
        List<ClassMetadataReader.MethodInfo> methods = reader.getMethods();
        assertNotNull(methods);
        assertFalse(methods.isEmpty());
    }

    /**
     * Gets the super class of object is null.
     */
    @Test
    void getSuperClassOfObjectIsNull() {
        byte[] code = getBytesFor(Object.class);
        ClassMetadataReader reader = new ClassMetadataReader(code);
        String superClass = reader.getSuperClass();
        assertTrue(superClass == null || superClass.isEmpty());
    }
}
