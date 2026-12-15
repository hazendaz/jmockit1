/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package jmockit.loginExample.domain.userLogin;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import org.checkerframework.checker.index.qual.NonNegative;

import jmockit.loginExample.domain.userAccount.UserAccount;

/**
 * The Class LoginService.
 */
public final class LoginService {
    /** The max login attempts. */
    private static final int MAX_LOGIN_ATTEMPTS = 3;

    /** The login attempts remaining. */
    @NonNegative
    private int loginAttemptsRemaining = MAX_LOGIN_ATTEMPTS;
    /** The previous account id. */
    @Nullable
    private String previousAccountId;
    /** The account. */
    @Nullable
    private UserAccount account;

    /**
     * Instantiates a new login service.
     */
    public LoginService() {
    }

    /**
     * Login.
     *
     * @param accountId
     *            the account id
     * @param password
     *            the password
     *
     * @throws UserAccountNotFoundException
     *             the user account not found exception
     * @throws UserAccountRevokedException
     *             the user account revoked exception
     * @throws AccountLoginLimitReachedException
     *             the account login limit reached exception
     */
    public void login(@NonNull String accountId, @NonNull String password)
            throws UserAccountNotFoundException, UserAccountRevokedException, AccountLoginLimitReachedException {
        account = UserAccount.find(accountId);

        if (account == null) {
            throw new UserAccountNotFoundException();
        }

        if (account.passwordMatches(password)) {
            registerNewLogin();
        } else {
            handleFailedLoginAttempt(accountId);
        }
    }

    /**
     * Register new login.
     *
     * @throws AccountLoginLimitReachedException
     *             the account login limit reached exception
     * @throws UserAccountRevokedException
     *             the user account revoked exception
     */
    private void registerNewLogin() throws AccountLoginLimitReachedException, UserAccountRevokedException {
        // noinspection ConstantConditions
        if (account.isLoggedIn()) {
            throw new AccountLoginLimitReachedException();
        }

        if (account.isRevoked()) {
            throw new UserAccountRevokedException();
        }

        account.setLoggedIn(true);
        loginAttemptsRemaining = MAX_LOGIN_ATTEMPTS;
    }

    /**
     * Handle failed login attempt.
     *
     * @param accountId
     *            the account id
     */
    private void handleFailedLoginAttempt(@NonNull String accountId) {
        if (previousAccountId == null) {
            loginAttemptsRemaining--;
            previousAccountId = accountId;
        } else if (accountId.equals(previousAccountId)) {
            loginAttemptsRemaining--;

            if (loginAttemptsRemaining == 0) {
                // noinspection ConstantConditions
                account.setRevoked(true);
                loginAttemptsRemaining = MAX_LOGIN_ATTEMPTS;
            }
        } else {
            loginAttemptsRemaining = MAX_LOGIN_ATTEMPTS;
            previousAccountId = accountId;
        }
    }
}
