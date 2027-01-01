/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import static mockit.internal.util.Utilities.sameInstance;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.ProtectionDomain;

import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.util.Utilities;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class TestedClass.
 */
public final class TestedClass {
    /** The declared type. */
    @NonNull
    final Type declaredType;
    /** The declared class. */
    @NonNull
    final Class<?> declaredClass;
    /** The target class. */
    @NonNull
    public final Class<?> targetClass;
    /** The reflection. */
    @NonNull
    public final GenericTypeReflection reflection;
    /** The protection domain of tested class. */
    @NonNull
    final ProtectionDomain protectionDomainOfTestedClass;
    /** The code location parent path. */
    @Nullable
    final String codeLocationParentPath;
    /** The name of tested class. */
    @NonNull
    public final String nameOfTestedClass;
    /** The parent. */
    @Nullable
    public final TestedClass parent;
    /** The test class. */
    @Nullable
    public Class<?> testClass;

    /**
     * Instantiates a new tested class.
     *
     * @param declaredType
     *            the declared type
     * @param targetClass
     *            the target class
     */
    public TestedClass(@NonNull Type declaredType, @NonNull Class<?> targetClass) {
        this(declaredType, targetClass, null);
    }

    /**
     * Instantiates a new tested class.
     *
     * @param declaredType
     *            the declared type
     * @param targetClass
     *            the target class
     * @param parent
     *            the parent
     */
    public TestedClass(@NonNull Type declaredType, @NonNull Class<?> targetClass, @Nullable TestedClass parent) {
        this.declaredType = declaredType;
        declaredClass = Utilities.getClassType(declaredType);
        this.targetClass = targetClass;
        reflection = new GenericTypeReflection(declaredClass, declaredType, false);
        protectionDomainOfTestedClass = declaredClass.getProtectionDomain();
        CodeSource codeSource = protectionDomainOfTestedClass.getCodeSource();
        if (codeSource == null || codeSource.getLocation() == null) {
            codeLocationParentPath = null;
        } else {
            URI location;
            try {
                location = codeSource.getLocation().toURI();
            } catch (URISyntaxException e) {
                location = null;
            }
            codeLocationParentPath = Path.of(location).getParent().toString();
        }
        nameOfTestedClass = declaredClass.getName();
        this.parent = parent;
    }

    /**
     * Gets the declared class.
     *
     * @return the declared class
     */
    @NonNull
    public Class<?> getDeclaredClass() {
        return declaredClass;
    }

    /**
     * Is class from same module or system as tested class.
     *
     * @param anotherClass
     *            the another class
     *
     * @return true, if successful
     */
    public boolean isClassFromSameModuleOrSystemAsTestedClass(@NonNull Class<?> anotherClass) {
        if (anotherClass.getClassLoader() == null) {
            return false;
        }

        ProtectionDomain anotherProtectionDomain = anotherClass.getProtectionDomain();

        if (anotherProtectionDomain == null) {
            return false;
        }

        if (sameInstance(anotherProtectionDomain, protectionDomainOfTestedClass)) {
            return true;
        }

        CodeSource anotherCodeSource = anotherProtectionDomain.getCodeSource();

        if (anotherCodeSource == null || anotherCodeSource.getLocation() == null) {
            return false;
        }

        if (codeLocationParentPath != null) {
            try {
                URI anotherClassPath = anotherCodeSource.getLocation().toURI();
                String anotherClassParentPath = Path.of(anotherClassPath).getParent().toString();

                if (anotherClassParentPath.equals(codeLocationParentPath)) {
                    return true;
                }
            } catch (URISyntaxException e) {
                return false;
            }
        }

        return isInSameSubpackageAsTestedClass(anotherClass);
    }

    /**
     * Is in same subpackage as tested class.
     *
     * @param anotherClass
     *            the another class
     *
     * @return true, if successful
     */
    private boolean isInSameSubpackageAsTestedClass(@NonNull Class<?> anotherClass) {
        String nameOfAnotherClass = anotherClass.getName();
        int p1 = nameOfAnotherClass.indexOf('.');
        int p2 = nameOfTestedClass.indexOf('.');
        boolean differentPackages = p1 != p2 || p1 == -1;

        if (differentPackages) {
            return false;
        }

        p1 = nameOfAnotherClass.indexOf('.', p1 + 1);
        p2 = nameOfTestedClass.indexOf('.', p2 + 1);
        boolean eitherClassDirectlyInFirstPackageLevel = p1 == -1 || p2 == -1;

        if (eitherClassDirectlyInFirstPackageLevel) {
            return true;
        }

        boolean differentSubpackages = p1 != p2;

        return !differentSubpackages && nameOfAnotherClass.substring(0, p1).equals(nameOfTestedClass.substring(0, p2));
    }
}
