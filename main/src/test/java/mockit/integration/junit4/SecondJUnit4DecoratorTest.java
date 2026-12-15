/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.integration.junit4;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mockit.Mock;
import mockit.MockUp;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The Class SecondJUnit4DecoratorTest.
 */
public final class SecondJUnit4DecoratorTest {
    /**
     * The Class RealClass3.
     */
    public static final class RealClass3 {
        /**
         * Instantiates a new real class3.
         */
        public RealClass3() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "REAL3";
        }
    }

    /**
     * The Class FakeClass3.
     */
    public static final class FakeClass3 extends MockUp<RealClass3> {
        /**
         * Instantiates a new fake class3.
         */
        public FakeClass3() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        public String getValue() {
            return "TEST3";
        }
    }

    /**
     * Instantiates a new second j unit4 decorator test.
     */
    public SecondJUnit4DecoratorTest() {
    }

    /**
     * Set up fakes.
     */
    @BeforeClass
    public static void setUpFakes() {
        new FakeClass3();
    }

    /**
     * Real classes faked in previous test class must no longer be faked.
     */
    @Test
    public void realClassesFakedInPreviousTestClassMustNoLongerBeFaked() {
        assertEquals("REAL0", new BaseJUnit4DecoratorTest.RealClass0().getValue());
        assertEquals("REAL1", new BaseJUnit4DecoratorTest.RealClass1().getValue());
        assertEquals("REAL2", new JUnit4DecoratorTest.RealClass2().getValue());
    }

    /**
     * Use class scoped fake defined for this class.
     */
    @Test
    public void useClassScopedFakeDefinedForThisClass() {
        assertEquals("TEST3", new RealClass3().getValue());
    }
}
