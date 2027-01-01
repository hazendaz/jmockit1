/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.capturing;

import static mockit.internal.util.GeneratedClasses.isExternallyGeneratedSubclass;
import static mockit.internal.util.GeneratedClasses.isGeneratedClass;
import static mockit.internal.util.Utilities.sameInstance;

import java.security.ProtectionDomain;

import org.checkerframework.checker.index.qual.NonNegative;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class CapturedType.
 */
final class CapturedType {
    /** The jmockit domain. */
    private static final ProtectionDomain JMOCKIT_DOMAIN = CapturedType.class.getProtectionDomain();

    /** The base type. */
    @NonNull
    final Class<?> baseType;

    /**
     * Instantiates a new captured type.
     *
     * @param baseType
     *            the base type
     */
    CapturedType(@NonNull Class<?> baseType) {
        this.baseType = baseType;
    }

    /**
     * Is to be captured.
     *
     * @param aClass
     *            the a class
     *
     * @return true, if successful
     */
    boolean isToBeCaptured(@NonNull Class<?> aClass) {
        if (aClass == baseType || aClass.isArray() || !baseType.isAssignableFrom(aClass)
                || extendsJMockitBaseType(aClass)) {
            return false;
        }

        return !aClass.isInterface() && !isNotToBeCaptured(aClass.getProtectionDomain(), aClass.getName());
    }

    /**
     * Extends j mockit base type.
     *
     * @param aClass
     *            the a class
     *
     * @return true, if successful
     */
    @SuppressWarnings("UnnecessaryFullyQualifiedName")
    private static boolean extendsJMockitBaseType(@NonNull Class<?> aClass) {
        return mockit.MockUp.class.isAssignableFrom(aClass) || mockit.Expectations.class.isAssignableFrom(aClass)
                || mockit.Verifications.class.isAssignableFrom(aClass)
                || mockit.Delegate.class.isAssignableFrom(aClass);
    }

    /**
     * Is not to be captured.
     *
     * @param pd
     *            the pd
     * @param classNameOrDesc
     *            the class name or desc
     *
     * @return true, if successful
     */
    static boolean isNotToBeCaptured(@Nullable ProtectionDomain pd, @NonNull String classNameOrDesc) {
        return sameInstance(pd, JMOCKIT_DOMAIN) || classNameOrDesc.endsWith("Test")
                || isNonEligibleInternalJDKClass(classNameOrDesc) || isNonEligibleStandardJavaClass(classNameOrDesc)
                || isNonEligibleClassFromIDERuntime(classNameOrDesc)
                || isNonEligibleClassFromThirdPartyLibrary(classNameOrDesc) || isGeneratedClass(classNameOrDesc)
                || isExternallyGeneratedSubclass(classNameOrDesc);
    }

    /**
     * Is non eligible internal jdk class.
     *
     * @param classNameOrDesc
     *            the class name or desc
     *
     * @return true, if successful
     */
    private static boolean isNonEligibleInternalJDKClass(@NonNull String classNameOrDesc) {
        return classNameOrDesc.startsWith("jdk/")
                || (classNameOrDesc.startsWith("sun") && !hasSubPackage(classNameOrDesc, 4, "management"))
                || (classNameOrDesc.startsWith("com") && hasSubPackage(classNameOrDesc, 4, "sun")
                        && !hasSubPackages(classNameOrDesc, 8, "proxy org"));
    }

    /**
     * Is non eligible standard java class.
     *
     * @param classNameOrDesc
     *            the class name or desc
     *
     * @return true, if successful
     */
    private static boolean isNonEligibleStandardJavaClass(@NonNull String classNameOrDesc) {
        return classNameOrDesc.startsWith("java") && !hasSubPackage(classNameOrDesc, 10, "concurrent");
    }

    /**
     * Is non eligible class from ide runtime.
     *
     * @param classNameOrDesc
     *            the class name or desc
     *
     * @return true, if successful
     */
    private static boolean isNonEligibleClassFromIDERuntime(@NonNull String classNameOrDesc) {
        return classNameOrDesc.startsWith("com") && hasSubPackage(classNameOrDesc, 4, "intellij");
    }

    /**
     * Is non eligible class from third party library.
     *
     * @param classNameOrDesc
     *            the class name or desc
     *
     * @return true, if successful
     */
    private static boolean isNonEligibleClassFromThirdPartyLibrary(@NonNull String classNameOrDesc) {
        return classNameOrDesc.startsWith("junit") || (classNameOrDesc.startsWith("org")
                && hasSubPackages(classNameOrDesc, 4, "junit testng hamcrest gradle"));
    }

    /**
     * Has sub package.
     *
     * @param nameOrDesc
     *            the name or desc
     * @param offset
     *            the offset
     * @param subPackage
     *            the sub package
     *
     * @return true, if successful
     */
    private static boolean hasSubPackage(@NonNull String nameOrDesc, @NonNegative int offset,
            @NonNull String subPackage) {
        return nameOrDesc.regionMatches(offset, subPackage, 0, subPackage.length());
    }

    /**
     * Has sub packages.
     *
     * @param nameOrDesc
     *            the name or desc
     * @param offset
     *            the offset
     * @param subPackages
     *            the sub packages
     *
     * @return true, if successful
     */
    private static boolean hasSubPackages(@NonNull String nameOrDesc, @NonNegative int offset,
            @NonNull String subPackages) {
        int subPackageStart = 0;
        int subPackageEnd;

        do {
            subPackageEnd = subPackages.indexOf(' ', subPackageStart);
            int subPackageLength = (subPackageEnd > 0 ? subPackageEnd : subPackages.length()) - subPackageStart;

            if (nameOrDesc.regionMatches(offset, subPackages, subPackageStart, subPackageLength)) {
                return true;
            }

            subPackageStart = subPackageEnd + 1;
        } while (subPackageEnd > 0);

        return false;
    }
}
