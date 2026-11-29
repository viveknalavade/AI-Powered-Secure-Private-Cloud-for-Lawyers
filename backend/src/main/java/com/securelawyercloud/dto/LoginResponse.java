package com.securelawyercloud.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn,
                            AccountResponse account) {
    @Override public String toString() { return "LoginResponse[REDACTED]"; }
}
