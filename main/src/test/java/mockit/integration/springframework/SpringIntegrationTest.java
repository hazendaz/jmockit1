/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.springframework;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import mockit.Injectable;
import mockit.Tested;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/**
 * The Class SpringIntegrationTest.
 */
final class SpringIntegrationTest {
    /**
     * Apply spring integration.
     */
    @BeforeAll
    static void applySpringIntegration() {
        new FakeBeanFactory();
    }

    /**
     * The Class ExampleSUT.
     */
    public static class ExampleSUT {
        /** The collaborator. */
        @Autowired
        Collaborator collaborator;
        /** The dependency. */
        @Autowired
        Dependency dependency;

        /**
         * Instantiates a new example sut.
         */
        public ExampleSUT() {
        }
    }

    /**
     * The Interface Dependency.
     */
    public interface Dependency {
    }

    /**
     * The Class DependencyImpl.
     */
    static final class DependencyImpl implements Dependency {

        /**
         * Instantiates a new dependency impl.
         */
        DependencyImpl() {
        }
    }

    /**
     * The Interface AnotherDependency.
     */
    public interface AnotherDependency {
    }

    /**
     * The Class AnotherDependencyImpl.
     */
    static final class AnotherDependencyImpl implements AnotherDependency {
        /** The sub dep. */
        Dependency subDep;

        /**
         * Instantiates a new another dependency impl.
         */
        AnotherDependencyImpl() {
        }
    }

    /**
     * The Class Collaborator.
     */
    static class Collaborator {
        /** The action. */
        @Autowired
        Runnable action;

        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }
    }

    /** The dependency. */
    @Tested
    DependencyImpl dependency;
    /** The example sut. */
    @Tested(fullyInitialized = true)
    ExampleSUT exampleSUT;
    /** The action. */
    @Injectable
    Runnable action;

    /**
     * Instantiates a new spring integration test.
     */
    SpringIntegrationTest() {
    }

    /**
     * Resolve another dependency.
     *
     * @param anInterface
     *            the an interface
     *
     * @return the class
     */
    @Tested
    Class<?> resolveAnotherDependency(Class<? extends AnotherDependency> anInterface) {
        assertSame(AnotherDependency.class, anInterface);
        return AnotherDependencyImpl.class;
    }

    /**
     * Lookup tested objects and injected dependencies through the bean factory.
     */
    @Test
    void lookupTestedObjectsAndInjectedDependenciesThroughTheBeanFactory() {
        BeanFactory beanFactory = new DefaultListableBeanFactory();
        assertTestedObjectsAndDependencies(beanFactory);
    }

    /**
     * Lookup tested objects and injected dependencies through the web application context.
     */
    @Test
    void lookupTestedObjectsAndInjectedDependenciesThroughTheWebApplicationContext() {
        BeanFactory beanFactory = new TestWebApplicationContext();
        assertTestedObjectsAndDependencies(beanFactory);
    }

    /**
     * Look up bean by name with unknown name using bean factory.
     */
    @Test
    void lookUpBeanByNameWithUnknownNameUsingBeanFactory() {
        BeanFactory beanFactory = new DefaultListableBeanFactory();
        assertNoSuchBeanDefinitionForUnknownBeanName(beanFactory);
    }

    /**
     * Look up bean by name with unknown name using web application context.
     */
    @Test
    void lookUpBeanByNameWithUnknownNameUsingWebApplicationContext() {
        BeanFactory beanFactory = new TestWebApplicationContext();
        assertNoSuchBeanDefinitionForUnknownBeanName(beanFactory);
    }

    /**
     * Look up bean by name and type with unknown name and type using bean factory.
     */
    @Test
    void lookUpBeanByNameAndTypeWithUnknownNameAndTypeUsingBeanFactory() {
        BeanFactory beanFactory = new DefaultListableBeanFactory();
        assertNoSuchBeanDefinitionForUnknownBeanNameAndType(beanFactory);
    }

    /**
     * Look up bean by name and type with unknown name and type using web application context.
     */
    @Test
    void lookUpBeanByNameAndTypeWithUnknownNameAndTypeUsingWebApplicationContext() {
        BeanFactory beanFactory = new TestWebApplicationContext();
        assertNoSuchBeanDefinitionForUnknownBeanNameAndType(beanFactory);
    }

    /**
     * Look up bean by name and type with wrong type using bean factory.
     */
    @Test
    void lookUpBeanByNameAndTypeWithWrongTypeUsingBeanFactory() {
        BeanFactory beanFactory = new DefaultListableBeanFactory();
        assertBeanNotOfRequiredTypeForWrongBeanType(beanFactory);
    }

    /**
     * Look up bean by name and type with wrong type using web application context.
     */
    @Test
    void lookUpBeanByNameAndTypeWithWrongTypeUsingWebApplicationContext() {
        BeanFactory beanFactory = new TestWebApplicationContext();
        assertBeanNotOfRequiredTypeForWrongBeanType(beanFactory);
    }

    /**
     * Assert tested objects and dependencies.
     *
     * @param beanFactory
     *            the bean factory
     */
    @SuppressWarnings("ReuseOfLocalVariable")
    void assertTestedObjectsAndDependencies(BeanFactory beanFactory) {
        assertSame(dependency, exampleSUT.dependency);

        // Look-up beans by name only.
        Dependency dependencyBean = (Dependency) beanFactory.getBean("dependency");
        assertSame(dependency, dependencyBean);

        Collaborator collaboratorBean = (Collaborator) beanFactory.getBean("collaborator");
        assertSame(exampleSUT.collaborator, collaboratorBean);
        assertSame(action, exampleSUT.collaborator.action);

        ExampleSUT sut = (ExampleSUT) beanFactory.getBean("exampleSUT");
        assertSame(exampleSUT, sut);

        // Look-up beans by name and type.
        dependencyBean = beanFactory.getBean("dependency", Dependency.class);
        assertSame(dependency, dependencyBean);

        collaboratorBean = beanFactory.getBean("collaborator", Collaborator.class);
        assertSame(exampleSUT.collaborator, collaboratorBean);

        sut = beanFactory.getBean("exampleSUT", ExampleSUT.class);
        assertSame(exampleSUT, sut);

        AnotherDependency anotherDependencyBean = beanFactory.getBean("anotherDependency", AnotherDependency.class);
        assertNotNull(anotherDependencyBean);

        // Look-up beans by type only.
        dependencyBean = beanFactory.getBean(Dependency.class);
        assertSame(dependency, dependencyBean);

        collaboratorBean = beanFactory.getBean(Collaborator.class);
        assertSame(exampleSUT.collaborator, collaboratorBean);

        sut = beanFactory.getBean(ExampleSUT.class);
        assertSame(exampleSUT, sut);

        anotherDependencyBean = beanFactory.getBean(AnotherDependency.class);
        assertNotNull(anotherDependencyBean);
        assertSame(dependency, ((AnotherDependencyImpl) anotherDependencyBean).subDep);
    }

    /**
     * Assert no such bean definition for unknown bean name.
     *
     * @param beanFactory
     *            the bean factory
     */
    void assertNoSuchBeanDefinitionForUnknownBeanName(BeanFactory beanFactory) {
        Throwable throwable = assertThrows(NoSuchBeanDefinitionException.class, () -> {
            beanFactory.getBean("undefined");
        });
        assertEquals("No bean named 'undefined' available", throwable.getMessage());
    }

    /**
     * Assert no such bean definition for unknown bean name and type.
     *
     * @param beanFactory
     *            the bean factory
     */
    void assertNoSuchBeanDefinitionForUnknownBeanNameAndType(BeanFactory beanFactory) {
        Throwable throwable = assertThrows(NoSuchBeanDefinitionException.class, () -> {
            beanFactory.getBean("undefined", Process.class);
        });
        assertEquals("No qualifying bean of type 'java.lang.Process' available: with bean name \"undefined\"",
                throwable.getMessage());
    }

    /**
     * Assert bean not of required type for wrong bean type.
     *
     * @param beanFactory
     *            the bean factory
     */
    void assertBeanNotOfRequiredTypeForWrongBeanType(BeanFactory beanFactory) {
        Throwable throwable = assertThrows(BeanNotOfRequiredTypeException.class, () -> {
            beanFactory.getBean("dependency", Collaborator.class);
        });
        assertEquals("Bean named 'dependency' is expected to be of type "
                + "'mockit.integration.springframework.SpringIntegrationTest$Collaborator' "
                + "but was actually of type 'mockit.integration.springframework.SpringIntegrationTest$DependencyImpl'",
                throwable.getMessage());
    }

    /**
     * Look up bean by type having injectable instance.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void lookUpBeanByTypeHavingInjectableInstance(@Injectable Collaborator collaborator) {
        BeanFactory beanFactory = new DefaultListableBeanFactory();

        Collaborator collaboratorBean = beanFactory.getBean(Collaborator.class);

        assertSame(collaborator, collaboratorBean);
    }

    /**
     * Look up bean by type twice having single injectable instance.
     *
     * @param collaborator
     *            the collaborator
     */
    @Test
    void lookUpBeanByTypeTwiceHavingSingleInjectableInstance(@Injectable Collaborator collaborator) {
        BeanFactory beanFactory = new /* TestWebApplicationContext(); */DefaultListableBeanFactory();

        Collaborator collaboratorBean1 = beanFactory.getBean(Collaborator.class);
        Collaborator collaboratorBean2 = beanFactory.getBean(Collaborator.class);

        assertSame(collaborator, collaboratorBean1);
        assertSame(collaborator, collaboratorBean2);
    }

    /**
     * The Class Level1.
     */
    static class Level1 {
        /** The level2. */
        @Autowired
        Level2 level2;

        /**
         * Instantiates a new level1.
         */
        Level1() {
        }
    }

    /**
     * The Class Level2.
     */
    static class Level2 {
        /** The level3. */
        @Autowired
        Level3 level3;

        /**
         * Instantiates a new level2.
         */
        Level2() {
        }
    }

    /**
     * The Class Level3.
     */
    static class Level3 {
        /**
         * Instantiates a new level3.
         *
         * @param str
         *            the str
         */
        Level3(@SuppressWarnings("unused") String str) {
        }
    }

    /**
     * Lookup bean with dependency on another which also depends on another which has a one argument constructor.
     */
    @Test
    public void lookupBeanWithDependencyOnAnotherWhichAlsoDependsOnAnotherWhichHasAOneArgumentConstructor() {
        Throwable throwable = assertThrows(IllegalStateException.class, () -> {
            BeanFactory beanFactory = new TestWebApplicationContext();
            Level1 level1 = beanFactory.getBean(Level1.class);

            assertNotNull(level1);
            assertNotNull(level1.level2);
            assertNotNull(level1.level2.level3);
        });
        assertEquals("Missing @Tested or @Injectable for parameter \"str\" in constructor Level3(String str)" + "\r\n"
                + "  when initializing field \"Level3 level3\"" + "\r\n" + "  when initializing field \"Level2 level2\""
                + "\r\n" + "  of @Tested object \"Level1 level1\"", throwable.getMessage());
    }

    /**
     * Fail to lookup bean but catch exception and throw another still should included filtered stack trace.
     */
    @Test
    void failToLookupBeanButCatchExceptionAndThrowAnother_stillShouldIncludedFilteredStackTrace() {
        BeanFactory beanFactory = new TestWebApplicationContext();

        try {
            beanFactory.getBean(Level1.class);
        } catch (IllegalStateException e) {
            for (StackTraceElement ste : e.getStackTrace()) {
                assertFalse(ste.getClassName().startsWith("mockit.internal."), ste.toString());
            }
        }
    }
}
