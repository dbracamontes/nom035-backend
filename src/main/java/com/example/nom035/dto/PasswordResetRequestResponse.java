package com.example.nom035.dto;

public class PasswordResetRequestResponse {
    private final String message;

    public PasswordResetRequestResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
