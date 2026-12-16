package com.raviranjan.os.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 255)
    private String email;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 40, message = "Username must be 3-40 characters")
    @Pattern(regexp = "^[a-zA-Z0-9](?:[a-zA-Z0-9-]{1,38}[a-zA-Z0-9])$",
            message = "Use letters, digits and hyphens; must start and end with a letter or digit")
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 10, max = 128, message = "Password must be at least 10 characters")
    private String password;

    @Size(max = 150)
    private String displayName;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
}
