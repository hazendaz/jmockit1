/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.capturing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import mockit.Delegate;
import mockit.Expectations;
import mockit.MockUp;
import mockit.Verifications;

import org.junit.jupiter.api.Test;

/**
 * The Class CapturedTypeTest.
 */
class CapturedTypeTest {
    /**
     * Instantiates a new captured type test.
     */
    CapturedTypeTest() {
    }

    /**
     * Excludes mocking types and arrays even when capturing object.
     */
    @Test
    void excludesMockingTypesAndArraysEvenWhenCapturingObject() {
        CapturedType type = new CapturedType(Object.class);
        for (Class<?> excluded : List.of(Object.class, Object[].class, MockUp.class, Expectations.class,
                Verifications.class, Delegate.class, Runnable.class)) {
            assertFalse(type.isToBeCaptured(excluded), excluded.getName());
        }
        assertTrue(type.isToBeCaptured(Candidate.class));
        assertFalse(new CapturedType(Runnable.class).isToBeCaptured(Candidate.class));
    }

    /**
     * The Class Candidate.
     */
    static class Candidate {

        /**
         * Instantiates a new candidate.
         */
        Candidate() {
        }
    }

    /**
     * Distinguishes framework classes from eligible subpackages.
     */
    @Test
    void distinguishesFrameworkClassesFromEligibleSubpackages() {
        for (String name : List.of("jdk/internal/Loader", "sun/io/Reader", "com/sun/tools/Compiler",
                "com/intellij/Runner", "org/gradle/Worker", "org/hamcrest/Matcher", "org/testng/TestNG",
                "org/junit/Assert", "junit/framework/TestCase", "java/lang/String")) {
            assertTrue(CapturedType.isNotToBeCaptured(null, name), name);
        }
        for (String name : List.of("com/sun/proxy/Service", "com/sun/org/Parser", "java/util/concurrent/Task",
                "sun/management/Monitor", "org/example/Order")) {
            assertFalse(CapturedType.isNotToBeCaptured(null, name), name);
        }
    }
}
