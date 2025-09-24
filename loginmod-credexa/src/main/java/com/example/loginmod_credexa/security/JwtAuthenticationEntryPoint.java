package com.example.loginmod_credexa.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT Authentication Entry Point
 * Handles authentication errors and returns appropriate JSON responses
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationEntryPoint.class);
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                        HttpServletResponse response,
                        AuthenticationException authException) throws IOException, ServletException {
        
        logger.error("Responding with unauthorized error. Message: {}", authException.getMessage());
        
        // Set response status and content type
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        
        // Create error response body
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("timestamp", LocalDateTime.now().toString());
        errorResponse.put("status", HttpServletResponse.SC_UNAUTHORIZED);
        errorResponse.put("error", "Unauthorized");
        errorResponse.put("message", determineErrorMessage(request, authException));
        errorResponse.put("path", request.getRequestURI());
        
        // Add additional context based on the request
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            errorResponse.put("errorCode", "INVALID_TOKEN");
            errorResponse.put("details", "The provided JWT token is invalid, expired, or malformed");
        } else {
            errorResponse.put("errorCode", "MISSING_TOKEN");
            errorResponse.put("details", "Authentication token is required for this endpoint");
        }
        
        // Write JSON response
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

    /**
     * Determine appropriate error message based on request and exception
     */
    private String determineErrorMessage(HttpServletRequest request, AuthenticationException authException) {
        String authHeader = request.getHeader("Authorization");
        
        if (authHeader == null || authHeader.isEmpty()) {
            return "Authentication token is missing. Please provide a valid JWT token in the Authorization header.";
        } else if (!authHeader.startsWith("Bearer ")) {
            return "Invalid authentication header format. Use 'Bearer <token>' format.";
        } else {
            // Token is present but invalid
            String exceptionMessage = authException.getMessage();
            
            if (exceptionMessage.contains("expired")) {
                return "Authentication token has expired. Please login again to get a new token.";
            } else if (exceptionMessage.contains("malformed")) {
                return "Authentication token is malformed. Please provide a valid JWT token.";
            } else if (exceptionMessage.contains("signature")) {
                return "Authentication token signature is invalid. Please provide a valid JWT token.";
            } else {
                return "Authentication failed. Please provide a valid JWT token or login again.";
            }
        }
    }
}