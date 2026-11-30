package com.contatodireto.eventflow.dto;

public record TokenResponse(String accessToken, String refreshToken, long expiresIn) {
}
