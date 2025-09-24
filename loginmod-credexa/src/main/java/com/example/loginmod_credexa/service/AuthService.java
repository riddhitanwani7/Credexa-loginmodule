package com.example.loginmod_credexa.service;

import com.example.loginmod_credexa.dto.AuthDto;
import com.example.loginmod_credexa.model.CurrencyPreference;
import com.example.loginmod_credexa.model.User;
import com.example.loginmod_credexa.model.UserSession;
import com.example.loginmod_credexa.repository.CurrencyPreferenceRepository;
import com.example.loginmod_credexa.repository.UserRepository;
import com.example.loginmod_credexa.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Authentication Service
 * Handles user registration, login, logout, and authentication operations
 */
@Service
@Transactional
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CurrencyPreferenceRepository currencyPreferenceRepository;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${security.password.min-length:8}")
    private int minPasswordLength;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    private static final int MAX_FAILED_ATTEMPTS = 5;

    /**
     * Register a new user
     */
    public AuthDto.AuthResponse registerUser(AuthDto.RegisterRequest request) {
        try {
            logger.info("Processing registration request for user: {}", request.getUsername());

            // Validate registration request
            validateRegistrationRequest(request);

            // Check if user already exists
            if (userRepository.existsByUsernameIgnoreCase(request.getUsername())) {
                return new AuthDto.AuthResponse(false, "Username already exists");
            }

            if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
                return new AuthDto.AuthResponse(false, "Email address already registered");
            }

            // Create new user
            User user = new User();
            user.setUsername(request.getUsername().trim().toLowerCase());
            user.setEmail(request.getEmail().trim().toLowerCase());
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user.setFirstName(request.getFirstName().trim());
            user.setLastName(request.getLastName().trim());
            user.setRole(User.Role.USER);
            user.setAccountStatus(User.AccountStatus.ACTIVE);
            user.setPasswordChangedDate(LocalDateTime.now());
            user.setCreatedBy("SYSTEM");

            // Save user
            user = userRepository.save(user);
            logger.info("User registered successfully with ID: {}", user.getId());

            // Create default currency preference
            createDefaultCurrencyPreference(user, request.getPreferredCurrency(), request.getPreferredLocale());

            // Generate tokens and create session
            String sessionId = UUID.randomUUID().toString();
            String accessToken = jwtUtil.generateAccessToken(user, sessionId);
            String refreshToken = jwtUtil.generateRefreshToken(user, sessionId);

            // Create session
            HttpServletRequest httpRequest = getCurrentHttpRequest();
            UserSession session = sessionService.createSession(user, sessionId, accessToken, httpRequest);

            // Create user info response
            AuthDto.UserInfo userInfo = mapUserToUserInfo(user);

            AuthDto.AuthResponse response = new AuthDto.AuthResponse(
                accessToken, refreshToken, jwtExpiration / 1000, userInfo);
            response.setMessage("User registered and logged in successfully");

            return response;

        } catch (Exception e) {
            logger.error("Registration failed for user: {}", request.getUsername(), e);
            return new AuthDto.AuthResponse(false, "Registration failed: " + e.getMessage());
        }
    }

    /**
     * Authenticate user login
     */
    public AuthDto.AuthResponse loginUser(AuthDto.LoginRequest request) {
        try {
            logger.info("Processing login request for identifier: {}", request.getIdentifier());

            // Find user by username or email
            User user = userRepository.findByUsernameOrEmailIgnoreCase(request.getIdentifier())
                    .orElse(null);

            if (user == null) {
                logger.warn("Login attempt with non-existent identifier: {}", request.getIdentifier());
                return new AuthDto.AuthResponse(false, "Invalid username/email or password");
            }

            // Check account status
            if (!user.isAccountActive()) {
                logger.warn("Login attempt for inactive account: {}", user.getUsername());
                return new AuthDto.AuthResponse(false, "Account is inactive. Please contact support.");
            }

            if (user.isAccountLocked()) {
                logger.warn("Login attempt for locked account: {}", user.getUsername());
                return new AuthDto.AuthResponse(false, "Account is locked due to multiple failed login attempts. Please contact support.");
            }

            // Check failed attempts
            if (user.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
                lockUserAccount(user);
                return new AuthDto.AuthResponse(false, "Account locked due to excessive failed login attempts");
            }

            try {
                // Authenticate using Spring Security
                Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getIdentifier(), request.getPassword())
                );

                // Authentication successful - reset failed attempts
                resetFailedLoginAttempts(user);
                updateLastLoginDate(user);

                // Generate tokens and create session
                String sessionId = UUID.randomUUID().toString();
                String accessToken = jwtUtil.generateAccessToken(user, sessionId);
                String refreshToken = jwtUtil.generateRefreshToken(user, sessionId);

                // Create session with extended expiry for "remember me"
                HttpServletRequest httpRequest = getCurrentHttpRequest();
                UserSession session = sessionService.createSession(user, sessionId, accessToken, httpRequest, request.isRememberMe());

                // Create user info response
                AuthDto.UserInfo userInfo = mapUserToUserInfo(user);

                AuthDto.AuthResponse response = new AuthDto.AuthResponse(
                    accessToken, refreshToken, jwtExpiration / 1000, userInfo);
                response.setMessage("Login successful");

                logger.info("Login successful for user: {}", user.getUsername());
                return response;

            } catch (BadCredentialsException e) {
                // Authentication failed - increment failed attempts
                incrementFailedLoginAttempts(user);
                logger.warn("Failed login attempt for user: {} - Invalid credentials", user.getUsername());
                return new AuthDto.AuthResponse(false, "Invalid username/email or password");

            } catch (LockedException e) {
                logger.warn("Login attempt for locked account: {}", user.getUsername());
                return new AuthDto.AuthResponse(false, "Account is locked. Please contact support.");

            } catch (DisabledException e) {
                logger.warn("Login attempt for disabled account: {}", user.getUsername());
                return new AuthDto.AuthResponse(false, "Account is disabled. Please contact support.");
            }

        } catch (AuthenticationException e) {
            logger.error("Authentication error for identifier: {}", request.getIdentifier(), e);
            return new AuthDto.AuthResponse(false, "Authentication failed");

        } catch (Exception e) {
            logger.error("Login error for identifier: {}", request.getIdentifier(), e);
            return new AuthDto.AuthResponse(false, "Login failed due to system error");
        }
    }

    /**
     * Logout user
     */
    public AuthDto.LogoutResponse logoutUser(String sessionToken) {
        try {
            if (!StringUtils.hasText(sessionToken)) {
                return new AuthDto.LogoutResponse(false, "Invalid session token");
            }

            // Deactivate session
            boolean success = sessionService.deactivateSession(sessionToken);
            
            if (success) {
                logger.info("User logged out successfully with session token");
                return new AuthDto.LogoutResponse(true, "Logged out successfully");
            } else {
                return new AuthDto.LogoutResponse(false, "Invalid or expired session");
            }

        } catch (Exception e) {
            logger.error("Logout error", e);
            return new AuthDto.LogoutResponse(false, "Logout failed due to system error");
        }
    }

    /**
     * Validate user session and authorization
     */
    @Transactional(readOnly = true)
    public AuthDto.AuthorizeResponse authorizeUser(String sessionToken) {
        try {
            if (!StringUtils.hasText(sessionToken)) {
                return new AuthDto.AuthorizeResponse(false, "Session token is required");
            }

            // Extract  and session ID from token
            if (!jwtUtil.isTokenValid(sessionToken)) {
                return new AuthDto.AuthorizeResponse(false, "Invalid or expired token");
            }

            String username = jwtUtil.getUsernameFromToken(sessionToken);
            String sessionId = jwtUtil.getSessionIdFromToken(sessionToken);

            // Check if session is active
            if (!sessionService.isSessionActive(sessionId)) {
                return new AuthDto.AuthorizeResponse(false, "Session is not active or expired");
            }

            // Find user
            User user = userRepository.findByUsernameOrEmailIgnoreCase(username)
                    .orElse(null);

            if (user == null || !user.isAccountActive()) {
                return new AuthDto.AuthorizeResponse(false, "User not found or account inactive");
            }

            // Update session activity
            sessionService.updateSessionActivity(sessionId);

            // Create response
            AuthDto.AuthorizeResponse response = new AuthDto.AuthorizeResponse(true, "Authorization successful");
            response.setUser(mapUserToUserInfo(user));
            
            // Add session info
            AuthDto.SessionInfo sessionInfo = sessionService.getSessionInfo(sessionId);
            response.setSession(sessionInfo);

            return response;

        } catch (Exception e) {
            logger.error("Authorization error", e);
            return new AuthDto.AuthorizeResponse(false, "Authorization failed due to system error");
        }
    }

    /**
     * Validate registration request
     */
    private void validateRegistrationRequest(AuthDto.RegisterRequest request) {
        if (!StringUtils.hasText(request.getUsername())) {
            throw new IllegalArgumentException("Username is required");
        }
        if (!StringUtils.hasText(request.getEmail())) {
            throw new IllegalArgumentException("Email is required");
        }
        if (!StringUtils.hasText(request.getPassword())) {
            throw new IllegalArgumentException("Password is required");
        }
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (request.getPassword().length() < minPasswordLength) {
            throw new IllegalArgumentException("Password must be at least " + minPasswordLength + " characters long");
        }
        if (!StringUtils.hasText(request.getFirstName())) {
            throw new IllegalArgumentException("First name is required");
        }
        if (!StringUtils.hasText(request.getLastName())) {
            throw new IllegalArgumentException("Last name is required");
        }
    }

    /**
     * Create default currency preference for new user
     */
    private void createDefaultCurrencyPreference(User user, String preferredCurrency, String preferredLocale) {
        try {
            CurrencyPreference preference = new CurrencyPreference();
            preference.setUser(user);
            preference.setCurrencyCode(preferredCurrency != null ? preferredCurrency.toUpperCase() : "INR");
            preference.setLocale(preferredLocale != null ? preferredLocale : "en_IN");
            preference.setIsPrimary(true);
            preference.setDateFormat("dd/MM/yyyy");
            preference.setTimeFormat("24h");

            currencyPreferenceRepository.save(preference);
            logger.debug("Created default currency preference for user: {}", user.getUsername());

        } catch (Exception e) {
            logger.warn("Failed to create default currency preference for user: {}", user.getUsername(), e);
        }
    }

    /**
     * Map User entity to UserInfo DTO
     */
    private AuthDto.UserInfo mapUserToUserInfo(User user) {
        AuthDto.UserInfo userInfo = new AuthDto.UserInfo();
        userInfo.setId(user.getId());
        userInfo.setUsername(user.getUsername());
        userInfo.setEmail(user.getEmail());
        userInfo.setFirstName(user.getFirstName());
        userInfo.setLastName(user.getLastName());
        userInfo.setFullName(user.getFullName());
        userInfo.setRole(user.getRole().name());
        userInfo.setAccountStatus(user.getAccountStatus().name());
        userInfo.setLastLoginDate(user.getLastLoginDate());

        // Add currency preference if available
        try {
            CurrencyPreference primaryCurrency = currencyPreferenceRepository.findPrimaryByUserId(user.getId())
                    .orElse(null);
            if (primaryCurrency != null) {
                AuthDto.CurrencyInfo currencyInfo = new AuthDto.CurrencyInfo();
                currencyInfo.setCode(primaryCurrency.getCurrencyCode());
                currencyInfo.setSymbol(primaryCurrency.getCurrencySymbol());
                currencyInfo.setDecimalPlaces(primaryCurrency.getDecimalPlaces());
                currencyInfo.setLocale(primaryCurrency.getLocale());
                currencyInfo.setDateFormat(primaryCurrency.getDateFormat());
                currencyInfo.setTimeFormat(primaryCurrency.getTimeFormat());
                userInfo.setCurrencyPreference(currencyInfo);
            }
        } catch (Exception e) {
            logger.debug("Could not load currency preference for user: {}", user.getUsername());
        }

        return userInfo;
    }

    /**
     * Increment failed login attempts
     */
    private void incrementFailedLoginAttempts(User user) {
        try {
            user.incrementFailedLoginAttempts();
            userRepository.updateFailedLoginAttempts(user.getId(), 
                user.getFailedLoginAttempts(), LocalDateTime.now());
            
            logger.debug("Incremented failed login attempts for user: {} to {}", 
                user.getUsername(), user.getFailedLoginAttempts());

            // Lock account if max attempts reached
            if (user.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
                lockUserAccount(user);
            }

        } catch (Exception e) {
            logger.error("Failed to increment failed login attempts for user: {}", user.getUsername(), e);
        }
    }

    /**
     * Reset failed login attempts
     */
    private void resetFailedLoginAttempts(User user) {
        try {
            userRepository.updateFailedLoginAttempts(user.getId(), 0, LocalDateTime.now());
            user.resetFailedLoginAttempts();
            logger.debug("Reset failed login attempts for user: {}", user.getUsername());

        } catch (Exception e) {
            logger.error("Failed to reset failed login attempts for user: {}", user.getUsername(), e);
        }
    }

    /**
     * Lock user account
     */
    private void lockUserAccount(User user) {
        try {
            userRepository.lockUserAccount(user.getId(), LocalDateTime.now());
            user.setAccountStatus(User.AccountStatus.LOCKED);
            logger.warn("Locked account for user: {} due to excessive failed login attempts", user.getUsername());

            // Deactivate all user sessions
            sessionService.deactivateAllUserSessions(user.getId());

        } catch (Exception e) {
            logger.error("Failed to lock user account: {}", user.getUsername(), e);
        }
    }

    /**
     * Update last login date
     */
    private void updateLastLoginDate(User user) {
        try {
            LocalDateTime now = LocalDateTime.now();
            userRepository.updateLastLoginDate(user.getId(), now, now);
            user.setLastLoginDate(now);
            logger.debug("Updated last login date for user: {}", user.getUsername());

        } catch (Exception e) {
            logger.error("Failed to update last login date for user: {}", user.getUsername(), e);
        }
    }

    /**
     * Get current HTTP request
     */
    private HttpServletRequest getCurrentHttpRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
            return attributes.getRequest();
        } catch (Exception e) {
            logger.debug("Could not get current HTTP request", e);
            return null;
        }
    }

    /**
     * Refresh access token using refresh token
     */
    public AuthDto.AuthResponse refreshAccessToken(String refreshToken) {
        try {
            if (!StringUtils.hasText(refreshToken)) {
                return new AuthDto.AuthResponse(false, "Refresh token is required");
            }

            // Validate refresh token
            if (!jwtUtil.isTokenValid(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
                return new AuthDto.AuthResponse(false, "Invalid or expired refresh token");
            }

            String username = jwtUtil.getUsernameFromToken(refreshToken);
            String sessionId = jwtUtil.getSessionIdFromToken(refreshToken);

            // Check if session is still active
            if (!sessionService.isSessionActive(sessionId)) {
                return new AuthDto.AuthResponse(false, "Session is no longer active");
            }

            // Find user
            User user = userRepository.findByUsernameOrEmailIgnoreCase(username)
                    .orElse(null);

            if (user == null || !user.isAccountActive()) {
                return new AuthDto.AuthResponse(false, "User not found or account inactive");
            }

            // Generate new access token
            String newAccessToken = jwtUtil.generateAccessToken(user, sessionId);

            // Update session with new token
            sessionService.updateSessionToken(sessionId, newAccessToken);

            AuthDto.AuthResponse response = new AuthDto.AuthResponse();
            response.setSuccess(true);
            response.setMessage("Token refreshed successfully");
            response.setAccessToken(newAccessToken);
            response.setRefreshToken(refreshToken); // Keep the same refresh token
            response.setExpiresIn(jwtExpiration / 1000);

            logger.debug("Access token refreshed for user: {}", username);
            return response;

        } catch (Exception e) {
            logger.error("Token refresh error", e);
            return new AuthDto.AuthResponse(false, "Token refresh failed");
        }
    }

    /**
     * Change user password
     */
    public AuthDto.AuthResponse changePassword(String username, String currentPassword, String newPassword) {
        try {
            User user = userRepository.findByUsernameOrEmailIgnoreCase(username)
                    .orElse(null);

            if (user == null) {
                return new AuthDto.AuthResponse(false, "User not found");
            }

            // Verify current password
            if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
                return new AuthDto.AuthResponse(false, "Current password is incorrect");
            }

            // Validate new password
            if (newPassword.length() < minPasswordLength) {
                return new AuthDto.AuthResponse(false, "New password must be at least " + minPasswordLength + " characters long");
            }

            // Update password
            String newPasswordHash = passwordEncoder.encode(newPassword);
            LocalDateTime now = LocalDateTime.now();
            userRepository.updatePassword(user.getId(), newPasswordHash, now, now);

            logger.info("Password changed for user: {}", username);
            return new AuthDto.AuthResponse(true, "Password changed successfully");

        } catch (Exception e) {
            logger.error("Password change error for user: {}", username, e);
            return new AuthDto.AuthResponse(false, "Password change failed");
        }
    }
}