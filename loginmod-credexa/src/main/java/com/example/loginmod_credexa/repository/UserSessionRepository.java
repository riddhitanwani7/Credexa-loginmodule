package com.example.loginmod_credexa.repository;


import com.example.loginmod_credexa.model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for UserSession entity operations
 * Manages user session tracking, timeouts, and cleanup
 */
@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {

    /**
     * Find active session by session token
     */
    @Query("SELECT s FROM UserSession s WHERE s.sessionToken = :sessionToken AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP")
    Optional<UserSession> findActiveBySessionToken(@Param("sessionToken") String sessionToken);

    /**
     * Find session by JWT token hash
     */
    @Query("SELECT s FROM UserSession s WHERE s.jwtTokenHash = :tokenHash")
    Optional<UserSession> findByJwtTokenHash(@Param("tokenHash") String tokenHash);

    /**
     * Find all active sessions for a user
     */
    @Query("SELECT s FROM UserSession s WHERE s.user.id = :userId AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP ORDER BY s.lastActivityDate DESC")
    List<UserSession> findActiveSessionsByUserId(@Param("userId") Long userId);

    /**
     * Find all sessions for a user (active and inactive)
     */
    @Query("SELECT s FROM UserSession s WHERE s.user.id = :userId ORDER BY s.createdDate DESC")
    List<UserSession> findAllSessionsByUserId(@Param("userId") Long userId);

    /**
     * Find expired sessions that are still marked as active
     */
    @Query("SELECT s FROM UserSession s WHERE s.isActive = true AND s.expiryDate <= CURRENT_TIMESTAMP")
    List<UserSession> findExpiredActiveSessions();

    /**
     * Find idle sessions (last activity beyond timeout)
     */
    @Query("SELECT s FROM UserSession s WHERE s.isActive = true AND s.lastActivityDate <= :cutoffTime")
    List<UserSession> findIdleSessions(@Param("cutoffTime") LocalDateTime cutoffTime);

    /**
     * Find sessions that need cleanup (expired or old inactive sessions)
     */
    @Query("SELECT s FROM UserSession s WHERE " +
           "(s.isActive = true AND s.expiryDate <= CURRENT_TIMESTAMP) OR " +
           "(s.isActive = false AND s.logoutDate <= :cleanupCutoff)")
    List<UserSession> findSessionsForCleanup(@Param("cleanupCutoff") LocalDateTime cleanupCutoff);

    /**
     * Update session last activity
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.lastActivityDate = :activityDate WHERE s.id = :sessionId")
    int updateLastActivity(@Param("sessionId") Long sessionId, @Param("activityDate") LocalDateTime activityDate);

    /**
     * Update session last activity by session token
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.lastActivityDate = :activityDate WHERE s.sessionToken = :sessionToken")
    int updateLastActivityByToken(@Param("sessionToken") String sessionToken, @Param("activityDate") LocalDateTime activityDate);

    /**
     * Deactivate session (logout)
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false, s.logoutDate = :logoutDate WHERE s.id = :sessionId")
    int deactivateSession(@Param("sessionId") Long sessionId, @Param("logoutDate") LocalDateTime logoutDate);

    /**
     * Deactivate session by token
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false, s.logoutDate = :logoutDate WHERE s.sessionToken = :sessionToken")
    int deactivateSessionByToken(@Param("sessionToken") String sessionToken, @Param("logoutDate") LocalDateTime logoutDate);

    /**
     * Deactivate all user sessions (useful for account lockout or security breach)
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false, s.logoutDate = :logoutDate WHERE s.user.id = :userId AND s.isActive = true")
    int deactivateAllUserSessions(@Param("userId") Long userId, @Param("logoutDate") LocalDateTime logoutDate);

    /**
     * Mark expired sessions as inactive
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false, s.logoutDate = CURRENT_TIMESTAMP WHERE s.isActive = true AND s.expiryDate <= CURRENT_TIMESTAMP")
    int markExpiredSessionsAsInactive();

    /**
     * Delete old inactive sessions (cleanup)
     */
    @Modifying
    @Query("DELETE FROM UserSession s WHERE s.isActive = false AND s.logoutDate <= :cleanupDate")
    int deleteOldInactiveSessions(@Param("cleanupDate") LocalDateTime cleanupDate);

    /**
     * Count active sessions by user
     */
    @Query("SELECT COUNT(s) FROM UserSession s WHERE s.user.id = :userId AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP")
    long countActiveSessionsByUserId(@Param("userId") Long userId);

    /**
     * Count total active sessions
     */
    @Query("SELECT COUNT(s) FROM UserSession s WHERE s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP")
    long countTotalActiveSessions();

    /**
     * Find sessions by IP address (for security monitoring)
     */
    @Query("SELECT s FROM UserSession s WHERE s.ipAddress = :ipAddress ORDER BY s.createdDate DESC")
    List<UserSession> findSessionsByIpAddress(@Param("ipAddress") String ipAddress);

    /**
     * Find recent sessions for user (last N days)
     */
    @Query("SELECT s FROM UserSession s WHERE s.user.id = :userId AND s.createdDate >= :since ORDER BY s.createdDate DESC")
    List<UserSession> findRecentSessionsByUserId(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    /**
     * Find sessions that will expire soon (for warning notifications)
     */
    @Query("SELECT s FROM UserSession s WHERE s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP AND s.expiryDate <= :warningTime")
    List<UserSession> findSessionsExpiringBy(@Param("warningTime") LocalDateTime warningTime);

    /**
     * Get session statistics for admin dashboard
     */
    @Query("SELECT " +
           "COUNT(CASE WHEN s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP THEN 1 END) as activeSessions, " +
           "COUNT(CASE WHEN s.isActive = false THEN 1 END) as inactiveSessions, " +
           "COUNT(CASE WHEN s.isActive = true AND s.expiryDate <= CURRENT_TIMESTAMP THEN 1 END) as expiredSessions " +
           "FROM UserSession s")
    List<Object[]> getSessionStatistics();

    /**
     * Find concurrent sessions for a user (multiple active sessions)
     */
    @Query("SELECT s FROM UserSession s WHERE s.user.id = :userId AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP " +
           "AND EXISTS (SELECT s2 FROM UserSession s2 WHERE s2.user.id = :userId AND s2.isActive = true AND s2.expiryDate > CURRENT_TIMESTAMP AND s2.id != s.id)")
    List<UserSession> findConcurrentSessions(@Param("userId") Long userId);

    /**
     * Check if session exists and is active
     */
    @Query("SELECT COUNT(s) > 0 FROM UserSession s WHERE s.sessionToken = :sessionToken AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP")
    boolean existsActiveSession(@Param("sessionToken") String sessionToken);

    /**
     * Find session with user details
     */
    @Query("SELECT s FROM UserSession s JOIN FETCH s.user WHERE s.sessionToken = :sessionToken")
    Optional<UserSession> findBySessionTokenWithUser(@Param("sessionToken") String sessionToken);

    /**
     * Update session expiry time
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.expiryDate = :newExpiryDate WHERE s.sessionToken = :sessionToken")
    int extendSessionExpiry(@Param("sessionToken") String sessionToken, @Param("newExpiryDate") LocalDateTime newExpiryDate);

    /**
     * Find sessions by user agent pattern (for device tracking)
     */
    @Query("SELECT s FROM UserSession s WHERE s.userAgent LIKE :userAgentPattern ORDER BY s.createdDate DESC")
    List<UserSession> findSessionsByUserAgentPattern(@Param("userAgentPattern") String userAgentPattern);

    /**
     * Get average session duration in minutes
     */
    @Query("SELECT AVG(TIMESTAMPDIFF(MINUTE, s.createdDate, COALESCE(s.logoutDate, CURRENT_TIMESTAMP))) " +
           "FROM UserSession s WHERE s.createdDate >= :since")
    Double getAverageSessionDuration(@Param("since") LocalDateTime since);

    /**
     * Find suspicious sessions (multiple IPs for same user in short time)
     */
    @Query("SELECT s1 FROM UserSession s1 WHERE EXISTS (" +
           "SELECT s2 FROM UserSession s2 WHERE s2.user.id = s1.user.id " +
           "AND s2.ipAddress != s1.ipAddress " +
           "AND ABS(TIMESTAMPDIFF(MINUTE, s1.createdDate, s2.createdDate)) <= :timeWindowMinutes" +
           ") ORDER BY s1.createdDate DESC")
    List<UserSession> findSuspiciousSessions(@Param("timeWindowMinutes") int timeWindowMinutes);
}