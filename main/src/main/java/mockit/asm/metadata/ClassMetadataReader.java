/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.metadata;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import mockit.asm.jvmConstants.Access;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ClassMetadataReader.
 */
public final class ClassMetadataReader extends ObjectWithAttributes {
    /** The utf8. */
    private static final Charset UTF8 = Charset.forName("UTF-8");
    /** The constant pool tags. */
    private static final ConstantPoolTag[] CONSTANT_POOL_TAGS = ConstantPoolTag.values();

    /**
     * The Enum ConstantPoolTag.
     */
    enum ConstantPoolTag { // values from JVM spec Table 4.4.A
        /** The no0. */
        No0, // 0
        /** The utf8. */
        Utf8(2), // 1 (has variable size)
        /** The no2. */
        No2, // 2
        /** The integer. */
        Integer(4), // 3
        /** The float. */
        Float(4), // 4
        /** The long. */
        Long(8), // 5
        /** The double. */
        Double(8), // 6
        /** The class. */
        Class(2), // 7
        /** The string. */
        String(2), // 8
        /** The field ref. */
        FieldRef(4), // 9
        /** The method ref. */
        MethodRef(4), // 10
        /** The interface method ref. */
        InterfaceMethodRef(4), // 11
        /** The name and type. */
        NameAndType(4), // 12
        /** The no13. */
        No13,
        /** The no14. */
        No14,
        /** The method handle. */
        MethodHandle(3), // 15, added in Java 7
        /** The method type. */
        MethodType(2), // 16, added in Java 7
        /** The constant dynamic. */
        ConstantDynamic(4), // 17, added in Java 11
        /** The invoke dynamic. */
        InvokeDynamic(4), // 18, added in Java 7
        /** The module. */
        Module(2), // 19, added in Java 9
        /** The package. */
        Package(2); // 20, added in Java 9

        /** The item size. */
        @NonNegative
        final int itemSize;

        /**
         * Instantiates a new constant pool tag.
         */
        ConstantPoolTag() {
            itemSize = 0;
        }

        /**
         * Instantiates a new constant pool tag.
         *
         * @param itemSize
         *            the item size
         */
        ConstantPoolTag(@NonNegative int itemSize) {
            this.itemSize = itemSize;
        }
    }

    /**
     * The Enum Attribute.
     */
    public enum Attribute {
        /** The annotations. */
        Annotations,
        /** The parameters. */
        Parameters,
        /** The signature. */
        Signature
    }

    /** The code. */
    @NonNull
    private final byte[] code;
    /** The cp item code indexes. */
    @NonNull
    private final int[] cpItemCodeIndexes;
    /** The attributes to read. */
    @Nullable
    private final EnumSet<Attribute> attributesToRead;

    /**
     * The constant pool starts at index 10 in the code array; this is the end index, which must be computed as it's not
     * stored anywhere.
     */
    @NonNegative
    private final int cpEndIndex;

    /** The fields end index. */
    @NonNegative
    private int fieldsEndIndex;
    /** The methods end index. */
    @NonNegative
    private int methodsEndIndex;

    /**
     * Read version.
     *
     * @param code
     *            the code
     *
     * @return the int
     */
    @NonNegative
    public static int readVersion(@NonNull byte[] code) {
        int byte0 = (code[4] & 0xFF) << 24;
        int byte1 = (code[5] & 0xFF) << 16;
        int byte2 = (code[6] & 0xFF) << 8;
        int byte3 = code[7] & 0xFF;
        return byte0 | byte1 | byte2 | byte3;
    }

    /**
     * Instantiates a new class metadata reader.
     *
     * @param code
     *            the code
     */
    public ClassMetadataReader(@NonNull byte[] code) {
        this(code, null);
    }

    /**
     * Instantiates a new class metadata reader.
     *
     * @param code
     *            the code
     * @param attributesToRead
     *            the attributes to read
     */
    public ClassMetadataReader(@NonNull byte[] code, @Nullable EnumSet<Attribute> attributesToRead) {
        this.code = code;
        int cpItemCount = readUnsignedShort(8);
        int[] cpTable = new int[cpItemCount];
        cpItemCodeIndexes = cpTable;
        this.attributesToRead = attributesToRead;
        cpEndIndex = findEndIndexOfConstantPoolTable(cpTable);
    }

    /**
     * Read unsigned short.
     *
     * @param codeIndex
     *            the code index
     *
     * @return the int
     */
    @NonNegative
    private int readUnsignedShort(@NonNegative int codeIndex) {
        byte[] b = code;
        int i = codeIndex;
        int byte0 = (b[i] & 0xFF) << 8;
        i++;
        int byte1 = b[i] & 0xFF;
        return byte0 | byte1;
    }

    /**
     * Read int.
     *
     * @param codeIndex
     *            the code index
     *
     * @return the int
     */
    private int readInt(@NonNegative int codeIndex) {
        byte[] b = code;
        int i = codeIndex;
        int byte0 = (b[i] & 0xFF) << 24;
        i++;
        int byte1 = (b[i] & 0xFF) << 16;
        i++;
        int byte2 = (b[i] & 0xFF) << 8;
        i++;
        int byte3 = b[i] & 0xFF;
        return byte0 | byte1 | byte2 | byte3;
    }

    /**
     * Find end index of constant pool table.
     *
     * @param cpTable
     *            the cp table
     *
     * @return the int
     */
    @NonNegative
    private int findEndIndexOfConstantPoolTable(@NonNull int[] cpTable) {
        byte[] b = code;
        int codeIndex = 10;

        for (int cpItemIndex = 1, n = cpTable.length; cpItemIndex < n; cpItemIndex++) {
            int tagValue = b[codeIndex];
            codeIndex++;
            ConstantPoolTag tag = CONSTANT_POOL_TAGS[tagValue];

            cpTable[cpItemIndex] = codeIndex;

            int cpItemSize = tag.itemSize;

            if (tag == ConstantPoolTag.Long || tag == ConstantPoolTag.Double) {
                cpItemIndex++;
            } else if (tag == ConstantPoolTag.Utf8) {
                int stringLength = readUnsignedShort(codeIndex);
                cpItemSize += stringLength;
            }

            codeIndex += cpItemSize;
        }

        return codeIndex;
    }

    /**
     * Gets the version.
     *
     * @return the version
     */
    @NonNegative
    public int getVersion() {
        return readVersion(code);
    }

    /**
     * Gets the access flags.
     *
     * @return the access flags
     */
    @NonNegative
    public int getAccessFlags() {
        return readUnsignedShort(cpEndIndex);
    }

    /**
     * Gets the this class.
     *
     * @return the this class
     */
    @NonNull
    public String getThisClass() {
        int cpClassIndex = readUnsignedShort(cpEndIndex + 2);
        return getTypeDescription(cpClassIndex);
    }

    /**
     * Collect potential helper classes without loading them, including method reference targets.
     *
     * @return internal names of member owners, supertypes and nested classes
     */
    @NonNull
    public List<String> getReferencedClassNames() {
        String prefix = getThisClass() + '$';
        List<String> names = new ArrayList<>();
        String parent = getSuperClass();
        if (parent != null) {
            names.add(parent);
        }
        String[] interfaces = getInterfaces();
        if (interfaces != null) {
            java.util.Collections.addAll(names, interfaces);
        }
        for (int i = 1; i < cpItemCodeIndexes.length; i++) {
            int offset = cpItemCodeIndexes[i];
            if (offset == 0) {
                continue;
            }
            ConstantPoolTag tag = CONSTANT_POOL_TAGS[code[offset - 1]];
            if (tag == ConstantPoolTag.MethodRef || tag == ConstantPoolTag.InterfaceMethodRef
                    || tag == ConstantPoolTag.FieldRef) {
                names.add(getTypeDescription(readUnsignedShort(offset)));
            } else if (tag == ConstantPoolTag.Class) {
                String name = getTypeDescription(i);
                if (name.startsWith(prefix)) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    /**
     * Get type description.
     *
     * @param cpClassIndex
     *            the cp class index
     *
     * @return the string
     */
    @NonNull
    private String getTypeDescription(@NonNegative int cpClassIndex) {
        int cpClassCodeIndex = cpItemCodeIndexes[cpClassIndex];
        int cpDescriptionIndex = readUnsignedShort(cpClassCodeIndex);
        return getString(cpDescriptionIndex);
    }

    /**
     * Get string.
     *
     * @param cpStringIndex
     *            the cp string index
     *
     * @return the string
     */
    @NonNull
    private String getString(@NonNegative int cpStringIndex) {
        int codeIndex = cpItemCodeIndexes[cpStringIndex];
        int stringLength = readUnsignedShort(codeIndex);
        return new String(code, codeIndex + 2, stringLength, UTF8);
    }

    /**
     * Gets the super class.
     *
     * @return the super class
     */
    @Nullable
    public String getSuperClass() {
        int cpClassIndex = readUnsignedShort(cpEndIndex + 4);

        if (cpClassIndex == 0) {
            return null;
        }

        return getTypeDescription(cpClassIndex);
    }

    /**
     * Gets the interfaces.
     *
     * @return the interfaces
     */
    @Nullable
    public String[] getInterfaces() {
        int codeIndex = cpEndIndex + 6;
        int interfaceCount = readUnsignedShort(codeIndex);

        if (interfaceCount == 0) {
            return null;
        }

        codeIndex += 2;

        String[] interfaces = new String[interfaceCount];

        for (int i = 0; i < interfaceCount; i++) {
            int cpInterfaceIndex = readUnsignedShort(codeIndex);
            codeIndex += 2;
            interfaces[i] = getTypeDescription(cpInterfaceIndex);
        }

        return interfaces;
    }

    /**
     * The Class MemberInfo.
     */
    public abstract static class MemberInfo extends ObjectWithAttributes {
        /** The access flags. */
        @NonNegative
        public final int accessFlags;
        /** The name. */
        @NonNull
        public final String name;
        /** The desc. */
        @NonNull
        public final String desc;
        /** The signature. */
        @Nullable
        public String signature;

        /**
         * Instantiates a new member info.
         *
         * @param accessFlags
         *            the access flags
         * @param name
         *            the name
         * @param desc
         *            the desc
         */
        MemberInfo(@NonNegative int accessFlags, @NonNull String name, @NonNull String desc) {
            this.accessFlags = accessFlags;
            this.name = name;
            this.desc = desc;
        }

        /**
         * Checks if is static.
         *
         * @return true, if successful
         */
        public final boolean isStatic() {
            return (accessFlags & Access.STATIC) != 0;
        }

        /**
         * Checks if is abstract.
         *
         * @return true, if successful
         */
        public final boolean isAbstract() {
            return (accessFlags & Access.ABSTRACT) != 0;
        }

        /**
         * Checks if is synthetic.
         *
         * @return true, if successful
         */
        public final boolean isSynthetic() {
            return (accessFlags & Access.SYNTHETIC) != 0;
        }
    }

    /**
     * The Class FieldInfo.
     */
    public static final class FieldInfo extends MemberInfo {
        /**
         * Instantiates a new field info.
         *
         * @param accessFlags
         *            the access flags
         * @param name
         *            the name
         * @param desc
         *            the desc
         */
        FieldInfo(int accessFlags, @NonNull String name, @NonNull String desc) {
            super(accessFlags, name, desc);
        }
    }

    /**
     * Gets the fields.
     *
     * @return the fields
     */
    @NonNull
    public List<FieldInfo> getFields() {
        int codeIndex = cpEndIndex + 6;
        int interfaceCount = readUnsignedShort(codeIndex);
        codeIndex += 2 + 2 * interfaceCount;

        int fieldCount = readUnsignedShort(codeIndex);
        codeIndex += 2;

        List<FieldInfo> fields;

        if (fieldCount == 0) {
            fields = List.of();
        } else {
            fields = new ArrayList<>(fieldCount);

            for (int i = 0; i < fieldCount; i++) {
                int accessFlags = readUnsignedShort(codeIndex);
                codeIndex += 2;

                int cpNameIndex = readUnsignedShort(codeIndex);
                codeIndex += 2;
                String fieldName = getString(cpNameIndex);

                int cpDescIndex = readUnsignedShort(codeIndex);
                codeIndex += 2;
                String fieldDesc = getString(cpDescIndex);

                int attributeCount = readUnsignedShort(codeIndex);
                codeIndex += 2;

                FieldInfo fieldInfo = new FieldInfo(accessFlags, fieldName, fieldDesc);
                codeIndex = readAttributes(attributeCount, fieldInfo, codeIndex);
                fields.add(fieldInfo);
            }
        }

        fieldsEndIndex = codeIndex;
        return fields;
    }

    /**
     * Read attributes.
     *
     * @param attributeCount
     *            the attribute count
     * @param attributeOwner
     *            the attribute owner
     * @param codeIndex
     *            the code index
     *
     * @return the int
     */
    @NonNegative
    private int readAttributes(@NonNegative int attributeCount, @Nullable ObjectWithAttributes attributeOwner,
            @NonNegative int codeIndex) {
        EnumSet<Attribute> attributes = attributesToRead;
        boolean readAnnotations = false;

        if (attributes == null) {
            // noinspection AssignmentToMethodParameter
            attributeOwner = null;
        } else {
            readAnnotations = attributes.contains(Attribute.Annotations);
        }

        MethodInfo method = attributeOwner instanceof MethodInfo ? (MethodInfo) attributeOwner : null;

        for (int i = 0; i < attributeCount; i++) {
            int cpNameIndex = readUnsignedShort(codeIndex);
            codeIndex += 2;
            String attributeName = getString(cpNameIndex);

            int attributeLength = readInt(codeIndex);
            codeIndex += 4;

            if (attributeOwner != null) {
                if (method != null) {
                    method.readAttributes(attributeName, codeIndex);
                }

                if (readAnnotations && "RuntimeVisibleAnnotations".equals(attributeName)) {
                    attributeOwner.annotations = readAnnotations(codeIndex);
                }
            }

            codeIndex += attributeLength;
        }

        return codeIndex;
    }

    /**
     * The Class AnnotationInfo.
     */
    public static final class AnnotationInfo {
        /** The name. */
        @NonNull
        public final String name;

        /**
         * Instantiates a new annotation info.
         *
         * @param name
         *            the name
         */
        AnnotationInfo(@NonNull String name) {
            this.name = name;
        }
    }

    /**
     * Read annotations.
     *
     * @param codeIndex
     *            the code index
     *
     * @return the list
     */
    @NonNull
    private List<AnnotationInfo> readAnnotations(@NonNegative int codeIndex) {
        int numAnnotations = readUnsignedShort(codeIndex);
        codeIndex += 2;

        List<AnnotationInfo> annotationInfos = new ArrayList<>(numAnnotations);

        for (int i = 0; i < numAnnotations; i++) {
            codeIndex = readAnnotation(annotationInfos, codeIndex);
        }

        return annotationInfos;
    }

    /**
     * Read annotation.
     *
     * @param currentAnnotations
     *            the current annotations
     * @param codeIndex
     *            the code index
     *
     * @return the int
     */
    @NonNegative
    private int readAnnotation(@NonNull List<AnnotationInfo> currentAnnotations, @NonNegative int codeIndex) {
        int cpTypeIndex = readUnsignedShort(codeIndex);
        codeIndex += 2;

        String annotationTypeDesc = getString(cpTypeIndex);

        readUnsignedShort(codeIndex);
        codeIndex += 2;

        // for (int i = 0; i < numElementValuePairs; i++) {
        // int cpElementNameIndex = readUnsignedShort(codeIndex);
        // codeIndex += 2;
        //
        // int tag = code[codeIndex++];
        // // TODO: continue implementing
        // }

        AnnotationInfo annotation = new AnnotationInfo(annotationTypeDesc);
        currentAnnotations.add(annotation);

        return codeIndex;
    }

    /**
     * Gets the fields end index.
     *
     * @return the fields end index
     */
    @NonNegative
    private int getFieldsEndIndex() {
        int codeIndex = fieldsEndIndex;

        if (codeIndex == 0) {
            codeIndex = cpEndIndex + 6;
            int interfaceCount = readUnsignedShort(codeIndex);
            codeIndex += 2 + 2 * interfaceCount;

            int fieldCount = readUnsignedShort(codeIndex);
            codeIndex += 2;

            for (int i = 0; i < fieldCount; i++) {
                codeIndex += 6;

                int attributeCount = readUnsignedShort(codeIndex);
                codeIndex += 2;

                codeIndex = readAttributes(attributeCount, null, codeIndex);
            }

            fieldsEndIndex = codeIndex;
        }

        return codeIndex;
    }

    /**
     * The Class MethodInfo.
     */
    public final class MethodInfo extends MemberInfo {
        /** The parameters. */
        @Nullable
        public String[] parameters;

        /**
         * Instantiates a new method info.
         *
         * @param accessFlags
         *            the access flags
         * @param name
         *            the name
         * @param desc
         *            the desc
         */
        MethodInfo(int accessFlags, @NonNull String name, @NonNull String desc) {
            super(accessFlags, name, desc);
        }

        /**
         * Checks if is method.
         *
         * @return true, if successful
         */
        public boolean isMethod() {
            return name.charAt(0) != '<';
        }

        /**
         * Checks if is constructor.
         *
         * @return true, if successful
         */
        public boolean isConstructor() {
            return "<init>".equals(name);
        }

        /**
         * Read attributes.
         *
         * @param attributeName
         *            the attribute name
         * @param codeIndex
         *            the code index
         */
        void readAttributes(@NonNull String attributeName, @NonNegative int codeIndex) {
            assert attributesToRead != null;

            if ("Code".equals(attributeName)) {
                if (attributesToRead.contains(Attribute.Parameters)) {
                    readParameters(codeIndex);
                }
            } else if ("Signature".equals(attributeName) && attributesToRead.contains(Attribute.Signature)) {
                readSignature(codeIndex);
            }
        }

        /**
         * Read parameters.
         *
         * @param codeIndex
         *            the code index
         */
        private void readParameters(@NonNegative int codeIndex) {
            codeIndex += 4;

            int codeLength = readInt(codeIndex);
            codeIndex += 4 + codeLength;

            int exceptionTableLength = readUnsignedShort(codeIndex);
            codeIndex += 2 + 8 * exceptionTableLength;

            int attributeCount = readUnsignedShort(codeIndex);
            codeIndex += 2;

            readParameters(attributeCount, codeIndex);
        }

        /**
         * Read parameters.
         *
         * @param attributeCount
         *            the attribute count
         * @param codeIndex
         *            the code index
         */
        private void readParameters(@NonNegative int attributeCount, @NonNegative int codeIndex) {
            for (int i = 0; i < attributeCount; i++) {
                int cpNameIndex = readUnsignedShort(codeIndex);
                codeIndex += 2;
                String attributeName = getString(cpNameIndex);

                int attributeLength = readInt(codeIndex);
                codeIndex += 4;

                if ("LocalVariableTable".equals(attributeName)) {
                    parameters = readParametersFromLocalVariableTable(codeIndex);
                    break;
                }

                codeIndex += attributeLength;
            }
        }

        /**
         * Read parameters from local variable table.
         *
         * @param codeIndex
         *            the code index
         *
         * @return the string[]
         */
        @Nullable
        private String[] readParametersFromLocalVariableTable(@NonNegative int codeIndex) {
            int localVariableTableLength = readUnsignedShort(codeIndex);
            codeIndex += 2;

            int arraySize = getSumOfArgumentSizes(desc);

            if (arraySize == 0) {
                return null;
            }

            if (!isStatic()) {
                arraySize++;
            }

            String[] parameterNames = new String[arraySize];

            for (int i = 0; i < localVariableTableLength; i++) {
                codeIndex += 4;

                int cpLocalVarNameIndex = readUnsignedShort(codeIndex);
                codeIndex += 2;
                String localVarName = getString(cpLocalVarNameIndex);

                if ("this".equals(localVarName)) {
                    codeIndex += 4;
                    continue;
                }

                codeIndex += 2;

                int localVarIndex = readUnsignedShort(codeIndex);
                codeIndex += 2;

                if (localVarIndex < arraySize) {
                    parameterNames[localVarIndex] = localVarName;
                }
            }

            return compactArray(parameterNames);
        }

        /**
         * Get sum of argument sizes.
         *
         * @param memberDesc
         *            the member desc
         *
         * @return the int
         */
        @NonNegative
        private int getSumOfArgumentSizes(@NonNull String memberDesc) {
            int sum = 0;
            int i = 1;

            while (true) {
                char c = memberDesc.charAt(i);
                i++;

                switch (c) {
                    case ')':
                        return sum;
                    case 'L':
                        while (memberDesc.charAt(i) != ';') {
                            i++;
                        }
                        i++;
                        sum++;
                        break;
                    case '[':
                        while ((c = memberDesc.charAt(i)) == '[') {
                            i++;
                        }
                        if (isDoubleSizeType(c)) { // if the array element type is double size...
                            i++;
                            sum++; // ...then count it here, otherwise let the outer loop count it
                        }
                        break;
                    default:
                        if (isDoubleSizeType(c)) {
                            sum += 2;
                        } else {
                            sum++;
                        }
                        break;
                }
            }
        }

        /**
         * Is double size type.
         *
         * @param typeCode
         *            the type code
         *
         * @return true, if successful
         */
        private boolean isDoubleSizeType(char typeCode) {
            return typeCode == 'D' || typeCode == 'J';
        }

        /**
         * Compact array.
         *
         * @param arrayPossiblyWithNulls
         *            the array possibly with nulls
         *
         * @return the string[]
         */
        @Nullable
        private String[] compactArray(@NonNull String[] arrayPossiblyWithNulls) {
            int n = arrayPossiblyWithNulls.length;
            int j = n - 1;
            int i = 0;

            while (i < j) {
                if (arrayPossiblyWithNulls[i] == null) {
                    System.arraycopy(arrayPossiblyWithNulls, i + 1, arrayPossiblyWithNulls, i, j - i);
                    arrayPossiblyWithNulls[j] = null;
                    j--;
                } else {
                    i++;
                }
            }

            return n == 1 && arrayPossiblyWithNulls[0] == null ? null : arrayPossiblyWithNulls;
        }

        /**
         * Read signature.
         *
         * @param codeIndex
         *            the code index
         */
        private void readSignature(@NonNegative int codeIndex) {
            int cpSignatureIndex = readUnsignedShort(codeIndex);
            signature = getString(cpSignatureIndex);
        }
    }

    /**
     * Gets the methods.
     *
     * @return the methods
     */
    @NonNull
    public List<MethodInfo> getMethods() {
        int codeIndex = getFieldsEndIndex();
        int methodCount = readUnsignedShort(codeIndex);
        codeIndex += 2;

        List<MethodInfo> methods = new ArrayList<>(methodCount);

        for (int i = 0; i < methodCount; i++) {
            int accessFlags = readUnsignedShort(codeIndex);
            codeIndex += 2;

            int cpNameIndex = readUnsignedShort(codeIndex);
            codeIndex += 2;
            String methodName = getString(cpNameIndex);

            int cpDescIndex = readUnsignedShort(codeIndex);
            codeIndex += 2;
            String methodDesc = getString(cpDescIndex);

            int attributeCount = readUnsignedShort(codeIndex);
            codeIndex += 2;

            MethodInfo methodInfo = new MethodInfo(accessFlags, methodName, methodDesc);
            codeIndex = readAttributes(attributeCount, methodInfo, codeIndex);
            methods.add(methodInfo);
        }

        methodsEndIndex = codeIndex;
        return methods;
    }

    /**
     * Gets the methods end index.
     *
     * @return the methods end index
     */
    @NonNegative
    private int getMethodsEndIndex() {
        int codeIndex = methodsEndIndex;

        if (codeIndex == 0) {
            codeIndex = getFieldsEndIndex();

            int methodCount = readUnsignedShort(codeIndex);
            codeIndex += 2;

            for (int i = 0; i < methodCount; i++) {
                codeIndex += 6;

                int attributeCount = readUnsignedShort(codeIndex);
                codeIndex += 2;

                codeIndex = readAttributes(attributeCount, null, codeIndex);
            }

            methodsEndIndex = codeIndex;
        }

        return codeIndex;
    }

    /**
     * Gets the annotations.
     *
     * @return the annotations
     */
    @NonNull
    public List<AnnotationInfo> getAnnotations() {
        if (annotations == null) {
            int codeIndex = getMethodsEndIndex();
            int attributeCount = readUnsignedShort(codeIndex);
            codeIndex += 2;

            readAttributes(attributeCount, this, codeIndex);

            if (annotations == null) {
                annotations = List.of();
            }
        }

        return annotations;
    }
}
