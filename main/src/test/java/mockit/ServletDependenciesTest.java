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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpSession;

import org.junit.jupiter.api.Test;

/**
 * The Class ServletDependenciesTest.
 */
final class ServletDependenciesTest {
    /**
     * The Class WebApplication.
     */
    static final class WebApplication {
        /** The context. */
        ServletContext context;
        /** The session. */
        HttpSession session;
        /** The jakarta context. */
        jakarta.servlet.ServletContext jakartaContext;

        /**
         * Instantiates a new web application.
         */
        WebApplication() {
        }
    }

    /** The application. */
    @Tested(fullyInitialized = true)
    WebApplication application;

    /**
     * Instantiates a new servlet dependencies test.
     */
    ServletDependenciesTest() {
    }

    /**
     * Session and application attributes have independent lifetimes.
     */
    @Test
    void sessionAndApplicationAttributesHaveIndependentLifetimes() {
        HttpSession session = application.session;
        ServletContext context = application.context;
        assertSame(context, session.getServletContext());
        assertFalse(session.getId().isEmpty());
        assertFalse(session.isNew());
        assertEquals(session.getCreationTime(), session.getLastAccessedTime());
        session.setMaxInactiveInterval(60);
        assertEquals(60, session.getMaxInactiveInterval());

        String key = "scope";
        context.setAttribute(key, "application");
        try {
            session.setAttribute(key, "session");
            assertEquals(key, session.getAttributeNames().nextElement());
            assertEquals("session", session.getAttribute(key));
            session.removeAttribute(key);
            assertNull(session.getAttribute(key));
            session.invalidate();
            assertThrows(IllegalStateException.class, () -> session.getAttribute(key));
            assertThrows(IllegalStateException.class, session::invalidate);
            assertEquals("application", context.getAttribute(key));
            assertTrue(java.util.Collections.list(context.getAttributeNames()).contains(key));
        } finally {
            context.removeAttribute(key);
        }
        assertNull(context.getAttribute(key));
    }

    /**
     * Context exposes classpath resources and initialization parameters.
     *
     * @throws IOException
     *             the io exception
     */
    @Test
    void contextExposesClasspathResourcesAndInitializationParameters() throws IOException {
        ServletContext context = application.context;
        assertEquals("", context.getContextPath());
        assertEquals(context.getMajorVersion(), context.getEffectiveMajorVersion());
        assertEquals(context.getMinorVersion(), context.getEffectiveMinorVersion());
        assertTrue(context.getServerInfo().contains("JMockit"));
        assertTrue(context.setInitParameter("servletTest", "enabled"));
        assertFalse(context.setInitParameter("servletTest", "enabled"));
        assertEquals("enabled", context.getInitParameter("servletTest"));
        assertTrue(java.util.Collections.list(context.getInitParameterNames()).contains("servletTest"));
        String resource = "mockit/Tested.class";
        assertEquals(context.getClassLoader().getResource(resource), context.getResource("/" + resource));
        try (InputStream input = context.getResourceAsStream("/" + resource)) {
            assertNotNull(input);
            assertEquals(0xCA, input.read());
        }
    }

    /**
     * Neither context provides container dispatch or dynamic registrations.
     */
    @Test
    void neitherContextProvidesContainerDispatchOrDynamicRegistrations() {
        ServletContext legacy = application.context;
        jakarta.servlet.ServletContext jakarta = application.jakartaContext;
        assertNull(legacy.getContext("/other"));
        assertNull(jakarta.getContext("/other"));
        assertNull(legacy.getRequestDispatcher("/orders"));
        assertNull(jakarta.getRequestDispatcher("/orders"));
        assertNull(legacy.getNamedDispatcher("orders"));
        assertNull(jakarta.getNamedDispatcher("orders"));
        assertNull(legacy.getServletRegistration("orders"));
        assertNull(jakarta.getServletRegistration("orders"));
        assertNull(legacy.getFilterRegistration("auth"));
        assertNull(jakarta.getFilterRegistration("auth"));
        assertNull(legacy.getRealPath("/"));
        assertNull(jakarta.getRealPath("/"));
        assertNull(legacy.getResourcePaths("/"));
        assertNull(jakarta.getResourcePaths("/"));
        assertNull(legacy.getMimeType("index.html"));
        assertNull(jakarta.getMimeType("index.html"));
        assertNull(legacy.getSessionCookieConfig());
        assertNull(jakarta.getSessionCookieConfig());
        assertNull(legacy.getDefaultSessionTrackingModes());
        assertNull(jakarta.getDefaultSessionTrackingModes());
        assertNull(legacy.getEffectiveSessionTrackingModes());
        assertNull(jakarta.getEffectiveSessionTrackingModes());
    }

    /**
     * Dynamic registration does not create a container.
     */
    @Test
    void dynamicRegistrationDoesNotCreateAContainer() {
        ServletContext legacy = application.context;
        jakarta.servlet.ServletContext modern = application.jakartaContext;
        assertNull(legacy.addServlet("orders", "example.Orders"));
        assertNull(modern.addServlet("orders", "example.Orders"));
        assertNull(legacy.addServlet("orders", javax.servlet.http.HttpServlet.class));
        assertNull(modern.addServlet("orders", jakarta.servlet.http.HttpServlet.class));
        assertNull(legacy.addFilter("auth", "example.Auth"));
        assertNull(modern.addFilter("auth", "example.Auth"));
        assertNull(legacy.addFilter("auth", javax.servlet.Filter.class));
        assertNull(modern.addFilter("auth", jakarta.servlet.Filter.class));
        assertNull(legacy.addJspFile("view", "/view.jsp"));
        assertNull(modern.addJspFile("view", "/view.jsp"));
        assertNull(legacy.getServletRegistrations());
        assertNull(modern.getServletRegistrations());
        assertNull(legacy.getFilterRegistrations());
        assertNull(modern.getFilterRegistrations());
        assertNull(legacy.getJspConfigDescriptor());
        assertNull(modern.getJspConfigDescriptor());
    }

    /**
     * Container defaults are unaffected by configuration requests.
     */
    @Test
    void containerDefaultsAreUnaffectedByConfigurationRequests() {
        ServletContext legacy = application.context;
        jakarta.servlet.ServletContext modern = application.jakartaContext;
        legacy.setSessionTimeout(30);
        modern.setSessionTimeout(30);
        assertEquals(0, legacy.getSessionTimeout());
        assertEquals(0, modern.getSessionTimeout());
        legacy.setRequestCharacterEncoding("UTF-8");
        modern.setRequestCharacterEncoding("UTF-8");
        legacy.setResponseCharacterEncoding("UTF-8");
        modern.setResponseCharacterEncoding("UTF-8");
        assertNull(legacy.getRequestCharacterEncoding());
        assertNull(modern.getRequestCharacterEncoding());
        assertNull(legacy.getResponseCharacterEncoding());
        assertNull(modern.getResponseCharacterEncoding());
        assertNull(legacy.getVirtualServerName());
        assertNull(modern.getVirtualServerName());
        assertNull(legacy.getServletContextName());
        assertNull(modern.getServletContextName());
    }
}
