package com.menko.building.domain.port.out;

import com.menko.building.domain.model.User;

public interface TokenGeneratorPort {

    String generateAccessToken(User user);

    String generateRefreshToken();

    String generatePasswordResetToken();

    boolean isAccessTokenValid(String token);

    Long extractUserIdFromToken(String token);
}
