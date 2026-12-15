/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.state;

import static java.lang.reflect.Modifier.INTERFACE;
import static java.lang.reflect.Modifier.PUBLIC;
import static java.lang.reflect.Modifier.isPublic;

import static mockit.asm.types.JavaType.getInternalName;
import static mockit.internal.util.Utilities.containsReference;
import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import mockit.internal.expectations.MockingFilters;
import mockit.internal.expectations.mocking.CascadingTypeRedefinition;
import mockit.internal.expectations.mocking.InstanceFactory;
import mockit.internal.reflection.GenericTypeReflection;
import mockit.internal.reflection.RealMethodOrConstructor;
import mockit.internal.state.TestRun;
import mockit.internal.util.DefaultValues;

/**
 * The Class MockedTypeCascade.
 */
public final class MockedTypeCascade {
    /** The cascading types. */
    @NonNull
    private static final CascadingTypes CASCADING_TYPES = TestRun.getExecutingTest().getCascadingTypes();
    /** The public interface. */
    private static final int PUBLIC_INTERFACE = PUBLIC + INTERFACE;

    /** The from mock field. */
    final boolean fromMockField;
    /** The mocked type. */
    @NonNull
    private final Type mockedType;
    /** The mocked type desc. */
    @NonNull
    final String mockedTypeDesc;
    /** The mocked class. */
    @Nullable
    Class<?> mockedClass;
    /** The generic reflection. */
    @Nullable
    private GenericTypeReflection genericReflection;
    /** The cascaded types and mocks. */
    @NonNull
    private final Map<String, Type> cascadedTypesAndMocks;
    /** The cascading instances. */
    @NonNull
    private final List<Object> cascadingInstances;

    /**
     * Instantiates a new mocked type cascade.
     *
     * @param fromMockField
     *            the from mock field
     * @param mockedType
     *            the mocked type
     * @param mockedTypeDesc
     *            the mocked type desc
     */
    MockedTypeCascade(boolean fromMockField, @NonNull Type mockedType, @NonNull String mockedTypeDesc) {
        this.fromMockField = fromMockField;
        this.mockedType = mockedType;
        this.mockedTypeDesc = mockedTypeDesc;
        cascadedTypesAndMocks = new ConcurrentHashMap<>(4);
        cascadingInstances = new CopyOnWriteArrayList<>();
    }

    /**
     * Get mock.
     *
     * @param mockedTypeDesc
     *            the mocked type desc
     * @param mockedMethodNameAndDesc
     *            the mocked method name and desc
     * @param mockInstance
     *            the mock instance
     * @param returnTypeDesc
     *            the return type desc
     * @param returnType
     *            the return type
     *
     * @return the object
     */
    @Nullable
    public static Object getMock(@NonNull String mockedTypeDesc, @NonNull String mockedMethodNameAndDesc,
            @Nullable Object mockInstance, @NonNull String returnTypeDesc, @NonNull Class<?> returnType) {
        MockedTypeCascade cascade = CASCADING_TYPES.getCascade(mockedTypeDesc, mockInstance);

        if (cascade == null) {
            return null;
        }

        String cascadedReturnTypeDesc = getReturnTypeIfCascadingSupportedForIt(returnTypeDesc);

        if (cascadedReturnTypeDesc == null) {
            return null;
        }

        return cascade.getCascadedInstance(mockedMethodNameAndDesc, cascadedReturnTypeDesc, returnType);
    }

    /**
     * Get mock.
     *
     * @param mockedTypeDesc
     *            the mocked type desc
     * @param mockedMethodNameAndDesc
     *            the mocked method name and desc
     * @param mockInstance
     *            the mock instance
     * @param returnTypeDesc
     *            the return type desc
     * @param genericSignature
     *            the generic signature
     *
     * @return the object
     */
    @Nullable
    public static Object getMock(@NonNull String mockedTypeDesc, @NonNull String mockedMethodNameAndDesc,
            @Nullable Object mockInstance, @NonNull String returnTypeDesc, @Nullable String genericSignature) {
        char typeCode = returnTypeDesc.charAt(0);

        if (typeCode != 'L') {
            return null;
        }

        MockedTypeCascade cascade = CASCADING_TYPES.getCascade(mockedTypeDesc, mockInstance);

        if (cascade == null) {
            return null;
        }

        String resolvedReturnTypeDesc = null;

        if (genericSignature != null) {
            resolvedReturnTypeDesc = cascade.getGenericReturnType(mockedTypeDesc, genericSignature);
        }

        if (resolvedReturnTypeDesc == null) {
            resolvedReturnTypeDesc = getReturnTypeIfCascadingSupportedForIt(returnTypeDesc);

            if (resolvedReturnTypeDesc == null) {
                return null;
            }
        } else if (resolvedReturnTypeDesc.charAt(0) == '[') {
            return DefaultValues.computeForArrayType(resolvedReturnTypeDesc);
        }

        return cascade.getCascadedInstance(mockedMethodNameAndDesc, resolvedReturnTypeDesc, mockInstance);
    }

    /**
     * Get generic return type.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param genericSignature
     *            the generic signature
     *
     * @return the string
     */
    @Nullable
    private String getGenericReturnType(@NonNull String ownerTypeDesc, @NonNull String genericSignature) {
        String resolvedSignature = getGenericReflection().resolveSignature(ownerTypeDesc, genericSignature);
        String returnTypeDesc = resolvedSignature.substring(resolvedSignature.indexOf(')') + 1);

        if (returnTypeDesc.charAt(0) == '[') {
            return returnTypeDesc;
        }

        String returnTypeName = returnTypeDesc.substring(1, returnTypeDesc.length() - 1);
        return isTypeSupportedForCascading(returnTypeName) ? returnTypeName : null;
    }

    /**
     * Gets the generic reflection.
     *
     * @return the generic reflection
     */
    @NonNull
    private synchronized GenericTypeReflection getGenericReflection() {
        GenericTypeReflection reflection = genericReflection;

        if (reflection == null) {
            Class<?> ownerClass = getClassWithCalledMethod();
            reflection = new GenericTypeReflection(ownerClass, mockedType);
            genericReflection = reflection;
        }

        return reflection;
    }

    /**
     * Is return type not supported for cascading.
     *
     * @param returnType
     *            the return type
     *
     * @return true, if successful
     */
    private static boolean isReturnTypeNotSupportedForCascading(@NonNull Class<?> returnType) {
        return MockingFilters.isSubclassOfUnmockable(returnType)
                || !isTypeSupportedForCascading(getInternalName(returnType));
    }

    /**
     * Is type supported for cascading.
     *
     * @param typeName
     *            the type name
     *
     * @return true, if successful
     */
    @SuppressWarnings("OverlyComplexMethod")
    private static boolean isTypeSupportedForCascading(@NonNull String typeName) {
        // noinspection SimplifiableIfStatement
        if (typeName.contains("/Process") || typeName.endsWith("/Runnable")) {
            return true;
        }

        return (!typeName.startsWith("java/lang/") || typeName.contains("management"))
                && !typeName.startsWith("java/math/")
                && (!typeName.startsWith("java/util/") || typeName.endsWith("/Date") || typeName.endsWith("/Callable")
                        || typeName.endsWith("Future") || typeName.contains("logging"))
                && !"java/time/Duration".equals(typeName);
    }

    /**
     * Get return type if cascading supported for it.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return the string
     */
    @Nullable
    private static String getReturnTypeIfCascadingSupportedForIt(@NonNull String typeDesc) {
        String typeName = typeDesc.substring(1, typeDesc.length() - 1);
        return isTypeSupportedForCascading(typeName) ? typeName : null;
    }

    /**
     * Get cascaded instance.
     *
     * @param methodNameAndDesc
     *            the method name and desc
     * @param returnTypeInternalName
     *            the return type internal name
     * @param returnClass
     *            the return class
     *
     * @return the object
     */
    @Nullable
    private Object getCascadedInstance(@NonNull String methodNameAndDesc, @NonNull String returnTypeInternalName,
            @NonNull Class<?> returnClass) {
        MockedTypeCascade nextLevel = this;

        if (!cascadedTypesAndMocks.containsKey(returnTypeInternalName)) {
            cascadedTypesAndMocks.put(returnTypeInternalName, returnClass);
            nextLevel = CASCADING_TYPES.add(returnTypeInternalName, false, returnClass);
        }

        return nextLevel.createNewCascadedInstanceOrUseNonCascadedOneIfAvailable(methodNameAndDesc, returnClass);
    }

    /**
     * Get cascaded instance.
     *
     * @param methodNameAndDesc
     *            the method name and desc
     * @param returnTypeInternalName
     *            the return type internal name
     * @param mockInstance
     *            the mock instance
     *
     * @return the object
     */
    @Nullable
    private Object getCascadedInstance(@NonNull String methodNameAndDesc, @NonNull String returnTypeInternalName,
            @Nullable Object mockInstance) {
        MockedTypeCascade nextLevel = this;
        Type returnType = cascadedTypesAndMocks.get(returnTypeInternalName);

        if (returnType == null) {
            Class<?> cascadingClass = getClassWithCalledMethod();
            Type genericReturnType = getGenericReturnType(cascadingClass, methodNameAndDesc);

            if (genericReturnType == null) {
                return null;
            }

            Class<?> resolvedReturnType = getClassType(genericReturnType);

            if (resolvedReturnType.isAssignableFrom(cascadingClass)) {
                if (mockInstance != null) {
                    return mockInstance;
                }

                returnType = mockedType;
            } else if (nonPublicTypeReturnedFromPublicInterface(cascadingClass, resolvedReturnType)
                    || isReturnTypeNotSupportedForCascading(resolvedReturnType)) {
                return null;
            } else {
                Object defaultReturnValue = DefaultValues.computeForType(resolvedReturnType);

                if (defaultReturnValue != null) {
                    return defaultReturnValue;
                }

                cascadedTypesAndMocks.put(returnTypeInternalName, genericReturnType);
                nextLevel = CASCADING_TYPES.add(returnTypeInternalName, false, genericReturnType);
                returnType = genericReturnType;
            }
        } else {
            nextLevel = CASCADING_TYPES.getCascade(returnType);
        }

        return nextLevel.createNewCascadedInstanceOrUseNonCascadedOneIfAvailable(methodNameAndDesc, returnType);
    }

    /**
     * Non public type returned from public interface.
     *
     * @param cascadingClass
     *            the cascading class
     * @param resolvedReturnType
     *            the resolved return type
     *
     * @return true, if successful
     */
    private static boolean nonPublicTypeReturnedFromPublicInterface(@NonNull Class<?> cascadingClass,
            @NonNull Class<?> resolvedReturnType) {
        return cascadingClass.isInterface() && !isPublic(resolvedReturnType.getModifiers())
                && cascadingClass.getClassLoader() != null && (cascadingClass.getModifiers() & PUBLIC_INTERFACE) != 0
                && !resolvedReturnType.isMemberClass();
    }

    /**
     * Gets the class with called method.
     *
     * @return the class with called method
     */
    @NonNull
    private Class<?> getClassWithCalledMethod() {
        if (mockedClass != null) {
            return mockedClass;
        }

        if (mockedType instanceof Class<?>) {
            return (Class<?>) mockedType;
        }

        return (Class<?>) ((ParameterizedType) mockedType).getRawType();
    }

    /**
     * Get generic return type.
     *
     * @param cascadingClass
     *            the cascading class
     * @param methodNameAndDesc
     *            the method name and desc
     *
     * @return the type
     */
    @Nullable
    private Type getGenericReturnType(@NonNull Class<?> cascadingClass, @NonNull String methodNameAndDesc) {
        RealMethodOrConstructor realMethod;

        try {
            realMethod = new RealMethodOrConstructor(cascadingClass, methodNameAndDesc);
        } catch (NoSuchMethodException e) {
            return null;
        }

        Method cascadingMethod = realMethod.getMember();
        Type genericReturnType = cascadingMethod.getGenericReturnType();

        if (genericReturnType instanceof TypeVariable<?>) {
            genericReturnType = getGenericReflection().resolveTypeVariable((TypeVariable<?>) genericReturnType);
        }

        return genericReturnType == Object.class ? null : genericReturnType;
    }

    /**
     * Create new cascaded instance or use non cascaded one if available.
     *
     * @param methodNameAndDesc
     *            the method name and desc
     * @param mockedReturnType
     *            the mocked return type
     *
     * @return the object
     */
    @Nullable
    private Object createNewCascadedInstanceOrUseNonCascadedOneIfAvailable(@NonNull String methodNameAndDesc,
            @NonNull Type mockedReturnType) {
        InstanceFactory instanceFactory = TestRun.mockFixture().findInstanceFactory(mockedReturnType);

        if (instanceFactory == null) {
            String methodName = methodNameAndDesc.substring(0, methodNameAndDesc.indexOf('('));
            CascadingTypeRedefinition typeRedefinition = new CascadingTypeRedefinition(methodName, mockedReturnType);
            instanceFactory = typeRedefinition.redefineType();

            if (instanceFactory == null) {
                return null;
            }
        } else {
            Object lastInstance = instanceFactory.getLastInstance();

            if (lastInstance != null) {
                return lastInstance;
            }
        }

        Object cascadedInstance = instanceFactory.create();
        instanceFactory.clearLastInstance();
        addInstance(cascadedInstance);
        TestRun.getExecutingTest().addInjectableMock(cascadedInstance);
        return cascadedInstance;
    }

    /**
     * Discard cascaded mocks.
     */
    void discardCascadedMocks() {
        cascadedTypesAndMocks.clear();
        cascadingInstances.clear();
    }

    /**
     * Add instance.
     *
     * @param cascadingInstance
     *            the cascading instance
     */
    void addInstance(@NonNull Object cascadingInstance) {
        cascadingInstances.add(cascadingInstance);
    }

    /**
     * Has instance.
     *
     * @param cascadingInstance
     *            the cascading instance
     *
     * @return true, if successful
     */
    boolean hasInstance(@NonNull Object cascadingInstance) {
        return containsReference(cascadingInstances, cascadingInstance);
    }
}
