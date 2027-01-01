/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.startup;

import static mockit.internal.startup.ClassLoadingBridgeFields.createSyntheticFieldsInJREClassToHoldClassLoadingBridges;
import static mockit.internal.util.Utilities.sameInstance;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;

import mockit.internal.ClassIdentification;
import mockit.internal.expectations.transformation.ExpectationsTransformer;
import mockit.internal.state.CachedClassfiles;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * This is the "agent class" that initializes the JMockit "Java agent", provided the JVM is initialized with
 *
 * <pre>{@code -javaagent:<properPathTo>/jmockit-1-x.jar }</pre>
 *
 * .
 *
 * @see #premain(String, Instrumentation)
 */
public final class Startup {
    /** The instrumentation. */
    @Nullable
    private static Instrumentation instrumentation;
    /** The initializing. */
    public static boolean initializing;

    /** The unmockable class suggestion. */
    private static final String UNMOCKABLE_CLASS_SUGGESTION = "This typically occurs with classes from restricted JDK"
            + " modules (such as java.net, java.nio) in JDK 9+. Consider wrapping the class in a testable abstraction"
            + " or interface that can be mocked instead. For example, define an interface for the operations you need"
            + " to test and inject it into the class under test.";

    /**
     * Instantiates a new startup.
     */
    private Startup() {
    }

    /**
     * User-specified fakes will applied at this time, if the "fakes" system property is set to the fully qualified
     * class names.
     *
     * @param agentArgs
     *            if "coverage", the coverage tool is activated
     * @param inst
     *            the instrumentation service provided by the JVM
     */
    public static void premain(@Nullable String agentArgs, @NonNull Instrumentation inst) {
        createSyntheticFieldsInJREClassToHoldClassLoadingBridges(inst);

        instrumentation = inst;
        inst.addTransformer(CachedClassfiles.INSTANCE, true);

        initializing = true;
        try {
            JMockitInitialization.initialize(inst, "coverage".equals(agentArgs));
        } finally {
            initializing = false;
        }

        inst.addTransformer(new ExpectationsTransformer());
    }

    /**
     * Instrumentation.
     *
     * @return the instrumentation
     */
    @NonNull
    @SuppressWarnings("ConstantConditions")
    public static Instrumentation instrumentation() {
        return instrumentation;
    }

    /**
     * Verify initialization.
     */
    public static void verifyInitialization() {
        if (instrumentation == null) {
            throw new IllegalStateException(
                    "JMockit didn't get initialized; please check the -javaagent JVM initialization parameter was used");
        }
    }

    /**
     * Retransform class.
     *
     * @param aClass
     *            the class to retransform
     *
     * @return false when the VM does not permit retransformation of this class
     */
    @SuppressWarnings("ConstantConditions")
    public static boolean retransformClass(@NonNull Class<?> aClass) {
        try {
            instrumentation.retransformClasses(aClass);
            return true;
        } catch (UnmodifiableClassException unsupported) {
            return false;
        }
    }

    /**
     * Redefine methods.
     *
     * @param classToRedefine
     *            the class to redefine
     * @param modifiedClassfile
     *            the modified classfile
     */
    public static void redefineMethods(@NonNull ClassIdentification classToRedefine,
            byte @NonNull [] modifiedClassfile) {
        Class<?> loadedClass = classToRedefine.getLoadedClass();
        redefineMethods(loadedClass, modifiedClassfile);
    }

    /**
     * Redefine methods.
     *
     * @param classToRedefine
     *            the class to redefine
     * @param modifiedClassfile
     *            the modified classfile
     */
    public static void redefineMethods(@NonNull Class<?> classToRedefine, byte @NonNull [] modifiedClassfile) {
        redefineMethods(new ClassDefinition(classToRedefine, modifiedClassfile));
    }

    /**
     * Redefine methods.
     *
     * @param classDefs
     *            the class defs
     */
    public static void redefineMethods(ClassDefinition @NonNull... classDefs) {
        for (ClassDefinition classDef : classDefs) {
            checkClassIsModifiable(classDef.getDefinitionClass());
        }

        try {
            // noinspection ConstantConditions
            instrumentation.redefineClasses(classDefs);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e); // should never happen
        } catch (UnmodifiableClassException e) {
            // This can happen if a class is in a restricted JDK module that the JVM does not allow to be modified.
            // Provide a clear error to help the user understand what to do.
            throw new IllegalArgumentException(buildUnmockableErrorMessage(classDefs), e);
        } catch (InternalError failure) {
            StringBuilder message = new StringBuilder("JVM failed to redefine");
            for (ClassDefinition definition : classDefs) {
                Class<?> type = definition.getDefinitionClass();
                message.append(' ').append(type.getName()).append(" (").append(type.getModule()).append(", loader ")
                        .append(type.getClassLoader()).append(')');
            }
            throw new IllegalStateException(message.toString(), failure);
        }
    }

    /**
     * Check class is modifiable.
     *
     * @param classToRedefine
     *            the class to redefine
     */
    private static void checkClassIsModifiable(@NonNull Class<?> classToRedefine) {
        // noinspection ConstantConditions
        if (!instrumentation.isModifiableClass(classToRedefine)) {
            throw new IllegalArgumentException("Class " + classToRedefine.getName()
                    + " cannot be mocked/faked because the JVM does not allow it to be modified. "
                    + UNMOCKABLE_CLASS_SUGGESTION);
        }
    }

    /**
     * Build unmockable error message.
     *
     * @param classDefs
     *            the class defs
     *
     * @return the string
     */
    @NonNull
    private static String buildUnmockableErrorMessage(ClassDefinition @NonNull [] classDefs) {
        StringBuilder sb = new StringBuilder("The JVM prevented modification of class(es):");
        for (ClassDefinition classDef : classDefs) {
            sb.append(' ').append(classDef.getDefinitionClass().getName());
        }
        sb.append(". ").append(UNMOCKABLE_CLASS_SUGGESTION);
        return sb.toString();
    }

    /**
     * Get class if loaded.
     *
     * @param classDescOrName
     *            the class desc or name
     *
     * @return the class
     */
    @Nullable
    public static Class<?> getClassIfLoaded(@NonNull String classDescOrName) {
        String className = classDescOrName.replace('/', '.');
        @SuppressWarnings("ConstantConditions")
        Class<?>[] loadedClasses = instrumentation.getAllLoadedClasses();

        ClassLoader context = Thread.currentThread().getContextClassLoader();
        Class<?> match = null;
        boolean ambiguous = false;
        for (Class<?> aClass : loadedClasses) {
            if (aClass.getName().equals(className)) {
                if (sameInstance(aClass.getClassLoader(), context)) {
                    return aClass;
                }
                ambiguous |= match != null;
                match = aClass;
            }
        }

        return ambiguous ? null : match;
    }
}
