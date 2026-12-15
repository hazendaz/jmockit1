/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.injection.InjectionPoint.KindOfInjectionPoint;
import mockit.internal.injection.field.FieldInjection;
import mockit.internal.injection.full.FullInjection;

/**
 * The Class BeanExporter.
 */
public final class BeanExporter {
    /** The injection state. */
    @NonNull
    private final InjectionState injectionState;

    /**
     * Instantiates a new bean exporter.
     *
     * @param injectionState
     *            the injection state
     */
    BeanExporter(@NonNull InjectionState injectionState) {
        this.injectionState = injectionState;
    }

    /**
     * Get bean.
     *
     * @param name
     *            the name
     *
     * @return the object
     */
    @Nullable
    public Object getBean(@NonNull String name) {
        InjectionPoint injectionPoint = new InjectionPoint(Object.class, name, true);
        return injectionState.getInstantiatedDependency(null, injectionPoint);
    }

    /**
     * Get bean.
     *
     * @param <T>
     *            the t
     * @param beanType
     *            the bean type
     *
     * @return the t
     */
    @Nullable
    public <T> T getBean(@NonNull Class<T> beanType) {
        TestedClass testedClass = new TestedClass(beanType, beanType);
        String beanName = getBeanNameFromType(beanType);

        injectionState.injectionProviders.setTypeOfInjectionPoint(beanType, KindOfInjectionPoint.NotAnnotated);
        InjectionProvider injectable = injectionState.injectionProviders.findInjectableByTypeAndName(beanName,
                testedClass);

        if (injectable != null) {
            Object testInstance = injectionState.getCurrentTestClassInstance();
            return (T) injectable.getValue(testInstance);
        }

        FullInjection injection = new FullInjection(injectionState, beanType, beanName);
        Injector injector = new FieldInjection(injectionState, injection);

        return (T) injection.createOrReuseInstance(testedClass, injector, null, beanName);
    }

    /**
     * Get bean name from type.
     *
     * @param beanType
     *            the bean type
     *
     * @return the string
     */
    @NonNull
    private static String getBeanNameFromType(@NonNull Class<?> beanType) {
        String name = beanType.getSimpleName();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
