package com.menko.building.domain.port.in;

public interface RefreshTokenUseCase {

    record Command(
            String refreshToken,
            String ipAddress,
            String userAgent
    ) {}

    record Result(
            String accessToken,
            String refreshToken,
            long   expiresInSeconds
    ) {}

    Result refresh(Command command);
}
