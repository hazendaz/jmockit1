/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package otherTests.multicast;

/**
 * The Class Client.
 */
public final class Client {
    /** The address. */
    private final String address;

    /**
     * Instantiates a new client.
     *
     * @param address
     *            the address
     */
    public Client(String address) {
        this.address = address;
    }

    /**
     * Gets the address.
     *
     * @return the address
     */
    public String getAddress() {
        return address;
    }
}
