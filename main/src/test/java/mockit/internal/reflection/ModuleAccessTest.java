/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.module.ModuleFinder;
import java.lang.reflect.InaccessibleObjectException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import javax.tools.ToolProvider;

import mockit.internal.classGeneration.ConcreteSubclass;
import mockit.internal.util.Utilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Class ModuleAccessTest.
 */
class ModuleAccessTest {
    /**
     * Instantiates a new module access test.
     */
    ModuleAccessTest() {
    }

    /**
     * Distinguishes exports from opens and does not run constructors during allocation.
     *
     * @param dir
     *            the dir
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void distinguishesExportsFromOpensAndDoesNotRunConstructorsDuringAllocation(@TempDir Path dir) throws Exception {
        Path descriptor = Files.writeString(dir.resolve("module-info.java"), "module fixture { exports api; }");
        Path source = Files.writeString(dir.resolve("Example.java"),
                "package api; public class Example {"
                        + " private final int fixed; private int value; private Example() { fixed = 42; value = 1; }"
                        + " public int value() { return value; } }");
        Path hidden = Files.writeString(dir.resolve("Hidden.java"),
                "package hidden; public abstract class Hidden { public abstract int value(); }");
        Path output = Files.createDirectory(dir.resolve("classes"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", output.toString(),
                descriptor.toString(), source.toString(), hidden.toString()));
        ModuleLayer boot = ModuleLayer.boot();
        var config = boot.configuration().resolve(ModuleFinder.of(output), ModuleFinder.of(), Set.of("fixture"));
        var controller = ModuleLayer.defineModulesWithOneLoader(config, List.of(boot), getClass().getClassLoader());
        ClassLoader loader = controller.layer().findLoader("fixture");
        Class<?> type = loader.loadClass("api.Example");
        var constructor = type.getDeclaredConstructor();
        var value = type.getDeclaredField("value");
        var getter = type.getMethod("value");
        Object blank = ConstructorReflection.newUninitializedInstance(type);
        Utilities.ensureThatMemberIsAccessible(getter);
        assertEquals(0, getter.invoke(blank));
        assertThrows(InaccessibleObjectException.class, () -> ConstructorReflection.invokeAccessible(constructor));
        var denied = assertThrows(InaccessibleObjectException.class, () -> FieldReflection.getFieldValue(value, blank));
        assertTrue(denied.getMessage().contains("api.Example.value"));
        assertTrue(denied.getMessage().contains("module fixture"));
        assertTrue(denied.getMessage().contains(Utilities.class.getModule().toString()));

        controller.addOpens(type.getModule(), "api", Utilities.class.getModule());
        Object initialized = ConstructorReflection.invokeAccessible(constructor);
        assertEquals(42, (int) FieldReflection.getFieldValue(type.getDeclaredField("fixed"), initialized));
        FieldReflection.setFieldValue(value, initialized, 7);
        assertEquals(7, getter.invoke(initialized));

        Class<?> base = loader.loadClass("hidden.Hidden");
        var failure = assertThrows(IllegalAccessError.class, () -> new ConcreteSubclass<>(base).generateClass());
        assertTrue(failure.getMessage().contains("hidden.Hidden"));
        assertTrue(failure.getMessage().contains("module fixture"));
        assertNotNull(failure.getCause());
        controller.addExports(type.getModule(), "hidden", Utilities.class.getModule());
        assertThrows(IllegalAccessError.class, () -> new ConcreteSubclass<>(base).generateClass());
    }
}
