/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package consumer;

import mockit.Expectations;

import org.assertj.core.api.Condition;

/**
 * The Class AssertJOnly.
 */
final class AssertJOnly extends Expectations {
    /**
     * Instantiates a new assert j only.
     */
    AssertJOnly() {
    }

    /**
     * Match.
     *
     * @param condition the condition
     * @return the string
     */
    String match(Condition<String> condition) {
        return withCondition(condition);
    }
}
