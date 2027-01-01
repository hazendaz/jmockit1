/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
import org.junit.jupiter.api.Test;

/**
 * The Class ClassInDefaultPackageTest.
 */
@SuppressWarnings("DefaultPackage")
class ClassInDefaultPackageTest {
    /**
     * Instantiates a new class in default package test.
     */
    ClassInDefaultPackageTest() {
    }

    /**
     * First test.
     */
    @Test
    void firstTest() {
        new ClassInDefaultPackage().doSomething(ClassInDefaultPackage.NestedEnum.First);
    }

    /**
     * Second test.
     */
    @Test
    void secondTest() {
        new ClassInDefaultPackage().doSomething(ClassInDefaultPackage.NestedEnum.Second);
    }
}
