package com.example.loginmod_credexa.security;

import com.example.loginmod_credexa.service.SessionService;
import com.example.loginmod_credexa.service.UserDetailsServiceImpl;
import com.example.loginmod_credexa.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT Authentication Filter
 * Intercepts requests to validate JWT tokens and set up Spring Security context
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private SessionService sessionService;

    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";
    private static final String HEADER_SESSION_ID = "X-Session-ID";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                  @NonNull HttpServletResponse response,
                                  @NonNull FilterChain filterChain) throws ServletException, IOException {

        try {
            String jwt = getJwtFromRequest(request);
            
            if (StringUtils.hasText(jwt)) {
                // Validate JWT token
                if (jwtUtil.isTokenValid(jwt)) {
                    String username = jwtUtil.getUsernameFromToken(jwt);
                    String sessionId = jwtUtil.getSessionIdFromToken(jwt);
                    
                    // Check if session is still active
                    if (sessionService.isSessionActive(sessionId)) {
                        // Load user details
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        
                        // Validate token against user
                        if (jwtUtil.validateToken(jwt, username)) {
                            // Create authentication token
                            UsernamePasswordAuthenticationToken authentication = 
                                new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                                );
                            
                            // Set additional details
                            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            
                            // Set the authentication in security context
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                            
                            // Update session activity
                            sessionService.updateSessionActivity(sessionId);
                            
                            // Add session ID to response header for client tracking
                            response.setHeader(HEADER_SESSION_ID, sessionId);
                            
                            logger.debug("Successfully authenticated user: {} with session: {}", username, sessionId);
                        } else {
                            logger.debug("JWT token validation failed for user: {}", username);
                        }
                    } else {
                        logger.debug("Session {} is not active or expired", sessionId);
                    }
                } else {
                    logger.debug("Invalid JWT token");
                }
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extract JWT token from request headers
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(HEADER_AUTHORIZATION);
        
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(TOKEN_PREFIX)) {
            return bearerToken.substring(TOKEN_PREFIX.length());
        }
        
        return null;
    }

    /**
     * Check if the request should be filtered
     * Skip filtering for public endpoints to improve performance
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        String method = request.getMethod();
        
        // Skip authentication for public endpoints
        return (path.equals("/cdx-api/register") && "POST".equals(method)) ||
               (path.equals("/cdx-api/login") && "POST".equals(method)) ||
               (path.equals("/cdx-api/health") && "GET".equals(method)) ||
               path.startsWith("/cdx-api/actuator/health") ||
               path.startsWith("/cdx-api/v3/api-docs") ||
               path.startsWith("/cdx-api/swagger-ui") ||
               path.startsWith("/cdx-api/h2-console");
    }
}