/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.function.IntUnaryOperator;

import mockit.internal.expectations.ActiveInvocations;
import mockit.internal.expectations.RecordAndReplayExecution;
import mockit.internal.state.TestRun;

import org.junit.jupiter.api.Test;

/**
 * The Class ActiveInvocationsTest.
 */
class ActiveInvocationsTest {
    /**
     * Instantiates a new active invocations test.
     */
    ActiveInvocationsTest() {
    }

    /**
     * Callbacks outside an invocation block do not create a recording.
     */
    @Test
    void callbacksOutsideAnInvocationBlockDoNotCreateARecording() {
        assertNull(TestRun.getRecordAndReplayForRunningTest());
        invokeCallbacks();
        assertNull(TestRun.getRecordAndReplayForRunningTest());
    }

    /**
     * Callbacks during replay leave recorded arguments and counts intact.
     *
     * @param operation
     *            the operation
     */
    @Test
    @SuppressWarnings("ReturnValueIgnored") // Recording and verification only specify the invocation.
    void callbacksDuringReplayLeaveRecordedArgumentsAndCountsIntact(@Injectable IntUnaryOperator operation) {
        new Expectations() {
            {
                operation.applyAsInt(3);
                result = 9;
                times = 1;
            }
        };
        assertEquals(9, operation.applyAsInt(3));
        RecordAndReplayExecution replay = TestRun.getRecordAndReplayForRunningTest();
        invokeCallbacks();
        assertSame(replay, TestRun.getRecordAndReplayForRunningTest());
        new Verifications() {
            {
                operation.applyAsInt(3);
                times = 1;
            }
        };
    }

    /**
     * Invoke callbacks.
     */
    private static void invokeCallbacks() {
        ActiveInvocations.anyInt();
        ActiveInvocations.moveArgMatcher(0, 1);
        ActiveInvocations.setExpectedArgumentType(0, "java/lang/String");
        ActiveInvocations.setExpectedMultiArgumentType(0, "java/lang/String");
        assertNull(ActiveInvocations.matchedArgument(0, null));
        ActiveInvocations.addResult(42);
        ActiveInvocations.times(2);
        ActiveInvocations.minTimes(2);
        ActiveInvocations.maxTimes(3);
    }
}
