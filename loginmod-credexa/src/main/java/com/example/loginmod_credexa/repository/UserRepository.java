package com.example.loginmod_credexa.repository;


import com.example.loginmod_credexa.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User entity operations
 * Provides custom queries for authentication and user management
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find user by username (case-insensitive)
     */
    @Query("SELECT u FROM User u WHERE LOWER(u.username) = LOWER(:username)")
    Optional<User> findByUsernameIgnoreCase(@Param("username") String username);

    /**
     * Find user by email (case-insensitive)
     */
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    /**
     * Find user by username or email (case-insensitive)
     */
    @Query("SELECT u FROM User u WHERE LOWER(u.username) = LOWER(:identifier) OR LOWER(u.email) = LOWER(:identifier)")
    Optional<User> findByUsernameOrEmailIgnoreCase(@Param("identifier") String identifier);

    /**
     * Check if username exists (case-insensitive)
     */
    @Query("SELECT COUNT(u) > 0 FROM User u WHERE LOWER(u.username) = LOWER(:username)")
    boolean existsByUsernameIgnoreCase(@Param("username") String username);

    /**
     * Check if email exists (case-insensitive)
     */
    @Query("SELECT COUNT(u) > 0 FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    boolean existsByEmailIgnoreCase(@Param("email") String email);

    /**
     * Find users by role
     */
    List<User> findByRole(User.Role role);

    /**
     * Find users by account status
     */
    List<User> findByAccountStatus(User.AccountStatus accountStatus);

    /**
     * Find active users with recent login
     */
    @Query("SELECT u FROM User u WHERE u.accountStatus = 'ACTIVE' AND u.lastLoginDate > :since")
    List<User> findActiveUsersWithRecentLogin(@Param("since") LocalDateTime since);

    /**
     * Find users with failed login attempts exceeding threshold
     */
    @Query("SELECT u FROM User u WHERE u.failedLoginAttempts >= :threshold AND u.accountStatus != 'LOCKED'")
    List<User> findUsersWithExcessiveFailedAttempts(@Param("threshold") int threshold);

    /**
     * Update user's last login date
     */
    @Modifying
    @Query("UPDATE User u SET u.lastLoginDate = :loginDate, u.updatedDate = :updateDate WHERE u.id = :userId")
    int updateLastLoginDate(@Param("userId") Long userId, 
                           @Param("loginDate") LocalDateTime loginDate, 
                           @Param("updateDate") LocalDateTime updateDate);

    /**
     * Update user's failed login attempts
     */
    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = :attempts, u.updatedDate = :updateDate WHERE u.id = :userId")
    int updateFailedLoginAttempts(@Param("userId") Long userId, 
                                 @Param("attempts") int attempts, 
                                 @Param("updateDate") LocalDateTime updateDate);

    /**
     * Lock user account
     */
    @Modifying
    @Query("UPDATE User u SET u.accountStatus = 'LOCKED', u.updatedDate = :updateDate WHERE u.id = :userId")
    int lockUserAccount(@Param("userId") Long userId, @Param("updateDate") LocalDateTime updateDate);

    /**
     * Unlock user account and reset failed attempts
     */
    @Modifying
    @Query("UPDATE User u SET u.accountStatus = 'ACTIVE', u.failedLoginAttempts = 0, u.updatedDate = :updateDate WHERE u.id = :userId")
    int unlockUserAccount(@Param("userId") Long userId, @Param("updateDate") LocalDateTime updateDate);

    /**
     * Update user password
     */
    @Modifying
    @Query("UPDATE User u SET u.passwordHash = :passwordHash, u.passwordChangedDate = :changeDate, u.updatedDate = :updateDate WHERE u.id = :userId")
    int updatePassword(@Param("userId") Long userId, 
                      @Param("passwordHash") String passwordHash,
                      @Param("changeDate") LocalDateTime changeDate,
                      @Param("updateDate") LocalDateTime updateDate);

    /**
     * Find users created in date range
     */
    @Query("SELECT u FROM User u WHERE u.createdDate BETWEEN :startDate AND :endDate ORDER BY u.createdDate DESC")
    List<User> findUsersCreatedBetween(@Param("startDate") LocalDateTime startDate, 
                                      @Param("endDate") LocalDateTime endDate);

    /**
     * Count users by role
     */
    @Query("SELECT u.role, COUNT(u) FROM User u GROUP BY u.role")
    List<Object[]> countUsersByRole();

    /**
     * Count users by account status
     */
    @Query("SELECT u.accountStatus, COUNT(u) FROM User u GROUP BY u.accountStatus")
    List<Object[]> countUsersByStatus();

    /**
     * Find users with no recent activity
     */
    @Query("SELECT u FROM User u WHERE u.lastLoginDate IS NULL OR u.lastLoginDate < :cutoffDate")
    List<User> findInactiveUsers(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Find user with currency preferences
     */
    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.currencyPreferences cp WHERE u.id = :userId")
    Optional<User> findByIdWithCurrencyPreferences(@Param("userId") Long userId);

    /**
     * Find users by partial name match (for admin search functionality)
     */
    @Query("SELECT u FROM User u WHERE " +
           "LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :name, '%')) OR " +
           "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :name, '%')) OR " +
           "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<User> findByNameContainingIgnoreCase(@Param("name") String name);

    /**
     * Custom query to find users for admin dashboard
     */
    @Query("SELECT u FROM User u WHERE " +
           "(:role IS NULL OR u.role = :role) AND " +
           "(:status IS NULL OR u.accountStatus = :status) AND " +
           "(:searchTerm IS NULL OR " +
           "LOWER(u.username) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) " +
           "ORDER BY u.createdDate DESC")
    List<User> findUsersForAdminDashboard(@Param("role") User.Role role,
                                         @Param("status") User.AccountStatus status,
                                         @Param("searchTerm") String searchTerm);

    /**
     * Check if user has any active sessions
     */
    @Query("SELECT COUNT(s) > 0 FROM User u JOIN u.sessions s WHERE u.id = :userId AND s.isActive = true AND s.expiryDate > CURRENT_TIMESTAMP")
    boolean hasActiveSessions(@Param("userId") Long userId);
}