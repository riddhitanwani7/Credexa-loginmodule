package com.example.loginmod_credexa.controller;

import com.example.loginmod_credexa.dto.AuthDto;
import com.example.loginmod_credexa.service.AuthService;
import com.example.loginmod_credexa.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Authentication Controller
 * Handles user registration, login, logout, and authorization endpoints
 */
@RestController
@RequestMapping
@CrossOrigin(origins = {"${security.allowed-origins}"})
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * User registration endpoint
     * POST /cdx-api/register
     */
    @PostMapping("/register")
    public ResponseEntity<AuthDto.AuthResponse> register(
            @Valid @RequestBody AuthDto.RegisterRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest) {
        
        try {
            logger.info("Registration attempt for username: {}", request.getUsername());

            // Check validation errors
            if (bindingResult.hasErrors()) {
                List<String> errors = bindingResult.getFieldErrors().stream()
                        .map(error -> error.getDefaultMessage())
                        .collect(Collectors.toList());
                
                AuthDto.AuthResponse response = new AuthDto.AuthResponse(false, 
                    "Validation failed: " + String.join(", ", errors));
                
                return ResponseEntity.badRequest().body(response);
            }

            // Process registration
            AuthDto.AuthResponse response = authService.registerUser(request);

            if (response.isSuccess()) {
                logger.info("User registration successful: {}", request.getUsername());
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            } else {
                logger.warn("User registration failed: {} - {}", request.getUsername(), response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            logger.error("Registration error for username: {}", request.getUsername(), e);
            
            AuthDto.AuthResponse errorResponse = new AuthDto.AuthResponse(false, 
                "Registration failed due to system error");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * User login endpoint
     * POST /cdx-api/login
     */
    @PostMapping("/login")
    public ResponseEntity<AuthDto.AuthResponse> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest) {
        
        try {
            logger.info("Login attempt for identifier: {}", request.getIdentifier());

            // Check validation errors
            if (bindingResult.hasErrors()) {
                List<String> errors = bindingResult.getFieldErrors().stream()
                        .map(error -> error.getDefaultMessage())
                        .collect(Collectors.toList());
                
                AuthDto.AuthResponse response = new AuthDto.AuthResponse(false, 
                    "Validation failed: " + String.join(", ", errors));
                
                return ResponseEntity.badRequest().body(response);
            }

            // Process login
            AuthDto.AuthResponse response = authService.loginUser(request);

            if (response.isSuccess()) {
                logger.info("User login successful: {}", request.getIdentifier());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("User login failed: {} - {}", request.getIdentifier(), response.getMessage());
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

        } catch (Exception e) {
            logger.error("Login error for identifier: {}", request.getIdentifier(), e);
            
            AuthDto.AuthResponse errorResponse = new AuthDto.AuthResponse(false, 
                "Login failed due to system error");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * User logout endpoint
     * POST /cdx-api/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<AuthDto.LogoutResponse> logout(HttpServletRequest request) {
        try {
            String token = extractTokenFromRequest(request);
            
            if (!StringUtils.hasText(token)) {
                AuthDto.LogoutResponse response = new AuthDto.LogoutResponse(false, 
                    "Authorization token is required");
                return ResponseEntity.badRequest().body(response);
            }

            // Extract session ID from token for logout
            String sessionId = jwtUtil.getSessionIdFromToken(token);
            
            AuthDto.LogoutResponse response = authService.logoutUser(sessionId);

            if (response.isSuccess()) {
                logger.info("User logout successful");
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            logger.error("Logout error", e);
            
            AuthDto.LogoutResponse errorResponse = new AuthDto.LogoutResponse(false, 
                "Logout failed due to system error");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Authorization check endpoint
     * GET /cdx-api/authorize
     */
    @GetMapping("/authorize")
    public ResponseEntity<AuthDto.AuthorizeResponse> authorize(HttpServletRequest request) {
        try {
            String token = extractTokenFromRequest(request);
            
            if (!StringUtils.hasText(token)) {
                AuthDto.AuthorizeResponse response = new AuthDto.AuthorizeResponse(false, 
                    "Authorization token is required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            AuthDto.AuthorizeResponse response = authService.authorizeUser(token);

            if (response.isAuthorized()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

        } catch (Exception e) {
            logger.error("Authorization error", e);
            
            AuthDto.AuthorizeResponse errorResponse = new AuthDto.AuthorizeResponse(false, 
                "Authorization failed due to system error");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Token refresh endpoint
     * POST /cdx-api/refresh-token
     */
    @PostMapping("/refresh-token")
    public ResponseEntity<AuthDto.AuthResponse> refreshToken(@RequestBody Map<String, String> request) {
        try {
            String refreshToken = request.get("refreshToken");
            
            if (!StringUtils.hasText(refreshToken)) {
                AuthDto.AuthResponse response = new AuthDto.AuthResponse(false, 
                    "Refresh token is required");
                return ResponseEntity.badRequest().body(response);
            }

            AuthDto.AuthResponse response = authService.refreshAccessToken(refreshToken);

            if (response.isSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

        } catch (Exception e) {
            logger.error("Token refresh error", e);
            
            AuthDto.AuthResponse errorResponse = new AuthDto.AuthResponse(false, 
                "Token refresh failed");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Change password endpoint
     * POST /cdx-api/change-password
     */
    @PostMapping("/change-password")
    public ResponseEntity<AuthDto.AuthResponse> changePassword(
            @RequestBody Map<String, String> request,
            Authentication authentication) {
        try {
            String currentPassword = request.get("currentPassword");
            String newPassword = request.get("newPassword");
            
            if (!StringUtils.hasText(currentPassword) || !StringUtils.hasText(newPassword)) {
                AuthDto.AuthResponse response = new AuthDto.AuthResponse(false, 
                    "Current password and new password are required");
                return ResponseEntity.badRequest().body(response);
            }

            String username = authentication.getName();
            AuthDto.AuthResponse response = authService.changePassword(username, currentPassword, newPassword);

            if (response.isSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            logger.error("Password change error", e);
            
            AuthDto.AuthResponse errorResponse = new AuthDto.AuthResponse(false, 
                "Password change failed");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Get current user info endpoint
     * GET /cdx-api/me
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(Authentication authentication) {
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("username", authentication.getName());
            userInfo.put("authorities", authentication.getAuthorities());
            userInfo.put("authenticated", authentication.isAuthenticated());
            userInfo.put("timestamp", LocalDateTime.now());

            return ResponseEntity.ok(userInfo);

        } catch (Exception e) {
            logger.error("Error getting current user info", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Health check endpoint
     * GET /cdx-api/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", LocalDateTime.now());
        health.put("service", "banking-auth-service");
        health.put("version", "1.0.0");
        
        return ResponseEntity.ok(health);
    }

    /**
     * Extract JWT token from request header
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        
        return null;
    }

    /**
     * Global exception handler for this controller
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {
        logger.error("Unhandled exception in AuthController", e);
        
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", "An unexpected error occurred");
        error.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    /**
     * Handle validation exceptions
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(IllegalArgumentException e) {
        logger.warn("Validation error: {}", e.getMessage());
        
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", e.getMessage());
        error.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.badRequest().body(error);
    }
}