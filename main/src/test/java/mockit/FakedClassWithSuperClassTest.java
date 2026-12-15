/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The Class FakedClassWithSuperClassTest.
 */
final class FakedClassWithSuperClassTest {

    /**
     * The Class BaseClass.
     */
    static class BaseClass {
        /**
         * Instantiates a new base class.
         */
        BaseClass() {
        }

        /**
         * Do something.
         *
         * @return the int
         */
        protected int doSomething() {
            return 123;
        }
    }

    /**
     * The Class Subclass.
     */
    public static class Subclass extends BaseClass {
        /**
         * Instantiates a new subclass.
         */
        public Subclass() {
        }

        /**
         * Gets the single instance of Subclass.
         *
         * @return single instance of Subclass
         */
        BaseClass getInstance() {
            return this;
        }
    }

    /**
     * The Class FakeForSubclass.
     */
    public static final class FakeForSubclass extends MockUp<Subclass> {

        /**
         * Instantiates a new fake for subclass.
         */
        public FakeForSubclass() {
        }

        /**
         * Do something.
         *
         * @return the int
         */
        @Mock
        public int doSomething() {
            return 1;
        }
    }

    /**
     * Instantiates a new faked class with super class test.
     */
    FakedClassWithSuperClassTest() {
    }

    /**
     * Fake only instances of the class specified to be faked.
     */
    @Test
    void fakeOnlyInstancesOfTheClassSpecifiedToBeFaked() {
        BaseClass d = new Subclass();
        assertEquals(123, d.doSomething());

        new FakeForSubclass();

        assertEquals(1, d.doSomething());
        assertEquals(123, new BaseClass().doSomething());
        assertEquals(1, new Subclass().doSomething());
        assertEquals(123, new BaseClass() {
        }.doSomething());
        assertEquals(1, new Subclass() {
        }.doSomething());
    }

    /**
     * Fake only instances of the class specified to be faked using fake method bridge.
     */
    @Test
    void fakeOnlyInstancesOfTheClassSpecifiedToBeFaked_usingFakeMethodBridge() {
        BaseClass d = new Subclass();
        assertEquals(123, d.doSomething());

        new MockUp<Subclass>() {
            /**
             * Do something.
             *
             * @return the int
             */
            @Mock
            int doSomething() {
                return 2;
            }
        };

        assertEquals(123, new BaseClass().doSomething());
        assertEquals(2, d.doSomething());
        assertEquals(2, new Subclass().doSomething());
        assertEquals(123, new BaseClass() {
        }.doSomething());
        assertEquals(2, new Subclass() {
        }.doSomething());
    }
}
