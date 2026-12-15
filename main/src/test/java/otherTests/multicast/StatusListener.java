/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.multicast;

/**
 * The Interface StatusListener.
 */
public interface StatusListener {
    /**
     * Message sent.
     *
     * @param toClient
     *            the to client
     */
    void messageSent(Client toClient);

    /**
     * Message displayed by client.
     *
     * @param client
     *            the client
     */
    void messageDisplayedByClient(Client client);

    /**
     * Message read by client.
     *
     * @param client
     *            the client
     */
    void messageReadByClient(Client client);
}
