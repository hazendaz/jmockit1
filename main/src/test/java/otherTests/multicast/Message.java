/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.multicast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * The Class Message.
 */
public final class Message {
    /** The client port. */
    private static final int CLIENT_PORT = 8000;

    /** The to. */
    private final Client[] to;
    /** The contents. */
    private final String contents;
    /** The listener. */
    private final StatusListener listener;

    /**
     * Instantiates a new message.
     *
     * @param to
     *            the to
     * @param contents
     *            the contents
     * @param listener
     *            the listener
     */
    public Message(Client[] to, String contents, StatusListener listener) {
        this.to = to;
        this.contents = contents;
        this.listener = listener;
    }

    /**
     * Sends the message contents to all clients, notifying the status listener about the corresponding events as they
     * occur.
     * <p>
     * Network communication with clients occurs asynchronously, without ever blocking the caller. Status notifications
     * are executed on the Swing EDT (Event Dispatching Thread), so that the UI can be safely updated.
     */
    public void dispatch() {
        for (Client client : to) {
            MessageDispatcher dispatcher = new MessageDispatcher(client);
            new Thread(dispatcher).start();
        }
    }

    /**
     * The Class MessageDispatcher.
     */
    private final class MessageDispatcher implements Runnable {
        /** The client. */
        private final Client client;

        /**
         * Instantiates a new message dispatcher.
         *
         * @param client
         *            the client
         */
        MessageDispatcher(Client client) {
            this.client = client;
        }

        @Override
        public void run() {
            try {
                communicateWithClient();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        /**
         * Communicate with client.
         *
         * @throws IOException
         *             the io exception
         */
        private void communicateWithClient() throws IOException {
            try (Socket connection = new Socket(client.getAddress(), CLIENT_PORT)) {
                sendMessage(connection.getOutputStream());
                readRequiredReceipts(connection.getInputStream());
            }
        }

        /**
         * Send message.
         *
         * @param output
         *            the output
         */
        private void sendMessage(OutputStream output) {
            new PrintWriter(output, true, StandardCharsets.UTF_8).println(contents);
            listener.messageSent(client);
        }

        /**
         * Read required receipts.
         *
         * @param input
         *            the input
         *
         * @throws IOException
         *             the io exception
         */
        private void readRequiredReceipts(InputStream input) throws IOException {
            BufferedReader in = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));

            // Wait for display receipt:
            in.readLine();
            listener.messageDisplayedByClient(client);

            // Wait for read receipt:
            in.readLine();
            listener.messageReadByClient(client);
        }
    }
}
