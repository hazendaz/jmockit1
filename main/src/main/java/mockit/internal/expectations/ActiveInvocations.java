/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_BOOLEAN;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_BYTE;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_CHAR;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_DOUBLE;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_FLOAT;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_INT;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_LONG;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_SHORT;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_STRING;
import static mockit.internal.expectations.argumentMatching.AlwaysTrueMatcher.ANY_VALUE;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import mockit.internal.expectations.argumentMatching.ArgumentMatcher;
import mockit.internal.expectations.transformation.ArgumentCapturing;
import mockit.internal.state.TestRun;
import mockit.internal.util.ClassLoad;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Class ActiveInvocations.
 */
@SuppressWarnings("unused")
public final class ActiveInvocations {
    /**
     * Instantiates a new active invocations.
     */
    private ActiveInvocations() {
    }

    /**
     * Any string.
     */
    public static void anyString() {
        addArgMatcher(ANY_STRING);
    }

    /**
     * Any boolean.
     */
    public static void anyBoolean() {
        addArgMatcher(ANY_BOOLEAN);
    }

    /**
     * Any char.
     */
    public static void anyChar() {
        addArgMatcher(ANY_CHAR);
    }

    /**
     * Any byte.
     */
    public static void anyByte() {
        addArgMatcher(ANY_BYTE);
    }

    /**
     * Any short.
     */
    public static void anyShort() {
        addArgMatcher(ANY_SHORT);
    }

    /**
     * Any int.
     */
    public static void anyInt() {
        addArgMatcher(ANY_INT);
    }

    /**
     * Any float.
     */
    public static void anyFloat() {
        addArgMatcher(ANY_FLOAT);
    }

    /**
     * Any long.
     */
    public static void anyLong() {
        addArgMatcher(ANY_LONG);
    }

    /**
     * Any double.
     */
    public static void anyDouble() {
        addArgMatcher(ANY_DOUBLE);
    }

    /**
     * Any.
     */
    public static void any() {
        addArgMatcher(ANY_VALUE);
    }

    /**
     * Add arg matcher.
     *
     * @param argumentMatcher
     *            the argument matcher
     */
    private static void addArgMatcher(@NonNull ArgumentMatcher<?> argumentMatcher) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                currentPhase.addArgMatcher(argumentMatcher);
            }
        }
    }

    /**
     * Move arg matcher.
     *
     * @param originalMatcherIndex
     *            the original matcher index
     * @param toIndex
     *            the to index
     */
    public static void moveArgMatcher(@NonNegative int originalMatcherIndex, @NonNegative int toIndex) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                currentPhase.moveArgMatcher(originalMatcherIndex, toIndex);
            }
        }
    }

    /**
     * Set expected argument type.
     *
     * @param parameterIndex
     *            the parameter index
     * @param typeDesc
     *            the type desc
     */
    public static void setExpectedArgumentType(@NonNegative int parameterIndex, @NonNull String typeDesc) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                Class<?> argumentType = ClassLoad.loadByInternalName(typeDesc);
                currentPhase.setExpectedSingleArgumentType(parameterIndex, argumentType);
            }
        }
    }

    /**
     * Set expected argument type.
     *
     * @param parameterIndex
     *            the parameter index
     * @param varIndex
     *            the var index
     */
    public static void setExpectedArgumentType(@NonNegative int parameterIndex, int varIndex) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            String typeDesc = ArgumentCapturing.extractArgumentType(varIndex);

            if (typeDesc != null) {
                TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

                if (currentPhase != null) {
                    Class<?> argumentType = ClassLoad.loadByInternalName(typeDesc);
                    currentPhase.setExpectedMultiArgumentType(parameterIndex, argumentType);
                }
            }
        }
    }

    /**
     * Matched argument.
     *
     * @param parameterIndex
     *            the parameter index
     * @param argTypeDesc
     *            the arg type desc
     *
     * @return the object
     */
    @Nullable
    public static Object matchedArgument(@NonNegative int parameterIndex, @Nullable String argTypeDesc) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            BaseVerificationPhase verificationPhase = (BaseVerificationPhase) instance.getCurrentTestOnlyPhase();

            if (verificationPhase != null) {
                return verificationPhase.getArgumentValueForCurrentVerification(parameterIndex);
            }
        }

        return null;
    }

    /**
     * Add result.
     *
     * @param result
     *            the result
     */
    public static void addResult(@Nullable Object result) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            RecordPhase recordPhase = instance.getRecordPhase();

            if (recordPhase != null) {
                recordPhase.addResult(result);
            }
        }
    }

    /**
     * Times.
     *
     * @param n
     *            the n
     */
    public static void times(int n) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                currentPhase.handleInvocationCountConstraint(n, n);
            }
        }
    }

    /**
     * Min times.
     *
     * @param n
     *            the n
     */
    public static void minTimes(int n) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                currentPhase.handleInvocationCountConstraint(n, -1);
            }
        }
    }

    /**
     * Max times.
     *
     * @param n
     *            the n
     */
    public static void maxTimes(int n) {
        RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();

        if (instance != null) {
            TestOnlyPhase currentPhase = instance.getCurrentTestOnlyPhase();

            if (currentPhase != null) {
                currentPhase.setMaxInvocationCount(n);
            }
        }
    }

    /**
     * End invocations.
     */
    public static void endInvocations() {
        TestRun.enterNoMockingZone();

        try {
            RecordAndReplayExecution instance = TestRun.getRecordAndReplayForRunningTest();
            assert instance != null;
            instance.endInvocations();
        } finally {
            TestRun.exitNoMockingZone();
        }
    }
}
