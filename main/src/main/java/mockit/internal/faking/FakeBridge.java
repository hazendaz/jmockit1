/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.faking;

import java.lang.reflect.Method;

import mockit.internal.ClassLoadingBridge;
import mockit.internal.state.TestRun;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The Class FakeBridge.
 */
public final class FakeBridge extends ClassLoadingBridge {
    /** The mb. */
    @NonNull
    public static final ClassLoadingBridge MB = new FakeBridge();

    /**
     * Instantiates a new fake bridge.
     */
    private FakeBridge() {
        super("$FB");
    }

    @NonNull
    @Override
    public Object invoke(@Nullable Object faked, Method method, Object @NonNull [] args) {
        if (TestRun.isInsideNoMockingZone()) {
            return false;
        }

        TestRun.enterNoMockingZone();

        try {
            String fakeClassDesc = (String) args[0];

            if (notToBeMocked(faked, fakeClassDesc)) {
                return false;
            }

            Integer fakeStateIndex = (Integer) args[1];
            return TestRun.updateFakeState(fakeClassDesc, faked, fakeStateIndex);
        } finally {
            TestRun.exitNoMockingZone();
        }
    }
}
