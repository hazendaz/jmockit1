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
 * The Class MockLoginContextTest.
 */
public final class MockLoginContextTest {

    /**
     * Instantiates a new mock login context test.
     */
    public MockLoginContextTest() {
    }

    /**
     * Mock jre method and constructor using annotated mock class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockJREMethodAndConstructorUsingAnnotatedMockClass() throws Exception {
        new MockLoginContext();

        new LoginContext("test", (CallbackHandler) null).login();
    }

    /**
     * The Class MockLoginContext.
     */
    public static class MockLoginContext extends MockUp<LoginContext> {
        /**
         * Instantiates a new mock login context.
         */
        public MockLoginContext() {
        }

        /**
         * Init.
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
     * Mock jre method and constructor with mock up class.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockJREMethodAndConstructorWithMockUpClass() throws Exception {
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
     * Mock jre class with stubs.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void mockJREClassWithStubs() throws Exception {
        new MockLoginContextWithStubs();

        LoginContext context = new LoginContext("");
        context.login();
        context.logout();
    }

    /**
     * The Class MockLoginContextWithStubs.
     */
    static final class MockLoginContextWithStubs extends MockUp<LoginContext> {
        /**
         * Instantiates a new mock login context with stubs.
         */
        MockLoginContextWithStubs() {
        }

        /**
         * Init.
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
     * Proceed into real implementations of mocked methods.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    public void proceedIntoRealImplementationsOfMockedMethods() throws Exception {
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

        // Set up mocks:
        ProceedingMockLoginContext mockInstance = new ProceedingMockLoginContext();

        // Exercise the code under test:
        assertNull(loginContext.getSubject());
        loginContext.login();
        assertNotNull(loginContext.getSubject());
        assertTrue(mockInstance.loggedIn);

        mockInstance.ignoreLogout = true;
        loginContext.logout();
        assertTrue(mockInstance.loggedIn);

        mockInstance.ignoreLogout = false;
        loginContext.logout();
        assertFalse(mockInstance.loggedIn);
    }

    /**
     * The Class ProceedingMockLoginContext.
     */
    static final class ProceedingMockLoginContext extends MockUp<LoginContext> {
        /** The ignore logout. */
        boolean ignoreLogout;
        /** The logged in. */
        boolean loggedIn;

        /**
         * Instantiates a new proceeding mock login context.
         */
        ProceedingMockLoginContext() {
        }

        /**
         * Login.
         *
         * @param inv
         *            the inv
         *
         * @throws LoginException
         *             the login exception
         */
        @Mock
        void login(Invocation inv) throws LoginException {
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
         *
         * @throws LoginException
         *             the login exception
         */
        @Mock
        void logout(Invocation inv) throws LoginException {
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
