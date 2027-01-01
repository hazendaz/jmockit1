/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import static java.lang.reflect.Modifier.isPublic;

import java.lang.reflect.Proxy;
import java.lang.reflect.Type;

import mockit.MockUp;
import mockit.asm.classes.ClassReader;
import mockit.asm.classes.ClassVisitor;
import mockit.internal.classGeneration.ImplementationClass;
import mockit.internal.expectations.mocking.InterfaceImplementationGenerator;
import mockit.internal.reflection.MockInvocationHandler;
import mockit.internal.util.Utilities;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class FakedImplementationClass.
 *
 * @param <T>
 *            the t
 */
public final class FakedImplementationClass<T> {
    /** The this cl. */
    private static final ClassLoader THIS_CL = FakedImplementationClass.class.getClassLoader();

    /** The fake instance. */
    @NonNull
    private final MockUp<?> fakeInstance;
    /** The implementation class. */
    @Nullable
    private ImplementationClass<T> implementationClass;
    /** The generated class. */
    private Class<T> generatedClass;

    /**
     * Instantiates a new faked implementation class.
     *
     * @param fakeInstance
     *            the fake instance
     */
    public FakedImplementationClass(@NonNull MockUp<?> fakeInstance) {
        this.fakeInstance = fakeInstance;
    }

    /**
     * Create implementation.
     *
     * @param interfaceToBeFaked
     *            the interface to be faked
     * @param typeToFake
     *            the type to fake
     *
     * @return the class
     */
    @NonNull
    public Class<T> createImplementation(@NonNull Class<T> interfaceToBeFaked, @Nullable Type typeToFake) {
        createImplementation(interfaceToBeFaked);
        byte[] generatedBytecode = implementationClass == null ? null : implementationClass.getGeneratedBytecode();

        FakeClassSetup fakeClassSetup = new FakeClassSetup(generatedClass, typeToFake, fakeInstance, generatedBytecode);
        fakeClassSetup.redefineMethodsInGeneratedClass();

        return generatedClass;
    }

    /**
     * Create implementation.
     *
     * @param interfaceToBeFaked
     *            the interface to be faked
     *
     * @return the class
     */
    @NonNull
    Class<T> createImplementation(@NonNull Class<T> interfaceToBeFaked) {
        if (isPublic(interfaceToBeFaked.getModifiers())) {
            generateImplementationForPublicInterface(interfaceToBeFaked);
        } else {
            generateProxyClass(interfaceToBeFaked.getClassLoader(), interfaceToBeFaked);
        }

        return generatedClass;
    }

    @SuppressWarnings("unchecked")
    private void generateProxyClass(@Nullable ClassLoader loader, Class<?>... interfaces) {
        generatedClass = (Class<T>) Proxy.newProxyInstance(loader, interfaces, MockInvocationHandler.INSTANCE)
                .getClass();
    }

    /**
     * Generate implementation for public interface.
     *
     * @param interfaceToBeFaked
     *            the interface to be faked
     */
    private void generateImplementationForPublicInterface(@NonNull Class<T> interfaceToBeFaked) {
        implementationClass = new ImplementationClass<T>(interfaceToBeFaked) {
            @NonNull
            @Override
            protected ClassVisitor createMethodBodyGenerator(@NonNull ClassReader typeReader) {
                return new InterfaceImplementationGenerator(typeReader, interfaceToBeFaked, generatedClassName);
            }
        };

        generatedClass = implementationClass.generateClass();
    }

    /**
     * Create implementation.
     *
     * @param interfacesToBeFaked
     *            the interfaces to be faked
     *
     * @return the class
     */
    @NonNull
    public Class<T> createImplementation(Type @NonNull [] interfacesToBeFaked) {
        Class<?>[] interfacesToFake = new Class<?>[interfacesToBeFaked.length];

        for (int i = 0; i < interfacesToFake.length; i++) {
            interfacesToFake[i] = Utilities.getClassType(interfacesToBeFaked[i]);
        }

        generateProxyClass(THIS_CL, interfacesToFake);
        new FakeClassSetup(generatedClass, null, fakeInstance, null).redefineMethods();

        return generatedClass;
    }
}
