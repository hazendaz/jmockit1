/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import static java.lang.reflect.Modifier.isAbstract;
import static java.lang.reflect.Modifier.isPublic;

import static mockit.internal.util.GeneratedClasses.getNameForGeneratedClass;
import static mockit.internal.util.Utilities.JAVA8;
import static mockit.internal.util.Utilities.getClassType;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassDefinition;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.asm.jvmConstants.ClassVersion;
import mockit.internal.ClassFile;
import mockit.internal.classGeneration.ImplementationClass;
import mockit.internal.expectations.mocking.InstanceFactory.ClassInstanceFactory;
import mockit.internal.expectations.mocking.InstanceFactory.InterfaceInstanceFactory;
import mockit.internal.reflection.ConstructorReflection;
import mockit.internal.reflection.EmptyProxy.Impl;
import mockit.internal.state.TestRun;
import mockit.internal.util.ClassLoad;
import mockit.internal.util.VisitInterruptedException;

/**
 * The Class BaseTypeRedefinition.
 */
class BaseTypeRedefinition {
    /** The class definitions. */
    private static final ClassDefinition[] CLASS_DEFINITIONS = {};

    /**
     * The Class MockedClass.
     */
    private static final class MockedClass {
        /** The instance factory. */
        @Nullable
        final InstanceFactory instanceFactory;
        /** The mocked class definitions. */
        @NonNull
        final ClassDefinition[] mockedClassDefinitions;

        /**
         * Instantiates a new mocked class.
         *
         * @param instanceFactory
         *            the instance factory
         * @param classDefinitions
         *            the class definitions
         */
        MockedClass(@Nullable InstanceFactory instanceFactory, @NonNull ClassDefinition[] classDefinitions) {
            this.instanceFactory = instanceFactory;
            mockedClassDefinitions = classDefinitions;
        }

        /**
         * Redefine classes.
         */
        void redefineClasses() {
            TestRun.mockFixture().redefineClasses(mockedClassDefinitions);
        }
    }

    /** The mocked classes. */
    @NonNull
    private static final Map<List<Object>, MockedClass> mockedClasses = new HashMap<>();
    /** The mock implementations. */
    @NonNull
    private static final Map<Type, Class<?>> mockImplementations = new HashMap<>();

    /**
     * Clear caches.
     */
    static void clearCaches() {
        mockedClasses.clear();
        mockImplementations.clear();
    }

    /** The target class. */
    Class<?> targetClass;
    /** The type metadata. */
    @Nullable
    MockedType typeMetadata;
    /** The instance factory. */
    @Nullable
    private InstanceFactory instanceFactory;
    /** The mocked class definitions. */
    @Nullable
    private List<ClassDefinition> mockedClassDefinitions;

    /**
     * Instantiates a new base type redefinition.
     */
    BaseTypeRedefinition() {
    }

    /**
     * Instantiates a new base type redefinition.
     *
     * @param typeMetadata
     *            the type metadata
     */
    BaseTypeRedefinition(@NonNull MockedType typeMetadata) {
        targetClass = typeMetadata.getClassType();
        this.typeMetadata = typeMetadata;
    }

    /**
     * Redefine type.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the instance factory
     */
    @Nullable
    final InstanceFactory redefineType(@NonNull Type typeToMock) {
        if (targetClass == TypeVariable.class || targetClass.isInterface()) {
            createMockedInterfaceImplementationAndInstanceFactory(typeToMock);
        } else {
            if (typeMetadata == null || !typeMetadata.isClassInitializationToBeStubbedOut()) {
                TestRun.ensureThatClassIsInitialized(targetClass);
            }
            redefineTargetClassAndCreateInstanceFactory(typeToMock);
        }

        if (instanceFactory != null) {
            Class<?> mockedType = getClassType(typeToMock);
            TestRun.mockFixture().registerInstanceFactoryForMockedType(mockedType, instanceFactory);
        }

        return instanceFactory;
    }

    /**
     * Create mocked interface implementation and instance factory.
     *
     * @param interfaceToMock
     *            the interface to mock
     */
    private void createMockedInterfaceImplementationAndInstanceFactory(@NonNull Type interfaceToMock) {
        Class<?> mockedInterface = interfaceToMock(interfaceToMock);
        Object mockedInstance;

        if (mockedInterface == null) {
            mockedInstance = createMockInterfaceImplementationUsingStandardProxy(interfaceToMock);
        } else {
            mockedInstance = createMockInterfaceImplementationDirectly(interfaceToMock);
        }

        redefinedImplementedInterfacesIfRunningOnJava8(targetClass);
        instanceFactory = new InterfaceInstanceFactory(mockedInstance);
    }

    /**
     * Interface to mock.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the class
     */
    @Nullable
    private static Class<?> interfaceToMock(@NonNull Type typeToMock) {
        while (true) {
            if (typeToMock instanceof Class<?>) {
                Class<?> theInterface = (Class<?>) typeToMock;

                if (isPublic(theInterface.getModifiers()) && !theInterface.isAnnotation()) {
                    return theInterface;
                }
            } else if (typeToMock instanceof ParameterizedType) {
                typeToMock = ((ParameterizedType) typeToMock).getRawType();
                continue;
            }

            return null;
        }
    }

    /**
     * Create mock interface implementation using standard proxy.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the object
     */
    @NonNull
    private Object createMockInterfaceImplementationUsingStandardProxy(@NonNull Type typeToMock) {
        ClassLoader loader = getClass().getClassLoader();
        Object mockedInstance = Impl.newEmptyProxy(loader, typeToMock);
        targetClass = mockedInstance.getClass();
        redefineClass(targetClass);
        return mockedInstance;
    }

    /**
     * Create mock interface implementation directly.
     *
     * @param interfaceToMock
     *            the interface to mock
     *
     * @return the object
     */
    @NonNull
    private Object createMockInterfaceImplementationDirectly(@NonNull Type interfaceToMock) {
        Class<?> previousMockImplementationClass = mockImplementations.get(interfaceToMock);

        if (previousMockImplementationClass == null) {
            generateNewMockImplementationClassForInterface(interfaceToMock);
            mockImplementations.put(interfaceToMock, targetClass);
        } else {
            targetClass = previousMockImplementationClass;
        }

        return ConstructorReflection.newInstanceUsingDefaultConstructor(targetClass);
    }

    /**
     * Redefine class.
     *
     * @param realClass
     *            the real class
     */
    private void redefineClass(@NonNull Class<?> realClass) {
        ClassReader classReader = ClassFile.createReaderOrGetFromCache(realClass);

        if (realClass.isInterface() && classReader.getVersion() < ClassVersion.V8) {
            return;
        }

        ClassLoader loader = realClass.getClassLoader();
        MockedClassModifier modifier = createClassModifier(loader, classReader);
        redefineClass(realClass, classReader, modifier);
    }

    /**
     * Create class modifier.
     *
     * @param loader
     *            the loader
     * @param classReader
     *            the class reader
     *
     * @return the mocked class modifier
     */
    @NonNull
    private MockedClassModifier createClassModifier(@Nullable ClassLoader loader, @NonNull ClassReader classReader) {
        MockedClassModifier modifier = new MockedClassModifier(loader, classReader, typeMetadata);
        configureClassModifier(modifier);
        return modifier;
    }

    /**
     * Configure class modifier.
     *
     * @param modifier
     *            the modifier
     */
    void configureClassModifier(@NonNull MockedClassModifier modifier) {
    }

    /**
     * Generate new mock implementation class for interface.
     *
     * @param interfaceToMock
     *            the interface to mock
     */
    private void generateNewMockImplementationClassForInterface(@NonNull final Type interfaceToMock) {
        ImplementationClass<?> implementationGenerator = new ImplementationClass<>(interfaceToMock) {
            @NonNull
            @Override
            protected ClassVisitor createMethodBodyGenerator(@NonNull ClassReader cr) {
                return new InterfaceImplementationGenerator(cr, interfaceToMock, generatedClassName);
            }
        };

        targetClass = implementationGenerator.generateClass();
    }

    /**
     * Redefined implemented interfaces if running on java8.
     *
     * @param aClass
     *            the a class
     */
    private void redefinedImplementedInterfacesIfRunningOnJava8(@NonNull Class<?> aClass) {
        if (JAVA8) {
            redefineImplementedInterfaces(aClass.getInterfaces());
        }
    }

    /**
     * Redefine methods and constructors in target type.
     *
     * @return true, if successful
     */
    final boolean redefineMethodsAndConstructorsInTargetType() {
        return redefineClassAndItsSuperClasses(targetClass);
    }

    /**
     * Redefine class and its super classes.
     *
     * @param realClass
     *            the real class
     *
     * @return true, if successful
     */
    private boolean redefineClassAndItsSuperClasses(@NonNull Class<?> realClass) {
        ClassLoader loader = realClass.getClassLoader();
        ClassReader classReader = ClassFile.createReaderOrGetFromCache(realClass);
        MockedClassModifier modifier = createClassModifier(loader, classReader);

        try {
            redefineClass(realClass, classReader, modifier);
        } catch (VisitInterruptedException ignore) {
            // As defined in MockedClassModifier, some critical JRE classes have all methods excluded from mocking by
            // default. This exception occurs when they are visited.
            // In this case, we simply stop class redefinition for the rest of the class hierarchy.
            return false;
        }

        redefineElementSubclassesOfEnumTypeIfAny(modifier.enumSubclasses);
        redefinedImplementedInterfacesIfRunningOnJava8(realClass);

        Class<?> superClass = realClass.getSuperclass();
        boolean redefined = true;

        if (superClass != null && superClass != Object.class && superClass != Proxy.class && superClass != Enum.class) {
            redefined = redefineClassAndItsSuperClasses(superClass);
        }

        return redefined;
    }

    /**
     * Redefine class.
     *
     * @param realClass
     *            the real class
     * @param classReader
     *            the class reader
     * @param modifier
     *            the modifier
     */
    private void redefineClass(@NonNull Class<?> realClass, @NonNull ClassReader classReader,
            @NonNull MockedClassModifier modifier) {
        classReader.accept(modifier);

        if (modifier.wasModified()) {
            byte[] modifiedClass = modifier.toByteArray();
            applyClassRedefinition(realClass, modifiedClass);
        }
    }

    /**
     * Apply class redefinition.
     *
     * @param realClass
     *            the real class
     * @param modifiedClass
     *            the modified class
     */
    void applyClassRedefinition(@NonNull Class<?> realClass, @NonNull byte[] modifiedClass) {
        ClassDefinition classDefinition = new ClassDefinition(realClass, modifiedClass);
        TestRun.mockFixture().redefineClasses(classDefinition);

        if (mockedClassDefinitions != null) {
            mockedClassDefinitions.add(classDefinition);
        }
    }

    /**
     * Redefine element subclasses of enum type if any.
     *
     * @param enumSubclasses
     *            the enum subclasses
     */
    private void redefineElementSubclassesOfEnumTypeIfAny(@Nullable List<String> enumSubclasses) {
        if (enumSubclasses != null) {
            for (String enumSubclassDesc : enumSubclasses) {
                Class<?> enumSubclass = ClassLoad.loadByInternalName(enumSubclassDesc);
                redefineClass(enumSubclass);
            }
        }
    }

    /**
     * Redefine implemented interfaces.
     *
     * @param implementedInterfaces
     *            the implemented interfaces
     */
    private void redefineImplementedInterfaces(@NonNull Class<?>[] implementedInterfaces) {
        for (Class<?> implementedInterface : implementedInterfaces) {
            redefineClass(implementedInterface);
            redefineImplementedInterfaces(implementedInterface.getInterfaces());
        }
    }

    /**
     * Redefine target class and create instance factory.
     *
     * @param typeToMock
     *            the type to mock
     */
    private void redefineTargetClassAndCreateInstanceFactory(@NonNull Type typeToMock) {
        List<Object> mockedClassId = redefineClassesFromCache(typeToMock);

        if (mockedClassId == null) {
            return;
        }

        boolean redefined = redefineMethodsAndConstructorsInTargetType();
        instanceFactory = createInstanceFactory(typeToMock);

        if (redefined) {
            storeRedefinedClassesInCache(mockedClassId);
        }
    }

    /**
     * Create instance factory.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the instance factory
     */
    @NonNull
    final InstanceFactory createInstanceFactory(@NonNull Type typeToMock) {
        Class<?> classToInstantiate = targetClass;

        if (isAbstract(classToInstantiate.getModifiers())) {
            classToInstantiate = generateConcreteSubclassForAbstractType(typeToMock);
        }

        return new ClassInstanceFactory(classToInstantiate);
    }

    /**
     * Redefine classes from cache.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the cache key on a miss, or null after applying cached definitions
     */
    @Nullable
    private List<Object> redefineClassesFromCache(Type typeToMock) {
        // noinspection ConstantConditions
        List<Object> mockedClassId = List.of(targetClass, typeToMock, getClass(),
                typeMetadata.isFinalFieldOrParameter(), typeMetadata.injectable,
                typeMetadata.isClassInitializationToBeStubbedOut(), typeMetadata.withInstancesToCapture());
        MockedClass mockedClass = mockedClasses.get(mockedClassId);

        if (mockedClass != null) {
            mockedClass.redefineClasses();
            instanceFactory = mockedClass.instanceFactory;
            return null;
        }

        mockedClassDefinitions = new ArrayList<>();
        return mockedClassId;
    }

    /**
     * Store redefined classes in cache.
     *
     * @param mockedClassId
     *            the mocked class id
     */
    private void storeRedefinedClassesInCache(@NonNull List<Object> mockedClassId) {
        assert mockedClassDefinitions != null;
        ClassDefinition[] classDefs = mockedClassDefinitions.toArray(CLASS_DEFINITIONS);
        MockedClass mockedClass = new MockedClass(instanceFactory, classDefs);

        mockedClasses.put(mockedClassId, mockedClass);
    }

    /**
     * Generate concrete subclass for abstract type.
     *
     * @param typeToMock
     *            the type to mock
     *
     * @return the class
     */
    @NonNull
    private Class<?> generateConcreteSubclassForAbstractType(@NonNull final Type typeToMock) {
        final String subclassName = getNameForConcreteSubclassToCreate();

        return new ImplementationClass<>(targetClass, subclassName) {
            @NonNull
            @Override
            protected ClassVisitor createMethodBodyGenerator(@NonNull ClassReader cr) {
                return new SubclassGenerationModifier(targetClass, typeToMock, cr, subclassName, false);
            }
        }.generateClass();
    }

    /**
     * Gets the name for concrete subclass to create.
     *
     * @return the name for concrete subclass to create
     */
    @NonNull
    private String getNameForConcreteSubclassToCreate() {
        String mockId = typeMetadata == null ? null : typeMetadata.getName();
        return getNameForGeneratedClass(targetClass, mockId);
    }
}
