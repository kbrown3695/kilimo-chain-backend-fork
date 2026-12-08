package com.kilimochain.api.service;

import com.kilimochain.api.exception.InvalidRequestException;
import lombok.AllArgsConstructor;
import lombok.Getter;

public interface RefreshTokenService {

    /**
     * Issue a new refresh token for the given user. Returns the plaintext token.
     */
    String issue(String email, String userType);

    /** Validate, rotate (revoke old, issue new), and return the result. */
    RotationResult rotate(String presentedToken) throws InvalidRequestException;

    /** Revoke a specific refresh token (used by /logout). */
    void revoke(String presentedToken);

    /** Revoke every refresh token for the user (logout-all, password change). */
    void revokeAllForUser(String email);

    @Getter
    @AllArgsConstructor
    class RotationResult {
        private final String email;
        private final String userType;
        private final String newRefreshToken;
    }
}