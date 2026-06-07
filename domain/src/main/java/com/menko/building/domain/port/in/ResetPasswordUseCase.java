package com.menko.building.domain.port.in;

public interface ResetPasswordUseCase {

    record Command(String token, String newPassword) {}

    void resetPassword(Command command);
}
