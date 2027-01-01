/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;

import org.junit.jupiter.api.Test;

/**
 * The Class ScopedTypeVariableTest.
 */
final class ScopedTypeVariableTest {
    /**
     * The Class Container.
     *
     * @param <T>
     *            the t
     */
    static class Container<T> {
        /**
         * Instantiates a new container.
         *
         * @param <T>
         *            the t
         */
        @SuppressWarnings({ "UnusedTypeParameter", "TypeParameterShadowing" })
        <T extends CharSequence> Container() {
        }

        /**
         * Get.
         *
         * @param <T>
         *            the t
         *
         * @return the t
         */
        @SuppressWarnings({ "TypeParameterShadowing", "TypeParameterUnusedInFormals" })
        <T extends Number> T get() {
            return null;
        }

        /**
         * Value.
         *
         * @return the t
         */
        T value() {
            return null;
        }
    }

    /**
     * The Class Child.
     */
    static class Child extends Container<String> {
        /**
         * Instantiates a new child.
         */
        Child() {
        }

        @Override
        String value() {
            return "";
        }
    }

    /**
     * Instantiates a new scoped type variable test.
     */
    ScopedTypeVariableTest() {
    }

    /**
     * Array dimensions survive erasure of nested type arguments and resolution of method bounds.
     */
    @Test
    void matchesArrayParametersWithoutConsumingTheNextParameter() {
        GenericTypeReflection reflection = new GenericTypeReflection(Child.class, Child.class);
        String signature = "<T:Ljava/lang/Number;>([[TT;[Ljava/util/List<Ljava/util/List<TT;>;>;[[DJ)V";
        GenericTypeReflection.GenericSignature parsed = reflection.parseSignature(signature);
        assertTrue(parsed.satisfiesSignature("([[Ljava/lang/Number;[Ljava/util/List;[[DJ)V"));
        assertFalse(parsed.satisfiesSignature("([Ljava/lang/Number;[Ljava/util/List;[[DJ)V"));
        assertFalse(parsed.satisfiesSignature("([[Ljava/lang/String;[Ljava/util/List;[[DJ)V"));
        assertFalse(parsed.satisfiesSignature("([[Ljava/lang/Number;[Ljava/util/List;[[DI)V"));
    }

    /**
     * Inherited class parameter and shadowing members resolve independently.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void inheritedClassParameterAndShadowingMembersResolveIndependently() throws Exception {
        GenericTypeReflection reflection = new GenericTypeReflection(Child.class, Child.class);
        Type value = Container.class.getDeclaredMethod("value").getGenericReturnType();
        Type get = Container.class.getDeclaredMethod("get").getGenericReturnType();
        assertEquals(String.class, reflection.resolveTypeVariable((TypeVariable<?>) value));
        assertEquals(Number.class, reflection.resolveTypeVariable((TypeVariable<?>) get));
        assertEquals(CharSequence.class,
                reflection.resolveTypeVariable(Container.class.getDeclaredConstructor().getTypeParameters()[0]));
        assertEquals(String.class, reflection.resolveTypeVariable((TypeVariable<?>) value));
    }

    /**
     * Method bounds stay local to one signature.
     */
    @Test
    void methodBoundsStayLocalToOneSignature() {
        GenericTypeReflection reflection = new GenericTypeReflection(Child.class, Child.class);
        String owner = Container.class.getName().replace('.', '/');
        String method = "<T:Ljava/lang/Number;:Ljava/io/Serializable;>(TT;)";
        assertEquals(method + "Ljava/lang/Number;", reflection.resolveSignature(owner, method + "TT;"));
        assertEquals("()[Ljava/lang/String;", reflection.resolveSignature(owner, "()[TT;"));
        assertEquals("()Ljava/util/List<+Ljava/lang/String;>;",
                reflection.resolveSignature(owner, "()Ljava/util/List<+TT;>;"));
        assertEquals("<T:TU;U:TT;>()TT;", reflection.resolveSignature(owner, "<T:TU;U:TT;>()TT;"));
        GenericTypeReflection.GenericSignature parsed = reflection.parseSignature(method + "TT;");
        assertTrue(parsed.satisfiesSignature("(Ljava/lang/Number;)Ljava/lang/Number;"));
        assertFalse(parsed.satisfiesSignature("(Ljava/lang/String;)Ljava/lang/String;"));
    }
}
