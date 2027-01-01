/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package consumer;

import mockit.Expectations;

/** Neither optional matcher library is on the compiler classpath. */
final class PredicateOnly extends Expectations {
    /**
     * Instantiates a new predicate only.
     */
    PredicateOnly() {
    }

    /**
     * Match.
     *
     * @return the string
     */
    String match() {
        return withPredicate(s -> s.startsWith("ABC"));
    }
}
