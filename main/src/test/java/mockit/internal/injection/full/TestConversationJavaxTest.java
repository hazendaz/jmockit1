/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.injection.full;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The Class TestConversationJavaxTest.
 */
final class TestConversationJavaxTest {

    /** The conversation. */
    private TestConversationJavax conversation;

    /**
     * Instantiates a new test conversation javax test.
     */
    TestConversationJavaxTest() {
    }

    /**
     * Set up.
     */
    @BeforeEach
    void setUp() {
        conversation = new TestConversationJavax();
    }

    /**
     * Initial state is transient.
     */
    @Test
    void initialStateIsTransient() {
        assertTrue(conversation.isTransient());
    }

    /**
     * Initial id is null.
     */
    @Test
    void initialIdIsNull() {
        assertNull(conversation.getId());
    }

    /**
     * Initial timeout is zero.
     */
    @Test
    void initialTimeoutIsZero() {
        assertEquals(0L, conversation.getTimeout());
    }

    /**
     * Begin makes conversation non transient.
     */
    @Test
    void beginMakesConversationNonTransient() {
        conversation.begin();
        // After begin, conversation is non-transient
        assertEquals(false, conversation.isTransient());
    }

    /**
     * Begin sets id to counter.
     */
    @Test
    void beginSetsIdToCounter() {
        conversation.begin();
        assertEquals("1", conversation.getId());
    }

    /**
     * Begin twice increases counter.
     */
    @Test
    void beginTwiceIncreasesCounter() {
        conversation.end();
        conversation.begin();
        conversation.end();
        conversation.begin();
        assertEquals("2", conversation.getId());
    }

    /**
     * Begin with id uses given id.
     */
    @Test
    void beginWithIdUsesGivenId() {
        conversation.begin("my-conversation-id");
        assertEquals("my-conversation-id", conversation.getId());
        assertEquals(false, conversation.isTransient());
    }

    /**
     * End makes conversation transient.
     */
    @Test
    void endMakesConversationTransient() {
        conversation.begin();
        conversation.end();
        assertTrue(conversation.isTransient());
    }

    /**
     * End clears id.
     */
    @Test
    void endClearsId() {
        conversation.begin("test-id");
        conversation.end();
        assertNull(conversation.getId());
    }

    /**
     * Set and get timeout.
     */
    @Test
    void setAndGetTimeout() {
        conversation.setTimeout(5000L);
        assertEquals(5000L, conversation.getTimeout());
    }

    /**
     * Set timeout to zero.
     */
    @Test
    void setTimeoutToZero() {
        conversation.setTimeout(1000L);
        conversation.setTimeout(0L);
        assertEquals(0L, conversation.getTimeout());
    }
}
