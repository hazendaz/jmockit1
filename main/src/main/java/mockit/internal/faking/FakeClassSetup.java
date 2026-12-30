/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.instrument.ClassDefinition;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;

import mockit.MockUp;
import mockit.asm.classes.ClassReader;
import mockit.internal.BaseClassModifier;
import mockit.internal.ClassFile;
import mockit.internal.startup.Startup;
import mockit.internal.state.CachedClassfiles;
import mockit.internal.state.TestRun;

/**
 * The Class FakeClassSetup.
 */
public final class FakeClassSetup {
    /** The real class. */
    @NonNull
    final Class<?> realClass;
    /** The rc reader. */
    @Nullable
    private ClassReader rcReader;
    /** The fake methods. */
    @NonNull
    private final FakeMethods fakeMethods;
    /** The fake. */
    @NonNull
    final MockUp<?> fake;
    /** The for startup fake. */
    private final boolean forStartupFake;

    /**
     * Instantiates a new fake class setup.
     *
     * @param realClass
     *            the real class
     * @param classToFake
     *            the class to fake
     * @param fakedType
     *            the faked type
     * @param fake
     *            the fake
     */
    public FakeClassSetup(@NonNull Class<?> realClass, @NonNull Class<?> classToFake, @Nullable Type fakedType,
            @NonNull MockUp<?> fake) {
        this(realClass, classToFake, fakedType, fake, null);
    }

    /**
     * Instantiates a new fake class setup.
     *
     * @param realClass
     *            the real class
     * @param fakedType
     *            the faked type
     * @param fake
     *            the fake
     * @param realClassCode
     *            the real class code
     */
    FakeClassSetup(@NonNull Class<?> realClass, @Nullable Type fakedType, @NonNull MockUp<?> fake,
            @Nullable byte[] realClassCode) {
        this(realClass, realClass, fakedType, fake, realClassCode);
    }

    /**
     * Instantiates a new fake class setup.
     *
     * @param realClass
     *            the real class
     * @param classToFake
     *            the class to fake
     * @param fakedType
     *            the faked type
     * @param fake
     *            the fake
     * @param realClassCode
     *            the real class code
     */
    FakeClassSetup(@NonNull Class<?> realClass, @NonNull Class<?> classToFake, @Nullable Type fakedType,
            @NonNull MockUp<?> fake, @Nullable byte[] realClassCode) {
        this.realClass = classToFake;
        this.fake = fake;
        forStartupFake = Startup.initializing;
        rcReader = realClassCode == null ? null : new ClassReader(realClassCode);
        fakeMethods = new FakeMethods(realClass, fakedType);
        collectFakeMethods();
    }

    /**
     * Collect fake methods.
     */
    private void collectFakeMethods() {
        Class<?> fakeClass = fake.getClass();
        new FakeMethodCollector(fakeMethods).collectFakeMethods(fakeClass);
    }

    /**
     * Register fake class and its states.
     */
    void registerFakeClassAndItsStates() {
        fakeMethods.registerFakeStates(fake, forStartupFake);

        FakeClasses fakeClasses = TestRun.getFakeClasses();

        if (forStartupFake) {
            fakeClasses.addFake(fakeMethods.getFakeClassInternalName(), fake);
        } else {
            fakeClasses.addFake(fake);
        }
    }

    /**
     * Redefine methods in generated class.
     */
    void redefineMethodsInGeneratedClass() {
        registerFakeClassAndItsStates();
        byte[] modifiedClassFile = modifyRealClass(realClass);

        if (modifiedClassFile != null) {
            applyClassModifications(realClass, modifiedClassFile);
        }
    }

    /**
     * Redefine methods.
     */
    public void redefineMethods() {
        boolean registered = false;
        @Nullable
        Class<?> classToModify = realClass;

        while (classToModify != null && fakeMethods.hasUnusedFakes()) {
            byte[] modifiedClassFile = modifyRealClass(classToModify);

            if (modifiedClassFile != null) {
                if (!registered) {
                    registerFakeClassAndItsStates();
                    registered = true;
                }
                applyClassModifications(classToModify, modifiedClassFile);
            }

            Class<?> superClass = classToModify.getSuperclass();
            classToModify = superClass == Object.class || superClass == Proxy.class ? null : superClass;
            rcReader = null;
        }

        if (!registered) {
            // A teardown-only fake still needs registration. A misspelled method must not leave states behind.
            if (!forStartupFake && realClass == fakeMethods.getRealClass()) {
                fakeMethods.checkForUnmatchedMethods();
            }
            registerFakeClassAndItsStates();
        }
    }

    /**
     * Modify real class.
     *
     * @param classToModify
     *            the class to modify
     *
     * @return the byte[]
     */
    @Nullable
    private byte[] modifyRealClass(@NonNull Class<?> classToModify) {
        if (rcReader == null) {
            rcReader = ClassFile.createReaderFromLastRedefinitionIfAny(classToModify);
        }

        FakedClassModifier modifier = new FakedClassModifier(rcReader, classToModify, fake, fakeMethods);
        rcReader.accept(modifier);

        return modifier.wasModified() ? modifier.toByteArray() : null;
    }

    /**
     * Create class modifier.
     *
     * @param cr
     *            the cr
     *
     * @return the base class modifier
     */
    @NonNull
    BaseClassModifier createClassModifier(@NonNull ClassReader cr) {
        return new FakedClassModifier(cr, realClass, fake, fakeMethods);
    }

    /**
     * Apply class modifications.
     *
     * @param classToModify
     *            the class to modify
     * @param modifiedClassFile
     *            the modified class file
     */
    void applyClassModifications(@NonNull Class<?> classToModify, @NonNull byte[] modifiedClassFile) {
        ClassDefinition classDef = new ClassDefinition(classToModify, modifiedClassFile);
        Startup.redefineMethods(classDef);

        if (forStartupFake) {
            CachedClassfiles.addClassfile(classToModify, modifiedClassFile);
        } else {
            String fakeClassDesc = fakeMethods.getFakeClassInternalName();
            TestRun.mockFixture().addRedefinedClass(fakeClassDesc, classDef);
        }
    }
}
