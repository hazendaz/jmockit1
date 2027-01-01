/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static mockit.internal.util.Utilities.sameInstance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

import mockit.integration.junit5.JMockitExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Class MockingNewInstancesWithVaryingBehaviorTest.
 */
@ExtendWith(JMockitExtension.class)
class MockingNewInstancesWithVaryingBehaviorTest {

    /** The Constant DATE_FORMAT. */
    static final String DATE_FORMAT = "yyyy-MM-dd";

    /** The Constant FORMATTED_DATE. */
    static final String FORMATTED_DATE = "2012-02-28";

    /** The Constant TIME_FORMAT. */
    static final String TIME_FORMAT = "HH";

    /** The Constant FORMATTED_TIME. */
    static final String FORMATTED_TIME = "13";

    /**
     * Exercise and verify tested code.
     */
    @SuppressWarnings("JavaUtilDate")
    void exerciseAndVerifyTestedCode() {
        Date now = new Date();

        String hour = new SimpleDateFormat(TIME_FORMAT).format(now);
        assertEquals(FORMATTED_TIME, hour);

        String date = new SimpleDateFormat(DATE_FORMAT).format(now);
        assertEquals(FORMATTED_DATE, date);
    }

    // Tests using the Faking API
    // /////////////////////////////////////////////////////////////////////////////////////////////////////////

    /** The date format. */
    DateFormat dateFormat;

    /** The hour format. */
    DateFormat hourFormat;

    /**
     * Using fakes with invocation parameter.
     */
    @Test
    void usingFakesWithInvocationParameter() {
        new MockUp<SimpleDateFormat>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             * @param pattern
             *            the pattern
             */
            @Mock
            void $init(Invocation inv, String pattern) {
                DateFormat dt = inv.getInvokedInstance();
                if (DATE_FORMAT.equals(pattern)) {
                    dateFormat = dt;
                } else if (TIME_FORMAT.equals(pattern)) {
                    hourFormat = dt;
                }
            }
        };

        new MockUp<DateFormat>() {
            /**
             * Format.
             *
             * @param inv
             *            the inv
             * @param d
             *            the d
             *
             * @return the string
             */
            @Mock
            String format(Invocation inv, Date d) {
                assertNotNull(d);
                DateFormat dt = inv.getInvokedInstance();
                if (sameInstance(dt, dateFormat)) {
                    return FORMATTED_DATE;
                }
                if (sameInstance(dt, hourFormat)) {
                    return FORMATTED_TIME;
                } else {
                    return null;
                }
            }
        };

        exerciseAndVerifyTestedCode();
    }

    // Tests using the Mocking API
    // ////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Using instantiation recording.
     *
     * @param anyDateFormat
     *            the any date format
     */
    @Test
    void usingInstantiationRecording(@Mocked SimpleDateFormat anyDateFormat) {
        new Expectations() {
            {
                SimpleDateFormat dateFmt = new SimpleDateFormat(DATE_FORMAT);
                dateFmt.format((Date) any);
                result = FORMATTED_DATE;

                SimpleDateFormat hourFmt = new SimpleDateFormat(TIME_FORMAT);
                hourFmt.format((Date) any);
                result = FORMATTED_TIME;
            }
        };

        exerciseAndVerifyTestedCode();
    }

    /**
     * The Class Collaborator.
     */
    static class Collaborator {

        /** The value. */
        final int value;

        /**
         * Instantiates a new collaborator.
         */
        Collaborator() {
            value = -1;
        }

        /**
         * Instantiates a new collaborator.
         *
         * @param value
         *            the value
         */
        Collaborator(int value) {
            this.value = value;
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        int getValue() {
            return value;
        }

        /**
         * Checks if is positive.
         *
         * @return true, if is positive
         */
        boolean isPositive() {
            return value > 0;
        }
    }

    /** The col. */
    Collaborator col;

    /** The col 5. */
    Collaborator col5;

    /** The col 6. */
    Collaborator col6;

    /**
     * Instantiates a new mocking new instances with varying behavior test.
     */
    MockingNewInstancesWithVaryingBehaviorTest() {
    }

    /**
     * Match method calls on instances created with specific constructor calls.
     *
     * @param anyCol
     *            the any col
     */
    @Test
    void matchMethodCallsOnInstancesCreatedWithSpecificConstructorCalls(@Mocked final Collaborator anyCol) {
        new Expectations() {
            {
                col5 = new Collaborator(5);
                col5.getValue();
                result = 123;
                times = 2;

                col = new Collaborator();
                times = 1;
                col6 = new Collaborator(6);
            }
        };

        assertEquals(0, new Collaborator().getValue());

        Collaborator newCol1 = new Collaborator(5);
        assertEquals(123, newCol1.getValue());

        Collaborator newCol2 = new Collaborator(6);
        assertEquals(0, newCol2.getValue());
        assertFalse(newCol2.isPositive());

        Collaborator newCol3 = new Collaborator(5);
        assertEquals(123, newCol3.getValue());
        assertFalse(newCol3.isPositive());

        new Verifications() {
            {
                new Collaborator(anyInt);
                times = 3;
                col.getValue();
                times = 1;
                col6.getValue();
                times = 1;
                col5.isPositive();
                times = 1;
                col6.isPositive();
                times = 1;
            }
        };
    }

    /**
     * Record different results for instances created with different constructors.
     *
     * @param anyCol
     *            the any col
     */
    @Test
    void recordDifferentResultsForInstancesCreatedWithDifferentConstructors(@Mocked final Collaborator anyCol) {
        new Expectations() {
            {
                anyCol.getValue();
                result = 1;

                Collaborator col2 = new Collaborator(anyInt);
                col2.getValue();
                result = 2;
            }
        };

        int valueFromRecordedConstructor = new Collaborator(10).getValue();
        int valueFromAnyOtherConstructor = new Collaborator().getValue();

        assertEquals(2, valueFromRecordedConstructor);
        assertEquals(1, valueFromAnyOtherConstructor);
    }
}
