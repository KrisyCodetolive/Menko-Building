package com.menko.building.domain.port.in;

import com.menko.building.domain.valueobject.UserId;

public interface LogoutUseCase {

    void logout(String refreshToken, UserId userId, String ipAddress, String userAgent);
}
