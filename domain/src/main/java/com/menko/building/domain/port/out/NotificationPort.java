package com.menko.building.domain.port.out;

public interface NotificationPort {

    void sendPasswordResetEmail(String toEmail, String resetToken, String fullName);
}
