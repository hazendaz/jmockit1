/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package fixture;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import mockit.Verifications;

/**
 * The Class CaptureBlock.
 */
public class CaptureBlock {
    /**
     * Instantiates a new capture block.
     */
    public CaptureBlock() {
    }

    /**
     * Verify.
     *
     * @param sink the sink
     */
    public static void verify(Consumer<Object> sink) {
        new Verifications() {{
            List<String> values = new ArrayList<>();
            sink.accept(withCapture(values));
            if (!values.equals(List.of("item"))) {
                throw new AssertionError("Unexpected captures: " + values);
            }
        }};
    }
}
