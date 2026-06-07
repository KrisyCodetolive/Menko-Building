package com.menko.building.domain.port.in;

public interface ForgotPasswordUseCase {

    // Retourne void intentionnellement : ne pas révéler si l'email existe en base (sécurité)
    void requestPasswordReset(String email);
}
