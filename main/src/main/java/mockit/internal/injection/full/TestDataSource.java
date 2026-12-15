/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import javax.sql.CommonDataSource;

import mockit.internal.injection.InjectionPoint;
import mockit.internal.injection.TestedClass;

/**
 * The Class TestDataSource.
 */
final class TestDataSource {
    /** The ds name. */
    @Nullable
    private final String dsName;
    /** The ds class. */
    private Class<? extends CommonDataSource> dsClass;
    /** The ds. */
    private CommonDataSource ds;

    /**
     * Instantiates a new test data source.
     *
     * @param injectionPoint
     *            the injection point
     */
    TestDataSource(@NonNull InjectionPoint injectionPoint) {
        dsName = injectionPoint.name;
    }

    /**
     * Create if data source definition available.
     *
     * @param testedClass
     *            the tested class
     *
     * @return the common data source
     */
    @Nullable
    CommonDataSource createIfDataSourceDefinitionAvailable(@NonNull TestedClass testedClass) {
        TestedClass testedClassWithDataSource = testedClass.parent;

        if (testedClassWithDataSource == null || dsName == null) {
            return null;
        }

        Class<?> testClass = testedClassWithDataSource.testClass;

        if (testClass != null) {
            createFromTestedClassOrASuperclass(testClass);
        }

        if (ds != null) {
            return ds;
        }

        TestedClass testedClassToBeSearched = testedClassWithDataSource;

        do {
            createFromTestedClassOrASuperclass(testedClassToBeSearched.targetClass);

            if (ds != null) {
                return ds;
            }

            testedClassToBeSearched = testedClassToBeSearched.parent;
        } while (testedClassToBeSearched != null);

        throw new IllegalStateException("Missing @DataSourceDefinition of name \"" + dsName + "\" on "
                + testedClassWithDataSource.nameOfTestedClass + " or on a super/parent class");
    }

    /**
     * Create from tested class or a superclass.
     *
     * @param targetClass
     *            the target class
     */
    private void createFromTestedClassOrASuperclass(@NonNull Class<?> targetClass) {
        do {
            createDataSource(targetClass);

            if (ds != null) {
                return;
            }

            targetClass = targetClass.getSuperclass();
        } while (targetClass != null && targetClass != Object.class);
    }

    /**
     * Create data source.
     *
     * @param targetClass
     *            the target class
     */
    private void createDataSource(@NonNull Class<?> targetClass) {
        for (Annotation annotation : targetClass.getDeclaredAnnotations()) {
            String annotationName = annotation.annotationType().getName();

            if ("jakarta.annotation.sql.DataSourceDefinitions".equals(annotationName)) {
                createDataSourceJakarta((jakarta.annotation.sql.DataSourceDefinitions) annotation);
            } else if ("jakarta.annotation.sql.DataSourceDefinition".equals(annotationName)) {
                createDataSourceJakarta((jakarta.annotation.sql.DataSourceDefinition) annotation);
            } else if ("javax.annotation.sql.DataSourceDefinitions".equals(annotationName)) {
                createDataSourceJavax((javax.annotation.sql.DataSourceDefinitions) annotation);
            } else if ("javax.annotation.sql.DataSourceDefinition".equals(annotationName)) {
                createDataSourceJavax((javax.annotation.sql.DataSourceDefinition) annotation);
            }

            if (ds != null) {
                return;
            }
        }
    }

    /**
     * Create data source jakarta.
     *
     * @param dsDefs
     *            the ds defs
     */
    private void createDataSourceJakarta(@NonNull jakarta.annotation.sql.DataSourceDefinitions dsDefs) {
        for (jakarta.annotation.sql.DataSourceDefinition dsDef : dsDefs.value()) {
            createDataSourceJakarta(dsDef);

            if (ds != null) {
                return;
            }
        }
    }

    /**
     * Create data source jakarta.
     *
     * @param dsDef
     *            the ds def
     */
    private void createDataSourceJakarta(@NonNull jakarta.annotation.sql.DataSourceDefinition dsDef) {
        String configuredDataSourceName = InjectionPoint.getNameFromJNDILookup(dsDef.name());

        if (configuredDataSourceName.equals(dsName)) {
            instantiateConfiguredDataSourceClassJakarta(dsDef);
            setDataSourcePropertiesFromConfiguredValuesJakarta(dsDef);
        }
    }

    /**
     * Instantiate configured data source class jakarta.
     *
     * @param dsDef
     *            the ds def
     */
    private void instantiateConfiguredDataSourceClassJakarta(
            @NonNull jakarta.annotation.sql.DataSourceDefinition dsDef) {
        String className = dsDef.className();

        try {
            // noinspection unchecked
            dsClass = (Class<? extends CommonDataSource>) Class.forName(className);
            // noinspection ClassNewInstance
            ds = dsClass.getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException | IllegalAccessException | InstantiationException | IllegalArgumentException
                | InvocationTargetException | NoSuchMethodException | SecurityException e) {
            throw new RuntimeException(e instanceof InstantiationException ? e.getCause() : e);
        }
    }

    /**
     * Sets the data source properties from configured values jakarta.
     *
     * @param dsDef
     *            the ds def
     */
    private void setDataSourcePropertiesFromConfiguredValuesJakarta(
            @NonNull jakarta.annotation.sql.DataSourceDefinition dsDef) {
        try {
            BeanInfo beanInfo = Introspector.getBeanInfo(dsClass, Object.class);
            PropertyDescriptor[] properties = beanInfo.getPropertyDescriptors();

            setProperty(properties, "url", dsDef.url());
            setProperty(properties, "user", dsDef.user());
            setProperty(properties, "password", dsDef.password());
        } catch (IntrospectionException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Create data source javax.
     *
     * @param dsDefs
     *            the ds defs
     */
    private void createDataSourceJavax(@NonNull javax.annotation.sql.DataSourceDefinitions dsDefs) {
        for (javax.annotation.sql.DataSourceDefinition dsDef : dsDefs.value()) {
            createDataSourceJavax(dsDef);

            if (ds != null) {
                return;
            }
        }
    }

    /**
     * Create data source javax.
     *
     * @param dsDef
     *            the ds def
     */
    private void createDataSourceJavax(@NonNull javax.annotation.sql.DataSourceDefinition dsDef) {
        String configuredDataSourceName = InjectionPoint.getNameFromJNDILookup(dsDef.name());

        if (configuredDataSourceName.equals(dsName)) {
            instantiateConfiguredDataSourceClassJavax(dsDef);
            setDataSourcePropertiesFromConfiguredValuesJavax(dsDef);
        }
    }

    /**
     * Instantiate configured data source class javax.
     *
     * @param dsDef
     *            the ds def
     */
    private void instantiateConfiguredDataSourceClassJavax(@NonNull javax.annotation.sql.DataSourceDefinition dsDef) {
        String className = dsDef.className();

        try {
            // noinspection unchecked
            dsClass = (Class<? extends CommonDataSource>) Class.forName(className);
            // noinspection ClassNewInstance
            ds = dsClass.getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException | IllegalAccessException | InstantiationException | IllegalArgumentException
                | InvocationTargetException | NoSuchMethodException | SecurityException e) {
            throw new RuntimeException(e instanceof InstantiationException ? e.getCause() : e);
        }
    }

    /**
     * Sets the data source properties from configured values javax.
     *
     * @param dsDef
     *            the ds def
     */
    private void setDataSourcePropertiesFromConfiguredValuesJavax(
            @NonNull javax.annotation.sql.DataSourceDefinition dsDef) {
        try {
            BeanInfo beanInfo = Introspector.getBeanInfo(dsClass, Object.class);
            PropertyDescriptor[] properties = beanInfo.getPropertyDescriptors();

            setProperty(properties, "url", dsDef.url());
            setProperty(properties, "user", dsDef.user());
            setProperty(properties, "password", dsDef.password());
        } catch (IntrospectionException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Set property.
     *
     * @param properties
     *            the properties
     * @param name
     *            the name
     * @param value
     *            the value
     *
     * @throws InvocationTargetException
     *             the invocation target exception
     * @throws IllegalAccessException
     *             the illegal access exception
     */
    private void setProperty(@NonNull PropertyDescriptor[] properties, @NonNull String name, @NonNull String value)
            throws InvocationTargetException, IllegalAccessException {
        for (PropertyDescriptor property : properties) {
            if (property.getName().equals(name)) {
                Method writeMethod = property.getWriteMethod();

                if (writeMethod != null) {
                    writeMethod.invoke(ds, value);
                }

                return;
            }
        }
    }
}
