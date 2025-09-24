package com.example.loginmod_credexa.service;


import com.example.loginmod_credexa.model.User;
import com.example.loginmod_credexa.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Collections;

/**
 * Custom UserDetailsService implementation for Spring Security
 * Loads user details from the database for authentication
 */
@Service
@Transactional(readOnly = true)
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final Logger logger = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        logger.debug("Loading user by identifier: {}", identifier);
        
        // Find user by username or email (case-insensitive)
        User user = userRepository.findByUsernameOrEmailIgnoreCase(identifier)
                .orElseThrow(() -> {
                    logger.warn("User not found with identifier: {}", identifier);
                    return new UsernameNotFoundException("User not found with identifier: " + identifier);
                });

        logger.debug("User found: {} with role: {} and status: {}", 
                    user.getUsername(), user.getRole(), user.getAccountStatus());

        return new UserPrincipal(user);
    }

    /**
     * Custom UserDetails implementation
     */
    public static class UserPrincipal implements UserDetails {
        
        private final User user;

        public UserPrincipal(User user) {
            this.user = user;
        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            // Convert user role to Spring Security authority
            String roleName = "ROLE_" + user.getRole().name();
            return Collections.singletonList(new SimpleGrantedAuthority(roleName));
        }

        @Override
        public String getPassword() {
            return user.getPasswordHash();
        }

        @Override
        public String getUsername() {
            return user.getUsername();
        }

        @Override
        public boolean isAccountNonExpired() {
            // Account doesn't expire in this system
            return true;
        }

        @Override
        public boolean isAccountNonLocked() {
            return !User.AccountStatus.LOCKED.equals(user.getAccountStatus());
        }

        @Override
        public boolean isCredentialsNonExpired() {
            // Credentials don't expire in this system
            // Could be enhanced to check password age
            return true;
        }

        @Override
        public boolean isEnabled() {
            return User.AccountStatus.ACTIVE.equals(user.getAccountStatus());
        }

        // Additional methods to access user information
        public User getUser() {
            return user;
        }

        public Long getUserId() {
            return user.getId();
        }

        public String getEmail() {
            return user.getEmail();
        }

        public String getFullName() {
            return user.getFullName();
        }

        public User.Role getRole() {
            return user.getRole();
        }

        public User.AccountStatus getAccountStatus() {
            return user.getAccountStatus();
        }

        public Integer getFailedLoginAttempts() {
            return user.getFailedLoginAttempts();
        }

        @Override
        public String toString() {
            return "UserPrincipal{" +
                    "userId=" + user.getId() +
                    ", username='" + user.getUsername() + '\'' +
                    ", email='" + user.getEmail() + '\'' +
                    ", role=" + user.getRole() +
                    ", accountStatus=" + user.getAccountStatus() +
                    ", enabled=" + isEnabled() +
                    ", accountNonLocked=" + isAccountNonLocked() +
                    '}';
        }
    }
}