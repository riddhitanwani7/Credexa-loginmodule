package com.example.loginmod_credexa.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data Transfer Objects for Authentication endpoints
 */
public class AuthDto {

    /**
     * User registration request
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RegisterRequest {
        
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, and hyphens")
        private String username;

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 100, message = "Email must not exceed 100 characters")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$", 
                message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character")
        private String password;

        @NotBlank(message = "Confirm password is required")
        private String confirmPassword;

        @NotBlank(message = "First name is required")
        @Size(min = 1, max = 50, message = "First name must be between 1 and 50 characters")
        @Pattern(regexp = "^[a-zA-Z\\s]+$", message = "First name can only contain letters and spaces")
        private String firstName;

        @NotBlank(message = "Last name is required")
        @Size(min = 1, max = 50, message = "Last name must be between 1 and 50 characters")
        @Pattern(regexp = "^[a-zA-Z\\s]+$", message = "Last name can only contain letters and spaces")
        private String lastName;

        private String preferredCurrency = "INR";
        private String preferredLocale = "en_IN";

        // Constructors
        public RegisterRequest() {}

        // Getters and Setters
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }

        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }

        public String getPreferredCurrency() { return preferredCurrency; }
        public void setPreferredCurrency(String preferredCurrency) { this.preferredCurrency = preferredCurrency; }

        public String getPreferredLocale() { return preferredLocale; }
        public void setPreferredLocale(String preferredLocale) { this.preferredLocale = preferredLocale; }
    }

    /**
     * User login request
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LoginRequest {
        
        @NotBlank(message = "Username or email is required")
        private String identifier; // Can be username or email

        @NotBlank(message = "Password is required")
        private String password;

        private boolean rememberMe = false;

        // Constructors
        public LoginRequest() {}

        public LoginRequest(String identifier, String password) {
            this.identifier = identifier;
            this.password = password;
        }

        // Getters and Setters
        public String getIdentifier() { return identifier; }
        public void setIdentifier(String identifier) { this.identifier = identifier; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        public boolean isRememberMe() { return rememberMe; }
        public void setRememberMe(boolean rememberMe) { this.rememberMe = rememberMe; }
    }

    /**
     * Authentication response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AuthResponse {
        
        private String accessToken;
        private String refreshToken;
        private String tokenType = "Bearer";
        private long expiresIn;
        private UserInfo user;
        private String message;
        private boolean success;

        // Constructors
        public AuthResponse() {}

        public AuthResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public AuthResponse(String accessToken, String refreshToken, long expiresIn, UserInfo user) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.expiresIn = expiresIn;
            this.user = user;
            this.success = true;
            this.message = "Authentication successful";
        }

        // Getters and Setters
        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

        public String getRefreshToken() { return refreshToken; }
        public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

        public String getTokenType() { return tokenType; }
        public void setTokenType(String tokenType) { this.tokenType = tokenType; }

        public long getExpiresIn() { return expiresIn; }
        public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

        public UserInfo getUser() { return user; }
        public void setUser(UserInfo user) { this.user = user; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
    }

    /**
     * User information for responses
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserInfo {
        
        private Long id;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String fullName;
        private String role;
        private String accountStatus;
        private LocalDateTime lastLoginDate;
        private CurrencyInfo currencyPreference;

        // Constructors
        public UserInfo() {}

        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }

        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getAccountStatus() { return accountStatus; }
        public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

        public LocalDateTime getLastLoginDate() { return lastLoginDate; }
        public void setLastLoginDate(LocalDateTime lastLoginDate) { this.lastLoginDate = lastLoginDate; }

        public CurrencyInfo getCurrencyPreference() { return currencyPreference; }
        public void setCurrencyPreference(CurrencyInfo currencyPreference) { this.currencyPreference = currencyPreference; }
    }

    /**
     * Currency information for responses
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CurrencyInfo {
        
        private String code;
        private String symbol;
        private int decimalPlaces;
        private String locale;
        private String dateFormat;
        private String timeFormat;

        // Constructors
        public CurrencyInfo() {}

        public CurrencyInfo(String code, String symbol, int decimalPlaces, String locale) {
            this.code = code;
            this.symbol = symbol;
            this.decimalPlaces = decimalPlaces;
            this.locale = locale;
        }

        // Getters and Setters
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getSymbol() { return symbol; }
        public void setSymbol(String symbol) { this.symbol = symbol; }

        public int getDecimalPlaces() { return decimalPlaces; }
        public void setDecimalPlaces(int decimalPlaces) { this.decimalPlaces = decimalPlaces; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }

        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

        public String getTimeFormat() { return timeFormat; }
        public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }
    }

    /**
     * Authorization check response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AuthorizeResponse {
        
        private boolean authorized;
        private UserInfo user;
        private List<String> permissions;
        private String message;
        private SessionInfo session;

        // Constructors
        public AuthorizeResponse() {}

        public AuthorizeResponse(boolean authorized, String message) {
            this.authorized = authorized;
            this.message = message;
        }

        // Getters and Setters
        public boolean isAuthorized() { return authorized; }
        public void setAuthorized(boolean authorized) { this.authorized = authorized; }

        public UserInfo getUser() { return user; }
        public void setUser(UserInfo user) { this.user = user; }

        public List<String> getPermissions() { return permissions; }
        public void setPermissions(List<String> permissions) { this.permissions = permissions; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public SessionInfo getSession() { return session; }
        public void setSession(SessionInfo session) { this.session = session; }
    }

    /**
     * Session information for responses
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SessionInfo {
        
        private String sessionId;
        private LocalDateTime lastActivity;
        private LocalDateTime expiryTime;
        private long timeoutWarningAt; // milliseconds until warning
        private long expiresIn; // milliseconds until expiry
        private boolean warningRequired;

        // Constructors
        public SessionInfo() {}

        // Getters and Setters
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }

        public LocalDateTime getLastActivity() { return lastActivity; }
        public void setLastActivity(LocalDateTime lastActivity) { this.lastActivity = lastActivity; }

        public LocalDateTime getExpiryTime() { return expiryTime; }
        public void setExpiryTime(LocalDateTime expiryTime) { this.expiryTime = expiryTime; }

        public long getTimeoutWarningAt() { return timeoutWarningAt; }
        public void setTimeoutWarningAt(long timeoutWarningAt) { this.timeoutWarningAt = timeoutWarningAt; }

        public long getExpiresIn() { return expiresIn; }
        public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

        public boolean isWarningRequired() { return warningRequired; }
        public void setWarningRequired(boolean warningRequired) { this.warningRequired = warningRequired; }
    }

    /**
     * Logout response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LogoutResponse {
        
        private boolean success;
        private String message;
        private LocalDateTime logoutTime;

        // Constructors
        public LogoutResponse() {}

        public LogoutResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
            this.logoutTime = LocalDateTime.now();
        }

        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public LocalDateTime getLogoutTime() { return logoutTime; }
        public void setLogoutTime(LocalDateTime logoutTime) { this.logoutTime = logoutTime; }
    }
}