package com.example.loginmod_credexa.repository;


import com.example.loginmod_credexa.model.CurrencyPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for CurrencyPreference entity operations
 * Manages user currency and localization preferences
 */
@Repository
public interface CurrencyPreferenceRepository extends JpaRepository<CurrencyPreference, Long> {

    /**
     * Find user's primary currency preference
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.user.id = :userId AND cp.isPrimary = true")
    Optional<CurrencyPreference> findPrimaryByUserId(@Param("userId") Long userId);

    /**
     * Find all currency preferences for a user
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.user.id = :userId ORDER BY cp.isPrimary DESC, cp.currencyCode ASC")
    List<CurrencyPreference> findByUserId(@Param("userId") Long userId);

    /**
     * Find preference by user and currency code
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.user.id = :userId AND cp.currencyCode = :currencyCode")
    Optional<CurrencyPreference> findByUserIdAndCurrencyCode(@Param("userId") Long userId, 
                                                            @Param("currencyCode") String currencyCode);

    /**
     * Check if user has preference for specific currency
     */
    @Query("SELECT COUNT(cp) > 0 FROM CurrencyPreference cp WHERE cp.user.id = :userId AND cp.currencyCode = :currencyCode")
    boolean existsByUserIdAndCurrencyCode(@Param("userId") Long userId, @Param("currencyCode") String currencyCode);

    /**
     * Find users using specific currency
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.currencyCode = :currencyCode AND cp.isPrimary = true")
    List<CurrencyPreference> findUsersWithPrimaryCurrency(@Param("currencyCode") String currencyCode);

    /**
     * Update user's primary currency
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET cp.isPrimary = false, cp.updatedDate = :updateDate WHERE cp.user.id = :userId AND cp.isPrimary = true")
    int resetPrimaryCurrency(@Param("userId") Long userId, @Param("updateDate") LocalDateTime updateDate);

    /**
     * Set new primary currency for user
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET cp.isPrimary = true, cp.updatedDate = :updateDate WHERE cp.user.id = :userId AND cp.currencyCode = :currencyCode")
    int setPrimaryCurrency(@Param("userId") Long userId, 
                          @Param("currencyCode") String currencyCode, 
                          @Param("updateDate") LocalDateTime updateDate);

    /**
     * Update currency preference locale
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET cp.locale = :locale, cp.updatedDate = :updateDate WHERE cp.user.id = :userId AND cp.currencyCode = :currencyCode")
    int updateLocale(@Param("userId") Long userId, 
                     @Param("currencyCode") String currencyCode,
                     @Param("locale") String locale,
                     @Param("updateDate") LocalDateTime updateDate);

    /**
     * Update date format preference
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET cp.dateFormat = :dateFormat, cp.updatedDate = :updateDate WHERE cp.user.id = :userId AND cp.isPrimary = true")
    int updateDateFormat(@Param("userId") Long userId, 
                        @Param("dateFormat") String dateFormat,
                        @Param("updateDate") LocalDateTime updateDate);

    /**
     * Update time format preference
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET cp.timeFormat = :timeFormat, cp.updatedDate = :updateDate WHERE cp.user.id = :userId AND cp.isPrimary = true")
    int updateTimeFormat(@Param("userId") Long userId, 
                        @Param("timeFormat") String timeFormat,
                        @Param("updateDate") LocalDateTime updateDate);

    /**
     * Find preferences by locale
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.locale = :locale")
    List<CurrencyPreference> findByLocale(@Param("locale") String locale);

    /**
     * Count users by currency
     */
    @Query("SELECT cp.currencyCode, COUNT(cp) FROM CurrencyPreference cp WHERE cp.isPrimary = true GROUP BY cp.currencyCode ORDER BY COUNT(cp) DESC")
    List<Object[]> countUsersByCurrency();

    /**
     * Count users by locale
     */
    @Query("SELECT cp.locale, COUNT(cp) FROM CurrencyPreference cp WHERE cp.isPrimary = true GROUP BY cp.locale ORDER BY COUNT(cp) DESC")
    List<Object[]> countUsersByLocale();

    /**
     * Find users with specific date format
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.dateFormat = :dateFormat")
    List<CurrencyPreference> findByDateFormat(@Param("dateFormat") String dateFormat);

    /**
     * Find users with specific time format
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.timeFormat = :timeFormat")
    List<CurrencyPreference> findByTimeFormat(@Param("timeFormat") String timeFormat);

    /**
     * Delete all preferences for a user
     */
    @Modifying
    @Query("DELETE FROM CurrencyPreference cp WHERE cp.user.id = :userId")
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * Delete specific currency preference for user
     */
    @Modifying
    @Query("DELETE FROM CurrencyPreference cp WHERE cp.user.id = :userId AND cp.currencyCode = :currencyCode AND cp.isPrimary = false")
    int deleteNonPrimaryCurrency(@Param("userId") Long userId, @Param("currencyCode") String currencyCode);

    /**
     * Find recently updated preferences
     */
    @Query("SELECT cp FROM CurrencyPreference cp WHERE cp.updatedDate >= :since ORDER BY cp.updatedDate DESC")
    List<CurrencyPreference> findRecentlyUpdated(@Param("since") LocalDateTime since);

    /**
     * Get currency preference statistics
     */
    @Query("SELECT " +
           "COUNT(DISTINCT cp.user.id) as totalUsers, " +
           "COUNT(DISTINCT cp.currencyCode) as uniqueCurrencies, " +
           "COUNT(DISTINCT cp.locale) as uniqueLocales " +
           "FROM CurrencyPreference cp WHERE cp.isPrimary = true")
    List<Object[]> getPreferenceStatistics();

    /**
     * Find preferences with full user details
     */
    @Query("SELECT cp FROM CurrencyPreference cp JOIN FETCH cp.user u WHERE cp.user.id = :userId")
    List<CurrencyPreference> findByUserIdWithUserDetails(@Param("userId") Long userId);

    /**
     * Check if user has any currency preferences
     */
    @Query("SELECT COUNT(cp) > 0 FROM CurrencyPreference cp WHERE cp.user.id = :userId")
    boolean existsByUserId(@Param("userId") Long userId);

    /**
     * Find default currency for new users (most popular)
     */
    @Query("SELECT cp.currencyCode FROM CurrencyPreference cp WHERE cp.isPrimary = true GROUP BY cp.currencyCode ORDER BY COUNT(cp) DESC LIMIT 1")
    Optional<String> findMostPopularCurrency();

    /**
     * Update multiple preference fields at once
     */
    @Modifying
    @Query("UPDATE CurrencyPreference cp SET " +
           "cp.locale = COALESCE(:locale, cp.locale), " +
           "cp.dateFormat = COALESCE(:dateFormat, cp.dateFormat), " +
           "cp.timeFormat = COALESCE(:timeFormat, cp.timeFormat), " +
           "cp.updatedDate = :updateDate " +
           "WHERE cp.user.id = :userId AND cp.isPrimary = true")
    int updateMultiplePreferences(@Param("userId") Long userId,
                                 @Param("locale") String locale,
                                 @Param("dateFormat") String dateFormat,
                                 @Param("timeFormat") String timeFormat,
                                 @Param("updateDate") LocalDateTime updateDate);

    /**
     * Find users who need currency preference migration (no preferences set)
     */
    @Query("SELECT u.id FROM User u WHERE NOT EXISTS (SELECT 1 FROM CurrencyPreference cp WHERE cp.user.id = u.id)")
    List<Long> findUsersWithoutCurrencyPreferences();
}