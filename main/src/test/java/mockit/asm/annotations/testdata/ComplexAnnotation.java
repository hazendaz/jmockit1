/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.annotations.testdata;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The Annotation ComplexAnnotation.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ComplexAnnotation {

    /**
     * Int values.
     *
     * @return the int[]
     */
    int[] intValues() default {};

    /**
     * Bool values.
     *
     * @return the boolean[]
     */
    boolean[] boolValues() default {};

    /**
     * String values.
     *
     * @return the string[]
     */
    String[] stringValues() default {};

    /**
     * Enum value.
     *
     * @return the element type
     */
    ElementType enumValue() default ElementType.TYPE;

    /**
     * Nested.
     *
     * @return the simple annotation
     */
    SimpleAnnotation nested() default @SimpleAnnotation("default");

    /**
     * Class value.
     *
     * @return the class
     */
    Class<?> classValue() default Object.class;
}
