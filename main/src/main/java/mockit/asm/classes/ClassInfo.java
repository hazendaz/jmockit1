/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.classes;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * Holds additional information about a classfile: {@link #signature}, {@link #superName}, {@link #interfaces},
 * {@link #hostClassName}.
 */
public final class ClassInfo {
    // Raw class attributes refer to the original constant pool. Generated classes have no source.
    /** The source code. */
    @Nullable
    byte[] sourceCode;
    /** The source name. */
    @Nullable
    String sourceName;
    /** The record offset. */
    int recordOffset;
    /** The enclosing method offset. */
    int enclosingMethodOffset;

    /** The no interfaces. */
    private static final String[] NO_INTERFACES = {};

    /**
     * The internal names of the class's interfaces, if any.
     */
    @NonNull
    public String[] interfaces = NO_INTERFACES;

    /**
     * The internal name of the super class. For interfaces, the super class is {@link Object}. Is <code>null</code>
     * only for the {@link Object} class.
     */
    @Nullable
    public String superName;

    /**
     * The generic signature of the class. Is <code>null</code> when the class is not a generic one, and does not extend
     * or implement generic classes or interfaces.
     */
    @Nullable
    public String signature;

    /**
     * The name of the source file from which the class was compiled, if available.
     */
    @Nullable
    public String sourceFileName;

    /**
     * The internal name of the host class, if the class is part of a nest (Java 11+ only).
     */
    @Nullable
    String hostClassName;

    /**
     * The names of the classes that are members of the nest defined by the nest host class, if any (Java 11+ only).
     */
    @Nullable
    String[] nestMembers;

    /**
     * The internal names of the permitted direct subclasses of this sealed class, if any (Java 17+ only). Carried
     * verbatim so a redefined class keeps the same PermittedSubclasses attribute the JVM requires to stay unchanged.
     */
    @Nullable
    String[] permittedSubclasses;

    /**
     * Instantiates a new class info.
     */
    public ClassInfo() {
    }
}
