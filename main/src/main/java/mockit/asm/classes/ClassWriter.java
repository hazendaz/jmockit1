/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import static mockit.internal.util.Utilities.sameInstance;

import java.util.ArrayList;
import java.util.List;

import mockit.asm.BaseWriter;
import mockit.asm.SignatureWriter;
import mockit.asm.constantPool.AttributeWriter;
import mockit.asm.constantPool.ConstantPoolGeneration;
import mockit.asm.constantPool.DynamicItem;
import mockit.asm.fields.FieldVisitor;
import mockit.asm.jvmConstants.ClassVersion;
import mockit.asm.methods.MethodWriter;
import mockit.asm.util.ByteVector;
import mockit.asm.util.MethodHandle;
import mockit.internal.util.ClassLoad;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * A {@link ClassVisitor} that generates classes in bytecode form, that is, a byte array conforming to the
 * <a href="https://docs.oracle.com/javase/specs/jvms/se11/html/jvms-4.html">Java class file format</a>.
 * <p>
 * It can be used alone, to generate a Java class "from scratch", or with one or more {@link ClassReader} and adapter
 * class visitor to generate a modified class from one or more existing Java classes.
 */
@SuppressWarnings({ "OverlyCoupledClass", "ClassWithTooManyFields" })
public final class ClassWriter extends ClassVisitor {
    /**
     * The class bytecode from which this class writer will generate a new/modified class.
     */
    public final byte @NonNull [] code;

    /** The original major version. */
    private final int originalMajorVersion;
    /** The original minor version. */
    private final int originalMinorVersion;
    /** The class version. */
    private int classVersion;

    /**
     * The constant pool item that contains the internal name of this class.
     */
    @NonNegative
    private int nameItemIndex;

    /**
     * The internal name of this class.
     */
    private String thisName;

    /**
     * The constant pool item that contains the internal name of the super class of this class.
     */
    @NonNegative
    private int superNameItemIndex;

    /** The attribute writers. */
    @NonNull
    private final List<AttributeWriter> attributeWriters;
    /** The bootstrap methods writer. */
    @Nullable
    final BootstrapMethodsWriter bootstrapMethodsWriter;
    /** The interface writer. */
    @Nullable
    private InterfaceWriter interfaceWriter;
    /** The inner classes writer. */
    @Nullable
    private InnerClassesWriter innerClassesWriter;
    /** The fields. */
    @NonNull
    private final List<FieldVisitor> fields;
    /** The methods. */
    @NonNull
    private final List<MethodWriter> methods;

    /**
     * Initializes a new class writer, applying the following two optimizations that are useful for "mostly add"
     * bytecode transformations:
     * <ul>
     * <li>The constant pool from the original class is copied as is in the new class, which saves time. New constant
     * pool entries will be added at the end if necessary, but unused constant pool entries <i>won't be
     * removed</i>.</li>
     * <li>Methods that are not transformed are copied as is in the new class, directly from the original class bytecode
     * (i.e. without emitting visit events for all the method instructions), which saves a <i>lot</i> of time.
     * Untransformed methods are detected by the fact that the {@link ClassReader} receives <code>MethodVisitor</code>
     * objects that come from a <code>ClassWriter</code> (and not from any other {@link ClassVisitor} instance).</li>
     * </ul>
     *
     * @param classReader
     *            the {@link ClassReader} used to read the original class; it will be used to copy the entire constant
     *            pool from the original class and also to copy other fragments of original bytecode where applicable
     */
    public ClassWriter(@NonNull ClassReader classReader) {
        code = classReader.code;
        originalMajorVersion = classReader.getVersion();
        originalMinorVersion = classReader.minorVersion;
        classVersion = originalMajorVersion;

        cp = new ConstantPoolGeneration();

        bootstrapMethodsWriter = classReader.positionAtBootstrapMethodsAttribute()
                ? new BootstrapMethodsWriter(cp, classReader)
                : null;
        new ConstantPoolCopying(classReader, this).copyPool(bootstrapMethodsWriter);

        attributeWriters = new ArrayList<>(5);

        if (bootstrapMethodsWriter != null) {
            attributeWriters.add(bootstrapMethodsWriter);
        }

        fields = new ArrayList<>();
        methods = new ArrayList<>();
    }

    /**
     * Gets the class version.
     *
     * @return the class version
     */
    public int getClassVersion() {
        return classVersion;
    }

    /**
     * Gets the internal class name.
     *
     * @return the internal class name
     */
    public String getInternalClassName() {
        return thisName;
    }

    @Override
    public void visit(int version, int access, @NonNull String name, @NonNull ClassInfo additionalInfo) {
        classVersion = version;
        classOrMemberAccess = access;
        nameItemIndex = cp.newClass(name);
        thisName = name;

        createMarkerAttributes(version);

        String superName = additionalInfo.superName;
        superNameItemIndex = superName == null ? 0 : cp.newClass(superName);

        createInterfaceWriterIfApplicable(additionalInfo.interfaces);
        createSignatureWriterIfApplicable(additionalInfo.signature);
        createSourceFileWriterIfApplicable(additionalInfo.sourceFileName);
        createNestWritersIfApplicable(additionalInfo.hostClassName, additionalInfo.nestMembers);
        createPermittedSubclassesWriterIfApplicable(additionalInfo.permittedSubclasses);
        if (sameInstance(additionalInfo.sourceCode, code) && name.equals(additionalInfo.sourceName)) {
            copyClassAttribute(additionalInfo.recordOffset);
            copyClassAttribute(additionalInfo.enclosingMethodOffset);
        }

        if (superName != null) {
            ClassLoad.addSuperClass(name, superName);
        }
    }

    /**
     * Copy the entire attribute_info, including nested record component signatures and annotations.
     *
     * @param offset
     *            the offset
     */
    private void copyClassAttribute(int offset) {
        if (offset == 0) {
            return;
        }
        int length = java.nio.ByteBuffer.wrap(code).getInt(offset - 4);
        attributeWriters.add(new AttributeWriter(cp) {
            @Override
            public int getSize() {
                return 6 + length;
            }

            @Override
            public void put(@NonNull ByteVector out) {
                out.putByteArray(code, offset - 6, getSize());
            }
        });
    }

    /**
     * Create interface writer if applicable.
     *
     * @param interfaces
     *            the interfaces
     */
    private void createInterfaceWriterIfApplicable(String @NonNull [] interfaces) {
        if (interfaces.length > 0) {
            interfaceWriter = new InterfaceWriter(cp, interfaces);
        }
    }

    /**
     * Create signature writer if applicable.
     *
     * @param signature
     *            the signature
     */
    private void createSignatureWriterIfApplicable(@Nullable String signature) {
        if (signature != null) {
            attributeWriters.add(new SignatureWriter(cp, signature));
        }
    }

    /**
     * Create source file writer if applicable.
     *
     * @param sourceFileName
     *            the source file name
     */
    private void createSourceFileWriterIfApplicable(@Nullable String sourceFileName) {
        if (sourceFileName != null) {
            attributeWriters.add(new SourceFileWriter(cp, sourceFileName));
        }
    }

    /**
     * Create nest writers if applicable.
     *
     * @param hostClassName
     *            the host class name
     * @param memberClassNames
     *            the member class names
     */
    private void createNestWritersIfApplicable(@Nullable String hostClassName, String @Nullable [] memberClassNames) {
        if (hostClassName != null) {
            attributeWriters.add(new NestHostWriter(cp, hostClassName));
        } else if (memberClassNames != null) {
            attributeWriters.add(new NestMembersWriter(cp, memberClassNames));
        }
    }

    /**
     * Create permitted subclasses writer if applicable.
     *
     * @param permittedSubclasses
     *            the permitted subclasses
     */
    private void createPermittedSubclassesWriterIfApplicable(String @Nullable [] permittedSubclasses) {
        if (permittedSubclasses != null) {
            attributeWriters.add(new PermittedSubclassesWriter(cp, permittedSubclasses));
        }
    }

    @Override
    public void visitInnerClass(@NonNull String name, @Nullable String outerName, @Nullable String innerName,
            int access) {
        if (innerClassesWriter == null) {
            innerClassesWriter = new InnerClassesWriter(cp);
            attributeWriters.add(innerClassesWriter);
        }

        innerClassesWriter.add(name, outerName, innerName, access);
    }

    @NonNull
    @Override
    public FieldVisitor visitField(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable Object value) {
        FieldVisitor field = new FieldVisitor(this, access, name, desc, signature, value);
        fields.add(field);
        return field;
    }

    @NonNull
    @Override
    public MethodWriter visitMethod(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            String @Nullable [] exceptions) {
        boolean computeFrames = classVersion >= ClassVersion.V7;
        MethodWriter method = new MethodWriter(this, access, name, desc, signature, exceptions, computeFrames);
        methods.add(method);
        return method;
    }

    /**
     * Returns the bytecode of the class that was built with this class writer.
     */
    @Override
    public byte @NonNull [] toByteArray() {
        cp.checkConstantPoolMaxSize();

        int size = getBytecodeSize(); // the real size of the bytecode of this class

        // Allocates a byte vector of this size, in order to avoid unnecessary arraycopy operations in the
        // ByteVector.enlarge() method.
        ByteVector out = new ByteVector(size);

        putClassAttributes(out);
        putAnnotations(out);
        return out.getData();
    }

    /**
     * Gets the bytecode size.
     *
     * @return the bytecode size
     */
    @NonNegative
    private int getBytecodeSize() {
        int size = 24 + getMarkerAttributesSize() + getFieldsSize() + getMethodsSize();

        if (interfaceWriter != null) {
            size += interfaceWriter.getSize();
        }

        for (AttributeWriter attributeWriter : attributeWriters) {
            size += attributeWriter.getSize();
        }

        return size + getAnnotationsSize() + cp.getSize();
    }

    /**
     * Gets the fields size.
     *
     * @return the fields size
     */
    @NonNegative
    private int getFieldsSize() {
        int size = 0;

        for (FieldVisitor fv : fields) {
            size += fv.getSize();
        }

        return size;
    }

    /**
     * Gets the methods size.
     *
     * @return the methods size
     */
    @NonNegative
    private int getMethodsSize() {
        int size = 0;

        for (MethodWriter mb : methods) {
            size += mb.getSize();
        }

        return size;
    }

    /**
     * Put class attributes.
     *
     * @param out
     *            the out
     */
    private void putClassAttributes(@NonNull ByteVector out) {
        // Generated implementations and upgraded legacy classes can target a different major version.
        int minorVersion = classVersion == originalMajorVersion ? originalMinorVersion : 0;
        out.putInt(0xCAFEBABE).putShort(minorVersion).putShort(classVersion);
        cp.put(out);

        putAccess(out, 0);
        out.putShort(nameItemIndex).putShort(superNameItemIndex);

        if (interfaceWriter == null) {
            out.putShort(0);
        } else {
            interfaceWriter.put(out);
        }

        BaseWriter.put(out, fields);
        BaseWriter.put(out, methods);

        int attributeCount = getAttributeCount();
        out.putShort(attributeCount);

        for (AttributeWriter attributeWriter : attributeWriters) {
            attributeWriter.put(out);
        }

        putMarkerAttributes(out);
    }

    /**
     * Gets the attribute count.
     *
     * @return the attribute count
     */
    @NonNegative
    private int getAttributeCount() {
        int attributeCount = getMarkerAttributeCount() + attributeWriters.size();

        if (annotations != null) {
            attributeCount++;
        }

        return attributeCount;
    }

    /**
     * Add invoke dynamic reference.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     * @param bsm
     *            the bsm
     * @param bsmArgs
     *            the bsm args
     *
     * @return the dynamic item
     */
    @NonNull
    public DynamicItem addInvokeDynamicReference(@NonNull String name, @NonNull String desc, @NonNull MethodHandle bsm,
            Object @NonNull... bsmArgs) {
        assert bootstrapMethodsWriter != null;
        return bootstrapMethodsWriter.addInvokeDynamicReference(name, desc, bsm, bsmArgs);
    }

    /**
     * Checks if is java6 or newer.
     *
     * @return true, if successful
     */
    public boolean isJava6OrNewer() {
        return classVersion >= ClassVersion.V6;
    }
}
