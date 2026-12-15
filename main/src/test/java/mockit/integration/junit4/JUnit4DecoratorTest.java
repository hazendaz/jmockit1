/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mockit.Mock;
import mockit.MockUp;

import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The Class JUnit4DecoratorTest.
 */
public final class JUnit4DecoratorTest extends BaseJUnit4DecoratorTest {
    /**
     * The Class RealClass2.
     */
    public static final class RealClass2 {
        /**
         * Instantiates a new real class2.
         */
        public RealClass2() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "REAL2";
        }
    }

    /**
     * The Class FakeClass2.
     */
    public static final class FakeClass2 extends MockUp<RealClass2> {
        /**
         * Instantiates a new fake class2.
         */
        public FakeClass2() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        public String getValue() {
            return "TEST2";
        }
    }

    /**
     * Instantiates a new j unit4 decorator test.
     */
    public JUnit4DecoratorTest() {
    }

    /**
     * Before class that runs second.
     */
    @BeforeClass
    public static void beforeClassThatRunsSecond() {
        assertEquals("TEST0", new RealClass0().getValue());
    }

    /**
     * Before class that runs first.
     */
    @BeforeClass
    public static void beforeClassThatRunsFirst() {
        assertEquals("TEST0", new RealClass0().getValue());
    }

    /**
     * Use class scoped mock defined by base class.
     */
    @Test
    public void useClassScopedMockDefinedByBaseClass() {
        assertEquals("TEST0", new RealClass0().getValue());
    }

    /**
     * Set up and use some fakes.
     */
    @Test
    public void setUpAndUseSomeFakes() {
        assertEquals("TEST1", new RealClass1().getValue());
        assertEquals("REAL2", new RealClass2().getValue());

        new FakeClass2();

        assertEquals("TEST2", new RealClass2().getValue());
        assertEquals("TEST1", new RealClass1().getValue());
    }

    /**
     * Set up and use fakes again.
     */
    @Test
    public void setUpAndUseFakesAgain() {
        assertEquals("TEST1", new RealClass1().getValue());
        assertEquals("REAL2", new RealClass2().getValue());

        new FakeClass2();

        assertEquals("TEST2", new RealClass2().getValue());
        assertEquals("TEST1", new RealClass1().getValue());
    }

    /**
     * After test.
     */
    @After
    public void afterTest() {
        assertEquals("REAL2", new RealClass2().getValue());
    }

    /**
     * Class faked in second test class must not be faked for this test class.
     */
    @Test
    public void classFakedInSecondTestClassMustNotBeFakedForThisTestClass() {
        assertEquals("REAL3", new SecondJUnit4DecoratorTest.RealClass3().getValue());
    }
}
