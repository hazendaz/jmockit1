/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.jvmConstants;

/**
 * Constants for <a href="https://docs.oracle.com/javase/specs/jvms/se12/html/jvms-4.html#jvms-4.4-140">types of
 * items</a> in the constant pool of a class.
 */
public interface ConstantPoolTypes {
    /** The utf8. */
    int UTF8 = 1; // CONSTANT_Utf8
    /** The integer. */
    int INTEGER = 3; // CONSTANT_Integer
    /** The float. */
    int FLOAT = 4; // CONSTANT_Float
    /** The long. */
    int LONG = 5; // CONSTANT_Long
    /** The double. */
    int DOUBLE = 6; // CONSTANT_Double
    /** The class. */
    int CLASS = 7; // CONSTANT_Class
    /** The string. */
    int STRING = 8; // CONSTANT_String
    /** The field ref. */
    int FIELD_REF = 9; // CONSTANT_Fieldref
    /** The method ref. */
    int METHOD_REF = 10; // CONSTANT_Methodref
    /** The imethod ref. */
    int IMETHOD_REF = 11; // CONSTANT_InterfaceMethodref
    /** The name type. */
    int NAME_TYPE = 12; // CONSTANT_NameAndType
    /** The method handle. */
    int METHOD_HANDLE = 15; // CONSTANT_MethodHandle
    /** The method type. */
    int METHOD_TYPE = 16; // CONSTANT_MethodType
    /** The dynamic. */
    int DYNAMIC = 17; // CONSTANT_Dynamic
    /** The invoke dynamic. */
    int INVOKE_DYNAMIC = 18; // CONSTANT_InvokeDynamic
    /** The module. */
    int MODULE = 19; // CONSTANT_Module
    /** The package. */
    int PACKAGE = 20; // CONSTANT_Package

    /**
     * The base value for all CONSTANT_MethodHandle constant pool items. Internally, there are 9 variations of
     * CONSTANT_MethodHandle items, which are stored into 9 different items, of types 21 to 29.
     */
    int HANDLE_BASE = 20;

    /**
     * The type of BootstrapMethod items. These items are stored in a special class attribute named "BootstrapMethods"
     * and not in the constant pool.
     */
    int BSM = 33;
}
