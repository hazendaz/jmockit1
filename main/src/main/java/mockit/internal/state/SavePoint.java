/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.state;

import static mockit.internal.expectations.RecordAndReplayExecution.RECORD_OR_REPLAY_LOCK;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.Set;

import mockit.internal.ClassIdentification;
import mockit.internal.faking.FakeClasses;

/**
 * The Class SavePoint.
 */
public final class SavePoint {
    /** The previous transformed classes. */
    @NonNull
    private final Set<ClassIdentification> previousTransformedClasses;
    /** The previous redefined classes. */
    @NonNull
    private final Map<Class<?>, byte[]> previousRedefinedClasses;
    /** The previous capture transformer count. */
    private final int previousCaptureTransformerCount;
    /** The previous mocked classes. */
    @NonNull
    private final List<Class<?>> previousMockedClasses;
    /** The previous fake classes. */
    @NonNull
    private final FakeClasses.SavePoint previousFakeClasses;

    /**
     * Instantiates a new save point.
     */
    public SavePoint() {
        MockFixture mockFixture = TestRun.mockFixture();
        previousTransformedClasses = mockFixture.getTransformedClasses();
        previousRedefinedClasses = mockFixture.getRedefinedClasses();
        previousCaptureTransformerCount = mockFixture.getCaptureTransformerCount();
        previousMockedClasses = mockFixture.getMockedClasses();
        previousFakeClasses = TestRun.getFakeClasses().new SavePoint();
    }

    /**
     * Rollback.
     */
    public synchronized void rollback() {
        RECORD_OR_REPLAY_LOCK.lock();

        try {
            MockFixture mockFixture = TestRun.mockFixture();
            mockFixture.removeCaptureTransformers(previousCaptureTransformerCount);
            mockFixture.restoreTransformedClasses(previousTransformedClasses);
            mockFixture.restoreRedefinedClasses(previousRedefinedClasses);
            mockFixture.removeMockedClasses(previousMockedClasses);
            previousFakeClasses.rollback();
        } finally {
            RECORD_OR_REPLAY_LOCK.unlock();
        }
    }
}
