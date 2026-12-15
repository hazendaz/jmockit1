/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import javax.security.auth.Subject;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.login.AppConfigurationEntry;
import javax.security.auth.login.Configuration;
import javax.security.auth.login.LoginContext;
import javax.security.auth.login.LoginException;
import javax.security.auth.spi.LoginModule;

import org.junit.jupiter.api.Test;

/**
 * The Class FakeLoginContextTest.
 */
final class FakeLoginContextTest {

    /**
     * Instantiates a new fake login context test.
     */
    FakeLoginContextTest() {
    }

    /**
     * Fake JRE method and constructor using fake class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void fakeJREMethodAndConstructorUsingFakeClass() throws Exception {
        new FakeLoginContext();

        new LoginContext("test", (CallbackHandler) null).login();
    }

    /**
     * The Class FakeLoginContext.
     */
    public static class FakeLoginContext extends MockUp<LoginContext> {

        /**
         * Instantiates a new fake login context.
         */
        public FakeLoginContext() {
        }

        /**
         * $init.
         *
         * @param name
         *            the name
         * @param callbackHandler
         *            the callback handler
         */
        @Mock
        public void $init(String name, CallbackHandler callbackHandler) {
            assertEquals("test", name);
            assertNull(callbackHandler);
        }

        /**
         * Login.
         */
        @Mock
        public void login() {
        }

        /**
         * Gets the subject.
         *
         * @return the subject
         */
        @Mock
        public Subject getSubject() {
            return null;
        }
    }

    /**
     * Fake JRE method and constructor with fake class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void fakeJREMethodAndConstructorWithFakeClass() throws Exception {
        new MockUp<LoginContext>() {
            /**
             * Init.
             *
             * @param name
             *            the name
             */
            @Mock
            void $init(String name) {
                assertEquals("test", name);
            }

            /**
             * Login.
             *
             * @throws LoginException
             *             the login exception
             */
            @Mock
            void login() throws LoginException {
                throw new LoginException();
            }
        };

        assertThrows(LoginException.class, () -> {
            new LoginContext("test").login();
        });
    }

    /**
     * Fake JRE class with stubs.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void fakeJREClassWithStubs() throws Exception {
        new FakeLoginContextWithStubs();

        LoginContext context = new LoginContext("");
        context.login();
        context.logout();
    }

    /**
     * The Class FakeLoginContextWithStubs.
     */
    static final class FakeLoginContextWithStubs extends MockUp<LoginContext> {

        /**
         * Instantiates a new fake login context with stubs.
         */
        FakeLoginContextWithStubs() {
        }

        /**
         * $init.
         *
         * @param s
         *            the s
         */
        @Mock
        void $init(String s) {
        }

        /**
         * Logout.
         */
        @Mock
        void logout() {
        }

        /**
         * Login.
         */
        @Mock
        void login() {
        }
    }

    /**
     * Access faked instance.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void accessFakedInstance() throws Exception {
        new MockUp<LoginContext>() {
            /** The test subject. */
            Subject testSubject;

            /**
             * Init.
             *
             * @param inv
             *            the inv
             * @param name
             *            the name
             * @param subject
             *            the subject
             */
            @Mock
            void $init(Invocation inv, String name, Subject subject) {
                assertNotNull(name);
                assertNotNull(subject);
                LoginContext it = inv.getInvokedInstance();
                assertNotNull(it);
                assertEquals(1, inv.getInvocationCount());
            }

            /**
             * Login.
             *
             * @param inv
             *            the inv
             */
            @Mock
            void login(Invocation inv) {
                LoginContext it = inv.getInvokedInstance();
                assertNull(it.getSubject()); // returns null until the subject is authenticated
                testSubject = new Subject();
            }

            /**
             * Logout.
             */
            @Mock
            void logout() {
                testSubject = null;
            }

            /**
             * Gets the subject.
             *
             * @return the subject
             */
            @Mock
            Subject getSubject() {
                return testSubject;
            }
        };

        LoginContext fakedInstance = new LoginContext("test", new Subject());
        assertNull(fakedInstance.getSubject());
        fakedInstance.login();
        assertNotNull(fakedInstance.getSubject());
        fakedInstance.logout();
        assertNull(fakedInstance.getSubject());
    }

    /**
     * Proceed into real implementations of faked methods.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void proceedIntoRealImplementationsOfFakedMethods() throws Exception {
        // Create objects to be exercised by the code under test:
        Configuration configuration = new Configuration() {
            @Override
            public AppConfigurationEntry[] getAppConfigurationEntry(String name) {
                Map<String, ?> options = Map.of();

                return new AppConfigurationEntry[] { new AppConfigurationEntry(TestLoginModule.class.getName(),
                        AppConfigurationEntry.LoginModuleControlFlag.SUFFICIENT, options) };
            }
        };

        LoginContext loginContext = new LoginContext("test", null, null, configuration);

        // Apply fakes:
        ProceedingFakeLoginContext fakeInstance = new ProceedingFakeLoginContext();

        // Exercise the code under test:
        assertNull(loginContext.getSubject());
        loginContext.login();
        assertNotNull(loginContext.getSubject());
        assertTrue(fakeInstance.loggedIn);

        fakeInstance.ignoreLogout = true;
        loginContext.logout();
        assertTrue(fakeInstance.loggedIn);

        fakeInstance.ignoreLogout = false;
        loginContext.logout();
        assertFalse(fakeInstance.loggedIn);
    }

    /**
     * The Class ProceedingFakeLoginContext.
     */
    static final class ProceedingFakeLoginContext extends MockUp<LoginContext> {

        /** The ignore logout. */
        boolean ignoreLogout;

        /** The logged in. */
        boolean loggedIn;

        /**
         * Instantiates a new proceeding fake login context.
         */
        ProceedingFakeLoginContext() {
        }

        /**
         * Login.
         *
         * @param inv
         *            the inv
         */
        @Mock
        void login(Invocation inv) {
            LoginContext it = inv.getInvokedInstance();

            try {
                inv.proceed();
                loggedIn = true;
            } finally {
                it.getSubject();
            }
        }

        /**
         * Logout.
         *
         * @param inv
         *            the inv
         */
        @Mock
        void logout(Invocation inv) {
            if (!ignoreLogout) {
                inv.proceed();
                loggedIn = false;
            }
        }
    }

    /**
     * The Class TestLoginModule.
     */
    public static class TestLoginModule implements LoginModule {
        /**
         * Instantiates a new test login module.
         */
        public TestLoginModule() {
        }

        @Override
        public void initialize(Subject subject, CallbackHandler callbackHandler, Map<String, ?> sharedState,
                Map<String, ?> options) {
        }

        @Override
        public boolean login() {
            return true;
        }

        @Override
        public boolean commit() {
            return true;
        }

        @Override
        public boolean abort() {
            return false;
        }

        @Override
        public boolean logout() {
            return true;
        }
    }
}
