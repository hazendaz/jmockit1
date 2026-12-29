/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.asm.AnnotatedReader;
import mockit.asm.fields.FieldReader;
import mockit.asm.jvmConstants.Access;
import mockit.asm.jvmConstants.ClassVersion;
import mockit.asm.methods.MethodReader;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * A Java class parser to make a {@link ClassVisitor} visit an existing class.
 * <p>
 * The Java type to be parsed is given in the form of a byte array conforming to the
 * <a href="https://docs.oracle.com/javase/specs/jvms/se11/html/jvms-4.html">Java class file format</a>. For each field
 * and method encountered, the appropriate visit method of a given class visitor is called.
 */
public final class ClassReader extends AnnotatedReader {
    /**
     * Start index of the class header information (access, name...) in {@link #code}.
     */
    @NonNegative
    final int header;

    /** Minor version, including the unsigned preview marker 65535. */
    final int minorVersion;
    /** Major version used for feature comparisons. */
    @NonNegative
    private final int version;
    /** The class info. */
    @NonNull
    private final ClassInfo classInfo;

    /** The cv. */
    private ClassVisitor cv;
    /** The inner classes code index. */
    @NonNegative
    private int innerClassesCodeIndex;
    /** The attributes code index. */
    @NonNegative
    private int attributesCodeIndex;

    /**
     * The start index of each bootstrap method.
     */
    @Nullable
    private int[] bootstrapMethods;

    /**
     * Initializes a new class reader with the given bytecode array for a classfile.
     *
     * @param code
     *            the code
     */
    public ClassReader(@NonNull byte[] code) {
        super(code);
        header = codeIndex; // the class header information starts just after the constant pool
        minorVersion = readUnsignedShort(4);
        version = readUnsignedShort(6);
        access = readUnsignedShort();
        classInfo = new ClassInfo();
        codeIndex += 2;
        classInfo.superName = readClass();
    }

    /**
     * Returns the classfile {@linkplain ClassVersion version} of the class being read.
     *
     * @return the version
     */
    public int getVersion() {
        return version;
    }

    /**
     * Returns the class's {@linkplain Access access} flags.
     *
     * @return the access
     */
    public int getAccess() {
        return access;
    }

    /**
     * Returns the internal of name of the super class. For interfaces, the super class is {@link Object}.
     *
     * @return the super name
     */
    @NonNull
    public String getSuperName() {
        assert classInfo.superName != null;
        return classInfo.superName;
    }

    /**
     * Returns the bytecode array of the Java classfile that was read.
     *
     * @return the bytecode
     */
    @NonNull
    public byte[] getBytecode() {
        return code;
    }

    /**
     * Makes the given visitor visit the Java class of this Class Reader.
     *
     * @param visitor
     *            the visitor
     */
    public void accept(ClassVisitor visitor) {
        cv = visitor;

        codeIndex = header + 2;
        String classDesc = readNonnullClass();
        classInfo.sourceName = classDesc;
        classInfo.sourceCode = code;
        codeIndex += 2;

        readInterfaces();
        readClassAttributes();
        visitor.visit(version, access, classDesc, classInfo);
        readAnnotations(visitor);
        readInnerClasses();
        readFieldsAndMethods();

        visitor.visitEnd();
    }

    /**
     * Read interfaces.
     */
    private void readInterfaces() {
        int interfaceCount = readUnsignedShort();

        if (interfaceCount > 0) {
            String[] interfaces = new String[interfaceCount];

            for (int i = 0; i < interfaceCount; i++) {
                interfaces[i] = readNonnullClass();
            }

            classInfo.interfaces = interfaces;
        }
    }

    /**
     * Read class attributes.
     */
    private void readClassAttributes() {
        innerClassesCodeIndex = 0;
        codeIndex = getAttributesStartIndex();
        readAttributes();
        classInfo.signature = signature;
    }

    @Nullable
    @Override
    protected Boolean readAttribute(@NonNull String attributeName) {
        if ("SourceFile".equals(attributeName)) {
            classInfo.sourceFileName = readNonnullUTF8();
            return true;
        }

        if ("EnclosingMethod".equals(attributeName)) {
            classInfo.enclosingMethodOffset = codeIndex;
            return false;
        }

        if ("Record".equals(attributeName)) {
            classInfo.recordOffset = codeIndex;
            return false;
        }

        if ("NestHost".equals(attributeName)) {
            classInfo.hostClassName = readNonnullClass();
            return true;
        }

        if ("NestMembers".equals(attributeName)) {
            readNestMembers();
            return true;
        }

        if ("PermittedSubclasses".equals(attributeName)) {
            readPermittedSubclasses();
            return true;
        }

        if ("BootstrapMethods".equals(attributeName)) {
            readBootstrapMethods();
            return true;
        }

        if ("InnerClasses".equals(attributeName)) {
            innerClassesCodeIndex = codeIndex;
            return false;
        }

        return null;
    }

    /**
     * Read nest members.
     */
    private void readNestMembers() {
        int numberOfClasses = readUnsignedShort();
        String[] nestMembers = new String[numberOfClasses];

        for (int i = 0; i < numberOfClasses; i++) {
            nestMembers[i] = readNonnullClass();
        }

        classInfo.nestMembers = nestMembers;
    }

    /**
     * Read permitted subclasses.
     */
    private void readPermittedSubclasses() {
        int numberOfClasses = readUnsignedShort();
        String[] permittedSubclasses = new String[numberOfClasses];

        for (int i = 0; i < numberOfClasses; i++) {
            permittedSubclasses[i] = readNonnullClass();
        }

        classInfo.permittedSubclasses = permittedSubclasses;
    }

    /**
     * Read bootstrap methods.
     */
    private void readBootstrapMethods() {
        int bsmCount = readUnsignedShort();
        bootstrapMethods = new int[bsmCount];

        for (int i = 0; i < bsmCount; i++) {
            bootstrapMethods[i] = codeIndex;
            codeIndex += 2;
            int codeOffset = readUnsignedShort();
            codeIndex += codeOffset << 1;
        }
    }

    /**
     * Read inner classes.
     */
    private void readInnerClasses() {
        int startIndex = innerClassesCodeIndex;

        if (startIndex != 0) {
            codeIndex = startIndex;

            for (int innerClassCount = readUnsignedShort(); innerClassCount > 0; innerClassCount--) {
                String innerName = readNonnullClass();
                String outerName = readClass();
                String simpleInnerName = readUTF8();
                int innerAccess = readUnsignedShort();

                cv.visitInnerClass(innerName, outerName, simpleInnerName, innerAccess);
            }
        }
    }

    /**
     * Read fields and methods.
     */
    private void readFieldsAndMethods() {
        codeIndex = getCodeIndexAfterInterfaces(classInfo.interfaces.length);

        FieldReader fieldReader = new FieldReader(this, cv);
        codeIndex = fieldReader.readFields();

        MethodReader methodReader = new MethodReader(this, cv);
        codeIndex = methodReader.readMethods();
    }

    /**
     * Get code index after interfaces.
     *
     * @param interfaceCount
     *            the interface count
     *
     * @return the int
     */
    @NonNegative
    private int getCodeIndexAfterInterfaces(@NonNegative int interfaceCount) {
        return header + 8 + 2 * interfaceCount;
    }

    /**
     * Returns the start index of the attribute_info structure of this class.
     *
     * @return the attributes start index
     */
    @NonNegative
    private int getAttributesStartIndex() {
        if (attributesCodeIndex == 0) {
            skipHeader();
            skipClassMembers(); // fields
            skipClassMembers(); // methods
            attributesCodeIndex = codeIndex;
        }

        return attributesCodeIndex;
    }

    /**
     * Skip header.
     */
    private void skipHeader() {
        int interfaceCount = readUnsignedShort(header + 6);
        codeIndex = getCodeIndexAfterInterfaces(interfaceCount);
    }

    /**
     * Skip class members.
     */
    private void skipClassMembers() {
        for (int memberCount = readUnsignedShort(); memberCount > 0; memberCount--) {
            codeIndex += 6; // skips access, name and desc
            skipMemberAttributes();
        }
    }

    /**
     * Skip member attributes.
     */
    private void skipMemberAttributes() {
        for (int attributeCount = readUnsignedShort(); attributeCount > 0; attributeCount--) {
            codeIndex += 2; // skips attribute name
            int codeOffsetToNextAttribute = readInt();
            codeIndex += codeOffsetToNextAttribute;
        }
    }

    /**
     * Position at bootstrap methods attribute.
     *
     * @return true, if successful
     */
    boolean positionAtBootstrapMethodsAttribute() {
        codeIndex = getAttributesStartIndex();

        for (int attributeCount = readUnsignedShort(); attributeCount > 0; attributeCount--) {
            String attrName = readNonnullUTF8();

            if ("BootstrapMethods".equals(attrName)) {
                return true;
            }

            int codeOffsetToNextAttribute = readInt();
            codeIndex += codeOffsetToNextAttribute;
        }

        return false;
    }

    /**
     * Get bsm code index.
     *
     * @param bsmStartIndex
     *            the bsm start index
     *
     * @return the int
     */
    @NonNegative
    public int getBSMCodeIndex(@NonNegative int bsmStartIndex) {
        assert bootstrapMethods != null;
        return bootstrapMethods[bsmStartIndex];
    }
}
