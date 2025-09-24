package com.example.loginmod_credexa.model;


import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * UserSession entity for tracking active user sessions
 * Stores JWT tokens and session metadata for security and timeout management
 */
@Entity
@Table(name = "user_sessions")
@EntityListeners(AuditingEntityListener.class)
public class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "session_token", unique = true, nullable = false, length = 512)
    private String sessionToken;

    @Column(name = "jwt_token_hash", nullable = false, length = 512)
    private String jwtTokenHash;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_activity_date")
    private LocalDateTime lastActivityDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "logout_date")
    private LocalDateTime logoutDate;

    // Constructors
    public UserSession() {}

    public UserSession(User user, String sessionToken, String jwtTokenHash, LocalDateTime expiryDate) {
        this.user = user;
        this.sessionToken = sessionToken;
        this.jwtTokenHash = jwtTokenHash;
        this.expiryDate = expiryDate;
        this.createdDate = LocalDateTime.now();
        this.lastActivityDate = LocalDateTime.now();
    }

    public UserSession(User user, String sessionToken, String jwtTokenHash, 
                      String ipAddress, String userAgent, LocalDateTime expiryDate) {
        this(user, sessionToken, jwtTokenHash, expiryDate);
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public String getJwtTokenHash() {
        return jwtTokenHash;
    }

    public void setJwtTokenHash(String jwtTokenHash) {
        this.jwtTokenHash = jwtTokenHash;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getLastActivityDate() {
        return lastActivityDate;
    }

    public void setLastActivityDate(LocalDateTime lastActivityDate) {
        this.lastActivityDate = lastActivityDate;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getLogoutDate() {
        return logoutDate;
    }

    public void setLogoutDate(LocalDateTime logoutDate) {
        this.logoutDate = logoutDate;
    }

    // Utility methods
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryDate);
    }

    public boolean isActiveSession() {
        return Boolean.TRUE.equals(isActive) && !isExpired();
    }

    public void markAsLoggedOut() {
        this.isActive = false;
        this.logoutDate = LocalDateTime.now();
    }

    public void updateLastActivity() {
        this.lastActivityDate = LocalDateTime.now();
    }

    public boolean isIdleTimeout(int timeoutMinutes) {
        if (lastActivityDate == null) return false;
        return lastActivityDate.plusMinutes(timeoutMinutes).isBefore(LocalDateTime.now());
    }

    public long getSessionDurationMinutes() {
        if (createdDate == null) return 0;
        LocalDateTime endTime = logoutDate != null ? logoutDate : LocalDateTime.now();
        return java.time.Duration.between(createdDate, endTime).toMinutes();
    }

    // PrePersist and PreUpdate callbacks
    @PrePersist
    protected void onCreate() {
        if (createdDate == null) {
            createdDate = LocalDateTime.now();
        }
        if (lastActivityDate == null) {
            lastActivityDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        lastActivityDate = LocalDateTime.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserSession that = (UserSession) o;
        return Objects.equals(id, that.id) && 
               Objects.equals(sessionToken, that.sessionToken);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sessionToken);
    }

    @Override
    public String toString() {
        return "UserSession{" +
                "id=" + id +
                ", userId=" + (user != null ? user.getId() : null) +
                ", sessionToken='" + (sessionToken != null ? sessionToken.substring(0, Math.min(10, sessionToken.length())) + "..." : null) + '\'' +
                ", ipAddress='" + ipAddress + '\'' +
                ", createdDate=" + createdDate +
                ", lastActivityDate=" + lastActivityDate +
                ", expiryDate=" + expiryDate +
                ", isActive=" + isActive +
                '}';
    }
}