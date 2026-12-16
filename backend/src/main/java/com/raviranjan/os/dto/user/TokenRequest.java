package com.raviranjan.os.dto.user;

import jakarta.validation.constraints.NotBlank;

/** Body for endpoints that take a single opaque token (verify e-mail, refresh, reset password). */
public class TokenRequest {

    @NotBlank(message = "Token is required")
    private String token;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
