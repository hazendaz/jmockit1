/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package jmockit.loginExample.domain.userAccount;

import org.jspecify.annotations.NonNull;

/**
 * The Class UserAccount.
 */
public final class UserAccount {
    /** The id. */
    private final String id;
    /** The password. */
    private String password;
    /** The logged in. */
    private boolean loggedIn;
    /** The revoked. */
    private boolean revoked;

    /**
     * Instantiates a new user account.
     *
     * @param id
     *            the id
     * @param password
     *            the password
     */
    public UserAccount(String id, String password) {
        this.id = id;
        this.password = password;
    }

    /**
     * Gets the id.
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the password.
     *
     * @param password
     *            the password
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Checks if is logged in.
     *
     * @return true, if successful
     */
    public boolean isLoggedIn() {
        return loggedIn;
    }

    /**
     * Sets the logged in.
     *
     * @param value
     *            the value
     */
    public void setLoggedIn(boolean value) {
        loggedIn = value;
    }

    /**
     * Checks if is revoked.
     *
     * @return true, if successful
     */
    public boolean isRevoked() {
        return revoked;
    }

    /**
     * Sets the revoked.
     *
     * @param value
     *            the value
     */
    public void setRevoked(boolean value) {
        revoked = value;
    }

    /**
     * Password matches.
     *
     * @param candidatePassword
     *            the candidate password
     *
     * @return true, if successful
     */
    public boolean passwordMatches(String candidatePassword) {
        return password.equals(candidatePassword);
    }

    /**
     * Find.
     *
     * @param accountId
     *            the account id
     *
     * @return the user account
     */
    @SuppressWarnings("DoNotCallSuggester")
    public static UserAccount find(@NonNull String accountId) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
