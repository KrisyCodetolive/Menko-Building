package com.menko.building.domain.port.in;

public interface LoginUseCase {

    record Command(
            String email,
            String password,
            String ipAddress,
            String userAgent
    ) {}

    record Result(
            String accessToken,
            String refreshToken,
            long   expiresInSeconds,
            UserInfo user
    ) {}

    record UserInfo(
            Long   id,
            String email,
            String firstName,
            String lastName,
            String role
    ) {}

    Result login(Command command);
}
