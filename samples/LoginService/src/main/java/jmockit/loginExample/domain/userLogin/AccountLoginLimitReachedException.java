/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package jmockit.loginExample.domain.userLogin;

/**
 * The Class AccountLoginLimitReachedException.
 */
public final class AccountLoginLimitReachedException extends Exception {

    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /**
     * Instantiates a new account login limit reached exception.
     */
    public AccountLoginLimitReachedException() {
        // Do not allow 'public' instantiation.
    }
}
