/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.springframework;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.Injectable;
import mockit.Invocation;
import mockit.Mock;
import mockit.MockUp;
import mockit.Tested;
import mockit.internal.injection.BeanExporter;
import mockit.internal.injection.TestedClassInstantiations;
import mockit.internal.state.TestRun;

import org.springframework.beans.factory.support.AbstractBeanFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/**
 * If applied, this fake will take over calls to {@link AbstractBeanFactory#getBean(String)} and
 * {@link AbstractBeanFactory#getBean(String, Class)} in any implementation class, returning instead a
 * {@link Tested @Tested} or {@link Injectable @Injectable} object with the given field name, or a dependency object
 * injected at any level into a <code>@Tested</code> object.
 * <p>
 * In case said calls come (indirectly) from a test class having no <code>@Tested</code> fields, bean lookup will
 * proceed into the actual <code>getBean</code> implementation method.
 * <p>
 * Note this fake is only useful if the code under test makes direct calls to Spring's <code>getBean</code> methods.
 */
public final class FakeBeanFactory extends MockUp<DefaultListableBeanFactory> {
    /**
     * Instantiates a new fake bean factory.
     */
    public FakeBeanFactory() {
        // Do not allow 'public' instantiation.
    }

    /**
     * Get bean.
     *
     * @param invocation
     *            the invocation
     * @param name
     *            the name
     *
     * @return the object
     */
    @Mock
    public static Object getBean(@NonNull Invocation invocation, @NonNull String name) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses == null) {
            return invocation.proceed();
        }

        BeanExporter beanExporter = testedClasses.getBeanExporter();
        return BeanLookup.getBean(beanExporter, name);
    }

    /**
     * Get bean.
     *
     * @param <T>
     *            the t
     * @param invocation
     *            the invocation
     * @param name
     *            the name
     * @param requiredType
     *            the required type
     *
     * @return the t
     */
    @Mock
    public static <T> T getBean(@NonNull Invocation invocation, @NonNull String name, @Nullable Class<T> requiredType) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses == null) {
            return invocation.proceed();
        }

        BeanExporter beanExporter = testedClasses.getBeanExporter();
        return BeanLookup.getBean(beanExporter, name, requiredType);
    }

    /**
     * Get bean.
     *
     * @param <T>
     *            the t
     * @param invocation
     *            the invocation
     * @param requiredType
     *            the required type
     *
     * @return the t
     */
    @Mock
    public static <T> T getBean(@NonNull Invocation invocation, @NonNull Class<T> requiredType) {
        TestedClassInstantiations testedClasses = TestRun.getTestedClassInstantiations();

        if (testedClasses == null) {
            return invocation.proceed();
        }

        BeanExporter beanExporter = testedClasses.getBeanExporter();
        return BeanLookup.getBean(beanExporter, requiredType);
    }
}
