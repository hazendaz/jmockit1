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
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;

/**
 * The Class BaseJUnit4DecoratorTest.
 */
public class BaseJUnit4DecoratorTest {
    /**
     * The Class RealClass0.
     */
    public static final class RealClass0 {
        /**
         * Instantiates a new real class0.
         */
        public RealClass0() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "REAL0";
        }
    }

    /**
     * The Class FakeClass0.
     */
    public static final class FakeClass0 extends MockUp<RealClass0> {
        /**
         * Instantiates a new fake class0.
         */
        public FakeClass0() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        public String getValue() {
            return "TEST0";
        }
    }

    /**
     * Instantiates a new base j unit4 decorator test.
     */
    public BaseJUnit4DecoratorTest() {
    }

    /**
     * Before class.
     */
    @BeforeClass
    public static void beforeClass() {
        assertEquals("REAL0", new RealClass0().getValue());
        new FakeClass0();
        assertEquals("TEST0", new RealClass0().getValue());
    }

    /**
     * The Class RealClass1.
     */
    public static final class RealClass1 {
        /**
         * Instantiates a new real class1.
         */
        public RealClass1() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "REAL1";
        }
    }

    /**
     * The Class FakeClass1.
     */
    public static final class FakeClass1 extends MockUp<RealClass1> {
        /**
         * Instantiates a new fake class1.
         */
        public FakeClass1() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        public String getValue() {
            return "TEST1";
        }
    }

    /**
     * Before base.
     */
    @Before
    public final void beforeBase() {
        assertEquals("REAL1", new RealClass1().getValue());
        new FakeClass1();
        assertEquals("TEST1", new RealClass1().getValue());
    }

    /**
     * After base.
     */
    @After
    public final void afterBase() {
        assertEquals("TEST0", new RealClass0().getValue());
        assertEquals("TEST1", new RealClass1().getValue());
    }

    /**
     * After class.
     */
    @AfterClass
    public static void afterClass() {
        assertEquals("TEST0", new RealClass0().getValue());
        assertEquals("REAL1", new RealClass1().getValue());
    }
}
