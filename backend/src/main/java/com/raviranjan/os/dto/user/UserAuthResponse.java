package com.raviranjan.os.dto.user;

public class UserAuthResponse {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType = "Bearer";
    private final long expiresInSeconds;
    private final UserSummary user;

    public UserAuthResponse(String accessToken, String refreshToken, long expiresInSeconds, UserSummary user) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresInSeconds = expiresInSeconds;
        this.user = user;
    }

    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public String getTokenType() { return tokenType; }
    public long getExpiresInSeconds() { return expiresInSeconds; }
    public UserSummary getUser() { return user; }
}
