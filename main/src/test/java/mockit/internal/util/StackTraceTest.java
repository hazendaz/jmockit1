/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The Class StackTraceTest.
 */
class StackTraceTest {
    /**
     * Instantiates a new stack trace test.
     */
    StackTraceTest() {
    }

    /**
     * Frame.
     *
     * @param type
     *            the type
     *
     * @return the stack trace element
     */
    private static StackTraceElement frame(String type) {
        return new StackTraceElement(type, "call", "Example.java", 12);
    }

    /**
     * Filters framework frames from exception and cause but retains test code.
     */
    @Test
    void filtersFrameworkFramesFromExceptionAndCauseButRetainsTestCode() {
        Throwable cause = new IllegalStateException();
        Throwable failure = new RuntimeException(cause);
        StackTraceElement caller = frame("example.Application");
        StackTraceElement test = frame("mockit.ExampleTest");
        StackTraceElement nested = frame("mockit.ExampleTest$1");
        StackTraceElement nativeCall = new StackTraceElement("sun.Native", "read", "Native.java", -2);
        List<StackTraceElement> frames = new ArrayList<>();
        frames.add(new StackTraceElement("unknown", "call", null, -1));
        for (String type : List.of("jdk.internal.Loader", "sun.Loader", "java.util.List", "java.lang.reflect.Method",
                "org.junit.Runner", "org.testng.TestNG", "org.apache.maven.surefire.Launcher", "org.gradle.Worker",
                "com.intellij.Runner", "org.eclipse.jdt.Runner", "mockit.Tested", "mockit.internal.Helper$Inner",
                "mockit.TestHelper$Inner")) {
            frames.add(frame(type));
        }
        frames.addAll(List.of(caller, nested, test, nativeCall));
        failure.setStackTrace(frames.toArray(new StackTraceElement[0]));
        cause.setStackTrace(new StackTraceElement[] { frame("mockit.Invocations"), caller });

        StackTrace.filterStackTrace(failure);
        assertArrayEquals(new StackTraceElement[] { caller, nested, test, nativeCall }, failure.getStackTrace());
        assertArrayEquals(new StackTraceElement[] { caller }, cause.getStackTrace());
    }

    /**
     * Print collapses only consecutive frames at the same source location.
     */
    @Test
    void printCollapsesOnlyConsecutiveFramesAtTheSameSourceLocation() {
        Throwable failure = new Throwable();
        StackTraceElement first = frame("example.First");
        StackTraceElement second = new StackTraceElement("example.Second", "call", "Other.java", 12);
        failure.setStackTrace(new StackTraceElement[] { first, first, second, first });
        StringBuilder output = new StringBuilder();
        new StackTrace(failure).print(output);
        assertEquals("\tat " + first + "\n\tat " + second + "\n\tat " + first, output.toString());
    }
}
