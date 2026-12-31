/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package consumer;

import mockit.Expectations;

/** Compiling this subclass forces javac to read the inherited Invocations signatures. */
final class WithoutHamcrest extends Expectations {
}
