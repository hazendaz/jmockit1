/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Panel;
import java.lang.reflect.Constructor;
import java.rmi.RMISecurityException;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import javax.accessibility.AccessibleContext;
import javax.sound.midi.Patch;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicColorChooserUI;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/**
 * The Class FakingTest.
 */
final class FakingTest {

    /**
     * Attempt to apply fake without the target type.
     */
    @Test
    public void attemptToApplyFakeWithoutTheTargetType() {
        Throwable throwable = assertThrows(IllegalArgumentException.class, () -> {
            new MockUp() {
            };
        });
        assertEquals("No target type", throwable.getMessage());
    }

    // Fakes for classes
    // ///////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Fake A class.
     */
    @Test
    void fakeAClass() {
        new MockUp<Panel>() {
            /**
             * Gets the component count.
             *
             * @return the component count
             */
            @Mock
            int getComponentCount() {
                return 123;
            }
        };

        assertEquals(123, new Panel().getComponentCount());
    }

    /**
     * The Class Main.
     */
    static final class Main {

        /** The Constant atomicCount. */
        static final AtomicIntegerFieldUpdater<Main> atomicCount = AtomicIntegerFieldUpdater.newUpdater(Main.class,
                "count");

        /** The count. */
        volatile int count;

        /** The max. */
        int max = 2;

        /**
         * Instantiates a new main.
         */
        Main() {
        }

        /**
         * Increment.
         *
         * @return true, if successful
         */
        boolean increment() {
            while (true) {
                int currentCount = count;

                if (currentCount >= max) {
                    return false;
                }

                if (atomicCount.compareAndSet(this, currentCount, currentCount + 1)) {
                    return true;
                }
            }
        }
    }

    /**
     * Fake A given class.
     */
    @Test
    void fakeAGivenClass() {
        final Main main = new Main();

        new MockUp<AtomicIntegerFieldUpdater<?>>(Main.atomicCount.getClass()) {
            /** The second. */
            boolean second;

            /**
             * Compare and set.
             *
             * @param obj
             *            the obj
             * @param expect
             *            the expect
             * @param update
             *            the update
             *
             * @return true, if successful
             */
            @Mock
            public boolean compareAndSet(Object obj, int expect, int update) {
                assertSame(main, obj);
                assertEquals(0, expect);
                assertEquals(1, update);

                if (second) {
                    return true;
                }

                second = true;
                return false;
            }
        };

        assertTrue(main.increment());
    }

    /**
     * Attempt to fake given class but pass null.
     */
    @Test
    public void attemptToFakeGivenClassButPassNull() {
        Class<?> clazz = null;
        assertThrows(NullPointerException.class, () -> {
            new MockUp<Panel>(clazz) {
            };
        });
    }

    /**
     * The Class FakeForGivenClass.
     */
    @SuppressWarnings("rawtypes")
    static class FakeForGivenClass extends MockUp {

        /**
         * Instantiates a new fake for given class.
         */
        @SuppressWarnings("unchecked")
        FakeForGivenClass() {
            super(Panel.class);
        }

        /**
         * Gets the name.
         *
         * @return the name
         */
        @Mock
        String getName() {
            return "mock";
        }
    }

    /**
     * Fake given class using named fake.
     */
    @Test
    void fakeGivenClassUsingNamedFake() {
        new FakeForGivenClass();

        String s = new Panel().getName();

        assertEquals("mock", s);
    }

    // Fakes for other situations
    // //////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Verifies that a single fake implements both supplier methods of an intersection type.
     *
     * @param <M>
     *            the intersection of {@link IntSupplier} and {@link BooleanSupplier}
     */
    @Test
    <M extends IntSupplier & BooleanSupplier> void fakeBothInterfacesOfAnIntersectionType() {
        M instance = new MockUp<M>() {
            @Mock
            int getAsInt() {
                return 42;
            }

            @Mock
            boolean getAsBoolean() {
                return true;
            }
        }.getMockInstance();

        assertEquals(42, instance.getAsInt());
        assertTrue(instance.getAsBoolean());
    }

    /**
     * Attempt to fake class and interface at once.
     *
     * @param <M>
     *            the generic type
     */
    @Test
    public <M extends Panel & Runnable> void attemptToFakeClassAndInterfaceAtOnce() {
        Throwable throwable = assertThrows(RuntimeException.class, () -> {
            new MockUp<M>() {
                /**
                 * Gets the name.
                 *
                 * @return the name
                 */
                @Mock
                String getName() {
                    return "";
                }

                /**
                 * Run.
                 */
                @Mock
                void run() {
                }
            };
        });
        // Java 11 gets null pointer instead of IllegalArgumentException
        if (throwable.getMessage() != null) {
            assertEquals("java.awt.Panel is not an interface", throwable.getMessage());
        }
    }

    /**
     * Fake using invocation parameters.
     */
    @Test
    void fakeUsingInvocationParameters() {
        new MockUp<Panel>() {
            /**
             * Init.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void $init(Invocation inv) {
                Panel it = inv.getInvokedInstance();
                assertNotNull(it);
            }

            /**
             * Get baseline.
             *
             * @param inv
             *            the inv
             * @param unusedW
             *            the unused w
             * @param unusedH
             *            the unused h
             *
             * @return the int
             */
            @Mock
            int getBaseline(Invocation inv, int unusedW, int unusedH) {
                return inv.proceed();
            }
        };

        int i = new Panel().getBaseline(20, 15);

        assertEquals(-1, i);
    }

    /**
     * The Class PublicNamedFakeWithNoInvocationParameters.
     */
    public static class PublicNamedFakeWithNoInvocationParameters extends MockUp<Panel> {

        /** The executed. */
        boolean executed;

        /**
         * Instantiates a new public named fake with no invocation parameters.
         */
        public PublicNamedFakeWithNoInvocationParameters() {
        }

        /**
         * $init.
         */
        @Mock
        public void $init() {
            executed = true;
        }

        /**
         * Gets the name.
         *
         * @return the name
         */
        @Mock
        public String getName() {
            return "test";
        }
    }

    /**
     * Public named fake with no invocation parameter.
     */
    @Test
    void publicNamedFakeWithNoInvocationParameter() {
        PublicNamedFakeWithNoInvocationParameters fake = new PublicNamedFakeWithNoInvocationParameters();

        Panel panel = new Panel();
        assertTrue(fake.executed);

        String name = panel.getName();
        assertEquals("test", name);
    }

    /**
     * Faking of annotated class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @SuppressWarnings("deprecation")
    void fakingOfAnnotatedClass() throws Exception {
        new MockUp<RMISecurityException>() {
            /**
             * Init.
             *
             * @param s
             *            the s
             */
            @Mock
            void $init(String s) {
                assertNotNull(s);
            }
        };

        assertTrue(RMISecurityException.class.isAnnotationPresent(Deprecated.class));

        Constructor<RMISecurityException> aConstructor = RMISecurityException.class
                .getDeclaredConstructor(String.class);
        assertTrue(aConstructor.isAnnotationPresent(Deprecated.class));

        Deprecated deprecated = aConstructor.getAnnotation(Deprecated.class);
        assertNotNull(deprecated);
    }

    /**
     * Fake same class twice using separate fakes.
     */
    @Test
    void fakeSameClassTwiceUsingSeparateFakes() {
        Panel a = new Panel();

        /**
         * The Class Fake1.
         */
        class Fake1 extends MockUp<Panel> {
            /**
             * Instantiates a new fake1.
             */
            Fake1() {
            }

            /**
             * Add notify.
             */
            @Mock
            void addNotify() {
            }
        }
        new Fake1();
        a.addNotify();

        new MockUp<Panel>() {
            /**
             * Gets the accessible context.
             *
             * @return the accessible context
             */
            @Mock
            AccessibleContext getAccessibleContext() {
                return null;
            }
        };
        a.addNotify(); // still faked
        a.getAccessibleContext();
    }

    /**
     * Fake constructor of inner class.
     */
    @Test
    void fakeConstructorOfInnerClass() {
        final BasicColorChooserUI outer = new BasicColorChooserUI();
        final boolean[] constructed = { false };

        new MockUp<BasicColorChooserUI.PropertyHandler>() {
            /**
             * Init.
             *
             * @param o
             *            the o
             */
            @Mock
            void $init(BasicColorChooserUI o) {
                assertSame(outer, o);
                constructed[0] = true;
            }
        };

        outer.new PropertyHandler();
        assertTrue(constructed[0]);
    }

    /**
     * Call fake method from AWT event dispatching thread.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void callFakeMethodFromAWTEventDispatchingThread() throws Exception {
        new MockUp<Panel>() {
            /**
             * Gets the component count.
             *
             * @return the component count
             */
            @Mock
            int getComponentCount() {
                return 10;
            }
        };

        SwingUtilities.invokeAndWait(() -> {
            int i = new Panel().getComponentCount();
            assertEquals(10, i);
        });
    }

    /**
     * The Class JRESubclass.
     */
    static final class JRESubclass extends Patch {
        /**
         * Instantiates a new JRE subclass.
         *
         * @param i
         *            the i
         * @param j
         *            the j
         */
        JRESubclass(int i, int j) {
            super(i, j);
        }
    }

    /**
     * Anonymous fake for JRE subclass having fake method for JRE method.
     */
    @Test
    void anonymousFakeForJRESubclassHavingFakeMethodForJREMethod() {
        new MockUp<JRESubclass>() {
            /**
             * Gets the bank.
             *
             * @return the bank
             */
            @Mock
            int getBank() {
                return 123;
            }
        };

        Patch t = new JRESubclass(1, 2);
        int i = t.getBank();

        assertEquals(123, i);
    }

    /** The fake torn down. */
    static Boolean fakeTornDown;

    /**
     * Instantiates a new faking test.
     */
    FakingTest() {
    }

    /**
     * The Class FakeWithActionOnTearDown.
     */
    static final class FakeWithActionOnTearDown extends MockUp<Panel> {
        /**
         * Instantiates a new fake with action on tear down.
         */
        FakeWithActionOnTearDown() {
        }

        @Override
        protected void onTearDown() {
            fakeTornDown = true;
        }
    }

    /**
     * Perform action on fake tear down.
     */
    @Test
    void performActionOnFakeTearDown() {
        fakeTornDown = false;
        new FakeWithActionOnTearDown();
        assertFalse(fakeTornDown);
    }

    /**
     * Verify fake applied in test was torn down.
     */
    @AfterAll
    static void verifyFakeAppliedInTestWasTornDown() {
        assertTrue(fakeTornDown == null || fakeTornDown);
    }

    /**
     * Fake varargs method with proceeding fake method which passes replacement arguments.
     */
    @Test
    void fakeVarargsMethodWithProceedingFakeMethodWhichPassesReplacementArguments() {
        new MockUp<ProcessBuilder>() {
            /**
             * Command.
             *
             * @param inv
             *            the inv
             * @param unusedCommand
             *            the unused command
             *
             * @return the process builder
             */
            @Mock
            ProcessBuilder command(Invocation inv, String... unusedCommand) {
                String[] newArgs = { "replaced" };
                return inv.proceed((Object) newArgs);
            }
        };

        new ProcessBuilder().command("test", "something");
    }
}
