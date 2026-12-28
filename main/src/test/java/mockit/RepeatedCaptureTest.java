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

class RepeatedCaptureTest {
    interface Sink {
        void take(Object value);
    }

    @Injectable
    Sink sink;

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
