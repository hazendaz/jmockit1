/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package consumer;

import mockit.Expectations;

import org.hamcrest.Matcher;

/**
 * The Class HamcrestOnly.
 */
final class HamcrestOnly extends Expectations {
    /**
     * Instantiates a new hamcrest only.
     */
    HamcrestOnly() {
    }

    /**
     * Match.
     *
     * @param matcher the matcher
     * @return the string
     */
    String match(Matcher<String> matcher) {
        return withArgThat(matcher);
    }
}
