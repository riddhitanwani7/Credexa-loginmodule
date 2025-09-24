package com.example.loginmod_credexa.service;



import com.example.loginmod_credexa.dto.AuthDto;
import com.example.loginmod_credexa.model.User;
import com.example.loginmod_credexa.model.UserSession;
import com.example.loginmod_credexa.repository.UserSessionRepository;
import com.example.loginmod_credexa.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Session Management Service
 * Handles user session creation, tracking, timeout, and cleanup
 */
@Service
@Transactional
public class SessionService {

    private static final Logger logger = LoggerFactory.getLogger(SessionService.class);

    @Autowired
    private UserSessionRepository sessionRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${session.timeout}")
    private long sessionTimeout; // in milliseconds

    @Value("${session.warning-time}")
    private long warningTime; // in milliseconds

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    private static final long EXTENDED_SESSION_MULTIPLIER = 7; // 7x longer for "remember me"

    /**
     * Create a new user session
     */
    public UserSession createSession(User user, String sessionId, String jwtToken, HttpServletRequest request) {
        return createSession(user, sessionId, jwtToken, request, false);
    }

    /**
     * Create a new user session with optional extended duration
     */
    public UserSession createSession(User user, String sessionId, String jwtToken, 
                                   HttpServletRequest request, boolean extendedSession) {
        try {
            // Calculate session expiry time
            long sessionDuration = extendedSession ? 
                (sessionTimeout * EXTENDED_SESSION_MULTIPLIER) : sessionTimeout;
            LocalDateTime expiryTime = LocalDateTime.now().plusNanos(sessionDuration * 1_000_000);

            // Create session token (different from JWT)
            String sessionToken = UUID.randomUUID().toString();
            String jwtTokenHash = jwtUtil.generateTokenHash(jwtToken);

            // Extract request information
            String ipAddress = getClientIpAddress(request);
            String userAgent = request != null ? request.getHeader("User-Agent") : null;

            // Create session entity
            UserSession session = new UserSession();
            session.setUser(user);
            session.setSessionToken(sessionToken);
            session.setJwtTokenHash(jwtTokenHash);
            session.setIpAddress(ipAddress);
            session.setUserAgent(userAgent);
            session.setExpiryDate(expiryTime);
            session.setIsActive(true);

            // Save session
            session = sessionRepository.save(session);

            logger.info("Created session for user: {} with ID: {} (extended: {})", 
                       user.getUsername(), sessionId, extendedSession);

            return session;

        } catch (Exception e) {
            logger.error("Failed to create session for user: {}", user.getUsername(), e);
            throw new RuntimeException("Session creation failed", e);
        }
    }

    /**
     * Check if session is active
     */
    @Transactional(readOnly = true)
    public boolean isSessionActive(String sessionId) {
        try {
            // For JWT-based sessions, we use the sessionId as the session token
            Optional<UserSession> session = sessionRepository.findActiveBySessionToken(sessionId);
            return session.isPresent() && session.get().isActiveSession();

        } catch (Exception e) {
            logger.debug("Error checking session activity for session: {}", sessionId, e);
            return false;
        }
    }

    /**
     * Update session activity timestamp
     */
    public void updateSessionActivity(String sessionId) {
        try {
            sessionRepository.updateLastActivityByToken(sessionId, LocalDateTime.now());
            logger.debug("Updated session activity for session: {}", sessionId);

        } catch (Exception e) {
            logger.debug("Failed to update session activity for session: {}", sessionId, e);
        }
    }

    /**
     * Update session JWT token
     */
    public void updateSessionToken(String sessionId, String newJwtToken) {
        try {
            Optional<UserSession> sessionOpt = sessionRepository.findActiveBySessionToken(sessionId);
            if (sessionOpt.isPresent()) {
                UserSession session = sessionOpt.get();
                session.setJwtTokenHash(jwtUtil.generateTokenHash(newJwtToken));
                session.setLastActivityDate(LocalDateTime.now());
                sessionRepository.save(session);

                logger.debug("Updated JWT token for session: {}", sessionId);
            }

        } catch (Exception e) {
            logger.error("Failed to update session token for session: {}", sessionId, e);
        }
    }

    /**
     * Deactivate a session (logout)
     */
    public boolean deactivateSession(String sessionToken) {
        try {
            int updatedRows = sessionRepository.deactivateSessionByToken(sessionToken, LocalDateTime.now());
            boolean success = updatedRows > 0;

            if (success) {
                logger.info("Deactivated session with token: {}", sessionToken);
            } else {
                logger.debug("No active session found with token: {}", sessionToken);
            }

            return success;

        } catch (Exception e) {
            logger.error("Failed to deactivate session with token: {}", sessionToken, e);
            return false;
        }
    }

    /**
     * Deactivate all sessions for a user
     */
    public void deactivateAllUserSessions(Long userId) {
        try {
            int deactivatedCount = sessionRepository.deactivateAllUserSessions(userId, LocalDateTime.now());
            logger.info("Deactivated {} sessions for user ID: {}", deactivatedCount, userId);

        } catch (Exception e) {
            logger.error("Failed to deactivate all sessions for user ID: {}", userId, e);
        }
    }

    /**
     * Get session information
     */
    @Transactional(readOnly = true)
    public AuthDto.SessionInfo getSessionInfo(String sessionId) {
        try {
            Optional<UserSession> sessionOpt = sessionRepository.findActiveBySessionToken(sessionId);
            if (sessionOpt.isEmpty()) {
                return null;
            }

            UserSession session = sessionOpt.get();
            LocalDateTime now = LocalDateTime.now();

            AuthDto.SessionInfo sessionInfo = new AuthDto.SessionInfo();
            sessionInfo.setSessionId(sessionId);
            sessionInfo.setLastActivity(session.getLastActivityDate());
            sessionInfo.setExpiryTime(session.getExpiryDate());

            // Calculate time until expiry
            long millisecondsUntilExpiry = java.time.Duration.between(now, session.getExpiryDate()).toMillis();
            sessionInfo.setExpiresIn(Math.max(0, millisecondsUntilExpiry));

            // Calculate time until warning
            long millisecondsUntilWarning = millisecondsUntilExpiry - warningTime;
            sessionInfo.setTimeoutWarningAt(Math.max(0, millisecondsUntilWarning));

            // Check if warning is required
            sessionInfo.setWarningRequired(millisecondsUntilExpiry <= warningTime && millisecondsUntilExpiry > 0);

            return sessionInfo;

        } catch (Exception e) {
            logger.error("Failed to get session info for session: {}", sessionId, e);
            return null;
        }
    }

    /**
     * Get active sessions for a user
     */
    @Transactional(readOnly = true)
    public List<UserSession> getActiveUserSessions(Long userId) {
        return sessionRepository.findActiveSessionsByUserId(userId);
    }

    /**
     * Get session statistics
     */
    @Transactional(readOnly = true)
    public List<Object[]> getSessionStatistics() {
        return sessionRepository.getSessionStatistics();
    }

    /**
     * Extend session expiry time
     */
    public boolean extendSession(String sessionId, long additionalMinutes) {
        try {
            Optional<UserSession> sessionOpt = sessionRepository.findActiveBySessionToken(sessionId);
            if (sessionOpt.isEmpty()) {
                return false;
            }

            UserSession session = sessionOpt.get();
            LocalDateTime newExpiryTime = session.getExpiryDate().plusMinutes(additionalMinutes);
            
            int updatedRows = sessionRepository.extendSessionExpiry(sessionId, newExpiryTime);
            boolean success = updatedRows > 0;

            if (success) {
                logger.info("Extended session {} by {} minutes", sessionId, additionalMinutes);
            }

            return success;

        } catch (Exception e) {
            logger.error("Failed to extend session: {}", sessionId, e);
            return false;
        }
    }

    /**
     * Scheduled task to clean up expired sessions
     * Runs every 5 minutes by default
     */
    @Scheduled(fixedDelayString = "${session.cleanup-interval}")
    public void cleanupExpiredSessions() {
        try {
            logger.debug("Starting session cleanup task");

            // Mark expired active sessions as inactive
            int markedInactive = sessionRepository.markExpiredSessionsAsInactive();
            if (markedInactive > 0) {
                logger.info("Marked {} expired sessions as inactive", markedInactive);
            }

            // Delete old inactive sessions (older than 7 days)
            LocalDateTime cleanupCutoff = LocalDateTime.now().minusDays(7);
            int deleted = sessionRepository.deleteOldInactiveSessions(cleanupCutoff);
            if (deleted > 0) {
                logger.info("Deleted {} old inactive sessions", deleted);
            }

            logger.debug("Session cleanup task completed. Processed: {} expired, {} deleted", 
                        markedInactive, deleted);

        } catch (Exception e) {
            logger.error("Error during session cleanup", e);
        }
    }

    /**
     * Scheduled task to send timeout warnings
     * Runs every minute to check for sessions approaching timeout
     */
    @Scheduled(fixedRate = 60000) // Every minute
    public void checkSessionTimeouts() {
        try {
            LocalDateTime warningThreshold = LocalDateTime.now().plusNanos(warningTime * 1_000_000);
            List<UserSession> sessionsNearExpiry = sessionRepository.findSessionsExpiringBy(warningThreshold);

            for (UserSession session : sessionsNearExpiry) {
                // Log warning - in a real application, you might send notifications to the client
                logger.debug("Session {} for user {} is approaching timeout", 
                           session.getSessionToken(), session.getUser().getUsername());
            }

        } catch (Exception e) {
            logger.debug("Error during session timeout check", e);
        }
    }

    /**
     * Find suspicious login sessions (multiple IPs for same user)
     */
    @Transactional(readOnly = true)
    public List<UserSession> findSuspiciousSessions(int timeWindowMinutes) {
        return sessionRepository.findSuspiciousSessions(timeWindowMinutes);
    }

    /**
     * Get average session duration
     */
    @Transactional(readOnly = true)
    public Double getAverageSessionDuration(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return sessionRepository.getAverageSessionDuration(since);
    }

    /**
     * Extract client IP address from request
     */
    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }

        String xForwarded = request.getHeader("X-Forwarded");
        if (xForwarded != null && !xForwarded.isEmpty() && !"unknown".equalsIgnoreCase(xForwarded)) {
            return xForwarded;
        }

        String forwarded = request.getHeader("Forwarded");
        if (forwarded != null && !forwarded.isEmpty() && !"unknown".equalsIgnoreCase(forwarded)) {
            return forwarded;
        }

        return request.getRemoteAddr();
    }
}