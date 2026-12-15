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
 * The Class ThirdJUnit4DecoratorTest.
 */
public final class ThirdJUnit4DecoratorTest extends BaseJUnit4DecoratorTest {
    /**
     * The Class RealClass4.
     */
    public static final class RealClass4 {
        /**
         * Instantiates a new real class4.
         */
        public RealClass4() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "REAL4";
        }
    }

    /**
     * The Class FakeClass4.
     */
    public static final class FakeClass4 extends MockUp<RealClass4> {
        /**
         * Instantiates a new fake class4.
         */
        public FakeClass4() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        @Mock
        public String getValue() {
            return "TEST4";
        }
    }

    /**
     * Instantiates a new third j unit4 decorator test.
     */
    public ThirdJUnit4DecoratorTest() {
    }

    /**
     * Apply fakes.
     */
    @BeforeClass
    public static void applyFakes() {
        new FakeClass4();
    }

    /**
     * Real classes faked in base class must still be faked here.
     */
    @Test
    public void realClassesFakedInBaseClassMustStillBeFakedHere() {
        assertEquals("TEST0", new RealClass0().getValue());
        assertEquals("TEST1", new RealClass1().getValue());
    }

    /**
     * Real classes faked in other test classes must not be faked here.
     */
    @Test
    public void realClassesFakedInOtherTestClassesMustNotBeFakedHere() {
        assertEquals("REAL2", new JUnit4DecoratorTest.RealClass2().getValue());
        assertEquals("REAL3", new SecondJUnit4DecoratorTest.RealClass3().getValue());
    }

    /**
     * Use class scoped fake defined for this class.
     */
    @Test
    public void useClassScopedFakeDefinedForThisClass() {
        assertEquals("TEST4", new RealClass4().getValue());
    }
}
