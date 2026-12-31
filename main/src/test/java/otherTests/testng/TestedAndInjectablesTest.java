/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.testng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.Callable;

import mockit.Expectations;
import mockit.Injectable;
import mockit.Tested;
import mockit.Verifications;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * The Class TestedAndInjectablesTest.
 */
public final class TestedAndInjectablesTest {
    /**
     * The Class UtilityClass.
     */
    static final class UtilityClass {
        /** The name. */
        String name;
        /** The collaborator1. */
        Collaborator collaborator1;
        /** The collaborator2. */
        Collaborator collaborator2;

        /**
         * Instantiates a new utility class.
         */
        UtilityClass() {
        }
    }

    /**
     * The Class Collaborator.
     */
    static class Collaborator {
        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
        }

        /**
         * Do something.
         */
        void doSomething() {
        }
    }

    /**
     * The Class SUT.
     */
    static class SUT {
        /** The collaborator1. */
        final Collaborator collaborator1;
        /** The collaborator2. */
        Collaborator collaborator2;

        /**
         * Instantiates a new sut.
         *
         * @param collaborator1
         *            the collaborator1
         */
        SUT(Collaborator collaborator1) {
            this.collaborator1 = collaborator1;
        }

        /**
         * Use collaborators.
         */
        void useCollaborators() {
            collaborator1.doSomething();
            collaborator2.doSomething();
        }
    }

    /** The util. */
    @Tested(availableDuringSetup = true)
    UtilityClass util;
    /** The previous utility class instance. */
    UtilityClass previousUtilityClassInstance;
    /** The util name. */
    @Injectable("util")
    String utilName;

    /** The tested1. */
    @Tested
    SUT tested1;
    /** The collaborator1. */
    @Injectable
    Collaborator collaborator1;

    /** The tested2. */
    @Tested
    SUT tested2;
    /** The tested3. */
    @Tested
    final SUT tested3 = new SUT(new Collaborator());
    /** The tested4. */
    @Tested
    final SUT tested4 = null;

    /** The first tested object. */
    SUT firstTestedObject;
    /** The first mocked object. */
    Collaborator firstMockedObject;

    /**
     * Set up.
     */
    @BeforeMethod
    public void setUp() {
        assertUtilObjectIsAvailable();
        tested2 = new SUT(new Collaborator());
    }

    /**
     * Assert util object is available.
     */
    void assertUtilObjectIsAvailable() {
        assertNotNull(util);
        assertEquals("util", util.name);
        assertSame(util.collaborator1, collaborator1);
    }

    /**
     * Tear down.
     */
    @AfterMethod
    public void tearDown() {
        assertUtilObjectIsAvailable();
    }

    /** The collaborator2. */
    @Injectable
    Collaborator collaborator2;

    /**
     * First test.
     */
    @Test
    public void firstTest() {
        assertSame(util.collaborator1, collaborator1);
        assertSame(util.collaborator2, collaborator2);

        assertNotNull(tested1);
        firstTestedObject = tested1;

        assertNotNull(collaborator1);
        firstMockedObject = collaborator1;

        assertNotNull(collaborator2);

        assertStatesOfTestedObjects(collaborator2);

        new Expectations() {
            {
                collaborator1.doSomething();
                collaborator2.doSomething();
            }
        };

        tested1.useCollaborators();

        previousUtilityClassInstance = util;
    }

    /**
     * Assert states of tested objects.
     *
     * @param col2
     *            the col2
     */
    void assertStatesOfTestedObjects(Collaborator col2) {
        assertSame(collaborator1, tested1.collaborator1);
        assertSame(col2, tested1.collaborator2);

        assertNotSame(collaborator1, tested2.collaborator1);
        assertSame(col2, tested2.collaborator2);

        assertNotSame(collaborator1, tested3.collaborator1);
        assertNotNull(tested3.collaborator2);

        assertNull(tested4);
    }

    /**
     * Second test.
     */
    @Test(dependsOnMethods = "firstTest")
    public void secondTest() {
        assertSame(util.collaborator1, collaborator1);

        assertSame(firstMockedObject, collaborator1);
        assertNotSame(firstTestedObject, tested1);

        assertStatesOfTestedObjects(collaborator2);

        assertNotSame(previousUtilityClassInstance, util);
    }

    /** The mock. */
    @Injectable
    Callable<String> mock;

    /**
     * Instantiates a new tested and injectables test.
     */
    public TestedAndInjectablesTest() {
    }

    /**
     * Record and verify expectations on mocked interface.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void recordAndVerifyExpectationsOnMockedInterface() throws Exception {
        new Expectations() {
            {
                mock.call();
                result = "test";
                minTimes = 0;
            }
        };

        String value = mock.call();

        assertEquals("test", value);
        new Verifications() {
            {
                mock.call();
                times = 1;
            }
        };
    }
}
