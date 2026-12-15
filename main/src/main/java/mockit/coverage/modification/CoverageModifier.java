/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.modification;

import static mockit.asm.jvmConstants.Access.ABSTRACT;
import static mockit.asm.jvmConstants.Access.ANNOTATION;
import static mockit.asm.jvmConstants.Access.ENUM;
import static mockit.asm.jvmConstants.Access.FINAL;
import static mockit.asm.jvmConstants.Access.INTERFACE;
import static mockit.asm.jvmConstants.Access.STATIC;
import static mockit.asm.jvmConstants.Access.SUPER;
import static mockit.asm.jvmConstants.Access.SYNTHETIC;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import mockit.asm.classes.ClassInfo;
import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassWriter;
import mockit.asm.classes.WrappingClassVisitor;
import mockit.asm.fields.FieldVisitor;
import mockit.asm.methods.MethodVisitor;
import mockit.asm.methods.MethodWriter;
import mockit.coverage.data.CoverageData;
import mockit.coverage.data.FileCoverageData;
import mockit.internal.ClassFile;

/**
 * The Class CoverageModifier.
 */
final class CoverageModifier extends WrappingClassVisitor {
    /** The inner class modifiers. */
    private static final Map<String, CoverageModifier> INNER_CLASS_MODIFIERS = new HashMap<>();
    /** The field modifiers to ignore. */
    private static final int FIELD_MODIFIERS_TO_IGNORE = FINAL + SYNTHETIC;

    /**
     * Recover modified byte code if available.
     *
     * @param innerClassName
     *            the inner class name
     *
     * @return the byte[]
     */
    @Nullable
    static byte[] recoverModifiedByteCodeIfAvailable(@NonNull String innerClassName) {
        CoverageModifier modifier = INNER_CLASS_MODIFIERS.remove(innerClassName);
        return modifier == null ? null : modifier.toByteArray();
    }

    /** The internal class name. */
    @Nullable
    private String internalClassName;
    /** The simple class name. */
    @Nullable
    private String simpleClassName;
    /** The source file name. */
    @NonNull
    private String sourceFileName;
    /** The file data. */
    @Nullable
    private FileCoverageData fileData;
    /** The for inner class. */
    private final boolean forInnerClass;
    /** The for enum class. */
    private boolean forEnumClass;
    /** The kind of top level type. */
    @Nullable
    private String kindOfTopLevelType;

    /**
     * Instantiates a new coverage modifier.
     *
     * @param cr
     *            the cr
     */
    CoverageModifier(@NonNull ClassReader cr) {
        this(cr, false);
    }

    /**
     * Instantiates a new coverage modifier.
     *
     * @param cr
     *            the cr
     * @param forInnerClass
     *            the for inner class
     */
    private CoverageModifier(@NonNull ClassReader cr, boolean forInnerClass) {
        super(new ClassWriter(cr));
        sourceFileName = "";
        this.forInnerClass = forInnerClass;
    }

    /**
     * Instantiates a new coverage modifier.
     *
     * @param cr
     *            the cr
     * @param other
     *            the other
     * @param simpleClassName
     *            the simple class name
     */
    private CoverageModifier(@NonNull ClassReader cr, @NonNull CoverageModifier other,
            @Nullable String simpleClassName) {
        this(cr, true);
        sourceFileName = other.sourceFileName;
        fileData = other.fileData;
        internalClassName = other.internalClassName;
        this.simpleClassName = simpleClassName;
    }

    @Override
    public void visit(int version, int access, @NonNull String name, @NonNull ClassInfo additionalInfo) {
        if ((access & SYNTHETIC) != 0) {
            throw new VisitInterruptedException();
        }

        boolean nestedType = name.indexOf('$') > 0;

        if (!nestedType && kindOfTopLevelType == null) {
            // noinspection ConstantConditions
            kindOfTopLevelType = getKindOfJavaType(access, additionalInfo.superName);
        }

        forEnumClass = (access & ENUM) != 0;

        String sourceFileDebugName = getSourceFileDebugName(additionalInfo);

        if (!forInnerClass) {
            extractClassAndSourceFileName(name);

            boolean cannotModify = (access & ANNOTATION) != 0;

            if (cannotModify) {
                throw VisitInterruptedException.INSTANCE;
            }

            registerAsInnerClassModifierIfApplicable(access, name, nestedType);
            createFileData(sourceFileDebugName);
        }

        cw.visit(version, access, name, additionalInfo);
    }

    /**
     * Get kind of java type.
     *
     * @param typeModifiers
     *            the type modifiers
     * @param superName
     *            the super name
     *
     * @return the string
     */
    @NonNull
    private static String getKindOfJavaType(int typeModifiers, @NonNull String superName) {
        if ((typeModifiers & ANNOTATION) != 0) {
            return "ant";
        }
        if ((typeModifiers & INTERFACE) != 0) {
            return "itf";
        }
        if ((typeModifiers & ENUM) != 0) {
            return "enm";
        }
        if ((typeModifiers & ABSTRACT) != 0) {
            return "absCls";
        }
        if (superName.endsWith("Exception") || superName.endsWith("Error")) {
            return "exc";
        }
        return "cls";
    }

    /**
     * Get source file debug name.
     *
     * @param additionalInfo
     *            the additional info
     *
     * @return the string
     */
    @NonNull
    private static String getSourceFileDebugName(@NonNull ClassInfo additionalInfo) {
        String sourceFileDebugName = additionalInfo.sourceFileName;

        if (sourceFileDebugName == null || !sourceFileDebugName.endsWith(".java")) {
            throw VisitInterruptedException.INSTANCE;
        }

        return sourceFileDebugName;
    }

    /**
     * Extract class and source file name.
     *
     * @param className
     *            the class name
     */
    private void extractClassAndSourceFileName(@NonNull String className) {
        internalClassName = className;
        int p = className.lastIndexOf('/');

        if (p < 0) {
            simpleClassName = className;
            sourceFileName = "";
        } else {
            simpleClassName = className.substring(p + 1);
            sourceFileName = className.substring(0, p + 1);
        }
    }

    /**
     * Register as inner class modifier if applicable.
     *
     * @param access
     *            the access
     * @param name
     *            the name
     * @param nestedType
     *            the nested type
     */
    private void registerAsInnerClassModifierIfApplicable(int access, @NonNull String name, boolean nestedType) {
        if (!forEnumClass && (access & SUPER) != 0 && nestedType) {
            INNER_CLASS_MODIFIERS.put(name.replace('/', '.'), this);
        }
    }

    /**
     * Create file data.
     *
     * @param sourceFileDebugName
     *            the source file debug name
     */
    private void createFileData(@NonNull String sourceFileDebugName) {
        sourceFileName += sourceFileDebugName;
        fileData = CoverageData.instance().getOrAddFile(sourceFileName, kindOfTopLevelType);
    }

    @Override
    public void visitInnerClass(@NonNull String name, @Nullable String outerName, @Nullable String innerName,
            int access) {
        cw.visitInnerClass(name, outerName, innerName, access);

        if (forInnerClass || isSyntheticOrEnumClass(access) || !isNestedInsideClassBeingModified(name, outerName)) {
            return;
        }

        String innerClassName = name.replace('/', '.');

        if (INNER_CLASS_MODIFIERS.containsKey(innerClassName)) {
            return;
        }

        ClassReader innerCR = ClassFile.createClassReader(CoverageModifier.class.getClassLoader(), name);

        if (innerCR != null) {
            CoverageModifier innerClassModifier = new CoverageModifier(innerCR, this, innerName);
            innerCR.accept(innerClassModifier);
            INNER_CLASS_MODIFIERS.put(innerClassName, innerClassModifier);
        }
    }

    /**
     * Is synthetic or enum class.
     *
     * @param access
     *            the access
     *
     * @return true, if successful
     */
    private static boolean isSyntheticOrEnumClass(int access) {
        return (access & SYNTHETIC) != 0 || access == STATIC + ENUM;
    }

    /**
     * Is nested inside class being modified.
     *
     * @param internalName
     *            the internal name
     * @param outerName
     *            the outer name
     *
     * @return true, if successful
     */
    private boolean isNestedInsideClassBeingModified(@NonNull String internalName, @Nullable String outerName) {
        String className = outerName == null ? internalName : outerName;
        int p = className.indexOf('$');
        String outerClassName = p < 0 ? className : className.substring(0, p);

        return outerClassName.equals(internalClassName);
    }

    @Override
    public FieldVisitor visitField(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable Object value) {
        if (fileData != null && simpleClassName != null && (access & FIELD_MODIFIERS_TO_IGNORE) == 0) {
            fileData.dataCoverageInfo.addField(simpleClassName, name, (access & STATIC) != 0);
        }

        return cw.visitField(access, name, desc, signature, value);
    }

    @Override
    public MethodVisitor visitMethod(int access, @NonNull String name, @NonNull String desc, @Nullable String signature,
            @Nullable String[] exceptions) {
        MethodWriter mw = cw.visitMethod(access, name, desc, signature, exceptions);

        if ((access & SYNTHETIC) != 0 || fileData == null || "<clinit>".equals(name) && forEnumClass) {
            return mw;
        }

        return new MethodModifier(mw, sourceFileName, fileData);
    }
}
