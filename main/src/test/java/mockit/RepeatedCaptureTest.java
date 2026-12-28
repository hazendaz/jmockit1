/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The Class RepeatedCaptureTest.
 */
class RepeatedCaptureTest {
    /**
     * The Interface Sink.
     */
    interface Sink {
        /**
         * Take.
         *
         * @param value
         *            the value
         */
        void take(Object value);
    }

    /** The sink. */
    @Injectable
    Sink sink;

    /**
     * Instantiates a new repeated capture test.
     */
    RepeatedCaptureTest() {
    }

    /**
     * Repeated blocks keep their own element types.
     */
    @Test
    void repeatedBlocksKeepTheirOwnElementTypes() {
        sink.take("s");
        sink.take(1);
        for (int i = 0; i < 2; i++) {
            new Verifications() {
                {
                    List<String> strings = new ArrayList<>();
                    sink.take(withCapture(strings));
                    assertEquals(List.of("s"), strings);
                }
            };
            new Verifications() {
                {
                    List<Integer> numbers = new ArrayList<>();
                    sink.take(withCapture(numbers));
                    assertEquals(List.of(1), numbers);
                }
            };
        }
    }

    /**
     * Reused slot follows the local scope.
     */
    @Test
    void reusedSlotFollowsTheLocalScope() {
        List<?>[] array = { List.of("s") };
        sink.take(array);
        sink.take(1);
        new Verifications() {
            {
                {
                    List<List<?>[]> arrays = new ArrayList<>();
                    sink.take(withCapture(arrays));
                    assertEquals(1, arrays.size());
                    assertSame(array, arrays.get(0));
                }
                {
                    List<Integer> numbers = new ArrayList<>();
                    sink.take(withCapture(numbers));
                    assertEquals(List.of(1), numbers);
                }
            }
        };
    }
}
