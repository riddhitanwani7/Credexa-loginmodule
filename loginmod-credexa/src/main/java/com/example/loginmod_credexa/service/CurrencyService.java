package com.example.loginmod_credexa.service;

import com.example.loginmod_credexa.dto.CurrencyDto;
import com.example.loginmod_credexa.model.CurrencyPreference;
import com.example.loginmod_credexa.model.User;
import com.example.loginmod_credexa.repository.CurrencyPreferenceRepository;
import com.example.loginmod_credexa.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Currency Management Service
 * Handles currency formatting, preferences, and localization
 */
@Service
@Transactional
public class CurrencyService {

    private static final Logger logger = LoggerFactory.getLogger(CurrencyService.class);

    @Autowired
    private CurrencyPreferenceRepository currencyPreferenceRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${currency.default}")
    private String defaultCurrency;

    // Supported currencies configuration
    private final Map<String, CurrencyConfig> supportedCurrencies;

    public CurrencyService() {
        supportedCurrencies = initializeSupportedCurrencies();
    }

    /**
     * Format amount according to currency and locale
     */
    public CurrencyDto.FormatResponse formatAmount(CurrencyDto.FormatRequest request) {
        try {
            String currencyCode = request.getCurrencyCode() != null ? 
                request.getCurrencyCode().toUpperCase() : defaultCurrency;
            String locale = request.getLocale() != null ? request.getLocale() : "en_IN";

            CurrencyConfig config = supportedCurrencies.get(currencyCode);
            if (config == null) {
                throw new IllegalArgumentException("Unsupported currency: " + currencyCode);
            }

            // Round amount to appropriate decimal places
            BigDecimal roundedAmount = request.getAmount().setScale(config.decimalPlaces, RoundingMode.HALF_UP);

            // Format amount based on locale and currency
            String formattedAmount = formatAmountWithLocale(roundedAmount, currencyCode, locale, config);

            // Create currency info
            CurrencyDto.CurrencyInfo currencyInfo = new CurrencyDto.CurrencyInfo(
                currencyCode, config.name, config.symbol, config.decimalPlaces);

            CurrencyDto.FormatResponse response = new CurrencyDto.FormatResponse(
                formattedAmount, roundedAmount, currencyInfo);
            response.setLocale(locale);

            logger.debug("Formatted amount {} {} as {} for locale {}", 
                        request.getAmount(), currencyCode, formattedAmount, locale);

            return response;

        } catch (Exception e) {
            logger.error("Error formatting amount: {} {}", request.getAmount(), request.getCurrencyCode(), e);
            throw new RuntimeException("Currency formatting failed", e);
        }
    }

    /**
     * Get supported currencies
     */
    @Transactional(readOnly = true)
    public CurrencyDto.SupportedCurrenciesResponse getSupportedCurrencies() {
        List<CurrencyDto.CurrencyInfo> currencies = supportedCurrencies.entrySet().stream()
                .map(entry -> {
                    CurrencyConfig config = entry.getValue();
                    CurrencyDto.CurrencyInfo info = new CurrencyDto.CurrencyInfo(
                        entry.getKey(), config.name, config.symbol, config.decimalPlaces);
                    info.setDisplayName(config.displayName);
                    info.setDefault(entry.getKey().equals(defaultCurrency));
                    return info;
                })
                .sorted((a, b) -> {
                    if (a.isDefault()) return -1;
                    if (b.isDefault()) return 1;
                    return a.getCode().compareTo(b.getCode());
                })
                .collect(Collectors.toList());

        return new CurrencyDto.SupportedCurrenciesResponse(currencies, defaultCurrency);
    }

    /**
     * Get user's currency preferences
     */
    @Transactional(readOnly = true)
    public CurrencyDto.UserPreferencesResponse getUserPreferences(Long userId) {
        try {
            List<CurrencyPreference> preferences = currencyPreferenceRepository.findByUserId(userId);
            
            if (preferences.isEmpty()) {
                return new CurrencyDto.UserPreferencesResponse();
            }

            CurrencyPreference primary = preferences.stream()
                    .filter(p -> Boolean.TRUE.equals(p.getIsPrimary()))
                    .findFirst()
                    .orElse(preferences.get(0));

            List<CurrencyDto.CurrencyPreference> allPreferences = preferences.stream()
                    .map(this::mapToDto)
                    .collect(Collectors.toList());

            CurrencyDto.UserPreferencesResponse response = new CurrencyDto.UserPreferencesResponse(
                mapToDto(primary), allPreferences);
            response.setSuccess(true);

            return response;

        } catch (Exception e) {
            logger.error("Error getting user preferences for user ID: {}", userId, e);
            CurrencyDto.UserPreferencesResponse response = new CurrencyDto.UserPreferencesResponse();
            response.setSuccess(false);
            response.setMessage("Failed to retrieve currency preferences");
            return response;
        }
    }

    /**
     * Update user's currency preference
     */
    public CurrencyDto.UserPreferencesResponse updateUserPreference(Long userId, 
                                                                   CurrencyDto.PreferenceUpdateRequest request) {
        try {
            // Validate currency code
            if (!supportedCurrencies.containsKey(request.getCurrencyCode().toUpperCase())) {
                CurrencyDto.UserPreferencesResponse response = new CurrencyDto.UserPreferencesResponse();
                response.setSuccess(false);
                response.setMessage("Unsupported currency: " + request.getCurrencyCode());
                return response;
            }

            // Find user
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // If setting as primary, reset other primary preferences
            if (request.isPrimary()) {
                currencyPreferenceRepository.resetPrimaryCurrency(userId, LocalDateTime.now());
            }

            // Find existing preference or create new one
            CurrencyPreference preference = currencyPreferenceRepository
                    .findByUserIdAndCurrencyCode(userId, request.getCurrencyCode().toUpperCase())
                    .orElse(new CurrencyPreference());

            // Update preference
            preference.setUser(user);
            preference.setCurrencyCode(request.getCurrencyCode().toUpperCase());
            preference.setIsPrimary(request.isPrimary());
            
            if (request.getLocale() != null) {
                preference.setLocale(request.getLocale());
            }
            if (request.getDateFormat() != null) {
                preference.setDateFormat(request.getDateFormat());
            }
            if (request.getTimeFormat() != null) {
                preference.setTimeFormat(request.getTimeFormat());
            }

            // Save preference
            preference = currencyPreferenceRepository.save(preference);

            logger.info("Updated currency preference for user {} to {}", userId, request.getCurrencyCode());

            // Return updated preferences
            return getUserPreferences(userId);

        } catch (Exception e) {
            logger.error("Error updating currency preference for user {}", userId, e);
            CurrencyDto.UserPreferencesResponse response = new CurrencyDto.UserPreferencesResponse();
            response.setSuccess(false);
            response.setMessage("Failed to update currency preference: " + e.getMessage());
            return response;
        }
    }

    /**
     * Format amount using user's preferred currency and locale
     */
    @Transactional(readOnly = true)
    public CurrencyDto.FormatResponse formatAmountForUser(Long userId, BigDecimal amount) {
        try {
            CurrencyPreference userPreference = currencyPreferenceRepository.findPrimaryByUserId(userId)
                    .orElse(null);

            String currencyCode = defaultCurrency;
            String locale = "en_IN";

            if (userPreference != null) {
                currencyCode = userPreference.getCurrencyCode();
                locale = userPreference.getLocale();
            }

            CurrencyDto.FormatRequest request = new CurrencyDto.FormatRequest(amount, currencyCode);
            request.setLocale(locale);

            return formatAmount(request);

        } catch (Exception e) {
            logger.error("Error formatting amount for user {}", userId, e);
            throw new RuntimeException("Failed to format amount for user", e);
        }
    }

    /**
     * Get currency statistics (admin function)
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getCurrencyStatistics() {
        try {
            Map<String, Object> stats = new HashMap<>();
            
            // Count users by currency
            List<Object[]> currencyStats = currencyPreferenceRepository.countUsersByCurrency();
            Map<String, Long> currencyUsage = currencyStats.stream()
                    .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]
                    ));

            // Count users by locale
            List<Object[]> localeStats = currencyPreferenceRepository.countUsersByLocale();
            Map<String, Long> localeUsage = localeStats.stream()
                    .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]
                    ));

            // Get preference statistics
            List<Object[]> prefStats = currencyPreferenceRepository.getPreferenceStatistics();
            
            stats.put("currencyUsage", currencyUsage);
            stats.put("localeUsage", localeUsage);
            
            if (!prefStats.isEmpty()) {
                Object[] prefData = prefStats.get(0);
                stats.put("totalUsers", prefData[0]);
                stats.put("uniqueCurrencies", prefData[1]);
                stats.put("uniqueLocales", prefData[2]);
            }

            stats.put("supportedCurrencies", supportedCurrencies.size());
            stats.put("defaultCurrency", defaultCurrency);

            return stats;

        } catch (Exception e) {
            logger.error("Error getting currency statistics", e);
            throw new RuntimeException("Failed to get currency statistics", e);
        }
    }

    /**
     * Create default currency preference for new user
     */
    public void createDefaultPreference(User user, String currencyCode, String locale) {
        try {
            // Check if user already has preferences
            if (currencyPreferenceRepository.existsByUserId(user.getId())) {
                logger.debug("User {} already has currency preferences", user.getUsername());
                return;
            }

            String finalCurrencyCode = currencyCode != null ? currencyCode.toUpperCase() : defaultCurrency;
            String finalLocale = locale != null ? locale : "en_IN";

            // Validate currency
            if (!supportedCurrencies.containsKey(finalCurrencyCode)) {
                finalCurrencyCode = defaultCurrency;
            }

            CurrencyPreference preference = new CurrencyPreference();
            preference.setUser(user);
            preference.setCurrencyCode(finalCurrencyCode);
            preference.setLocale(finalLocale);
            preference.setIsPrimary(true);
            preference.setDateFormat("dd/MM/yyyy");
            preference.setTimeFormat("24h");

            currencyPreferenceRepository.save(preference);

            logger.info("Created default currency preference for user {}: {} ({})", 
                       user.getUsername(), finalCurrencyCode, finalLocale);

        } catch (Exception e) {
            logger.error("Error creating default preference for user {}", user.getUsername(), e);
        }
    }

    /**
     * Map CurrencyPreference entity to DTO
     */
    private CurrencyDto.CurrencyPreference mapToDto(CurrencyPreference entity) {
        CurrencyDto.CurrencyPreference dto = new CurrencyDto.CurrencyPreference();
        dto.setId(entity.getId());
        dto.setLocale(entity.getLocale());
        dto.setDateFormat(entity.getDateFormat());
        dto.setTimeFormat(entity.getTimeFormat());
        dto.setPrimary(Boolean.TRUE.equals(entity.getIsPrimary()));
        dto.setCreatedDate(entity.getCreatedDate());
        dto.setUpdatedDate(entity.getUpdatedDate());

        // Set currency info
        CurrencyConfig config = supportedCurrencies.get(entity.getCurrencyCode());
        if (config != null) {
            CurrencyDto.CurrencyInfo currencyInfo = new CurrencyDto.CurrencyInfo(
                entity.getCurrencyCode(), config.name, config.symbol, config.decimalPlaces);
            currencyInfo.setDisplayName(config.displayName);
            dto.setCurrency(currencyInfo);
        }

        return dto;
    }

    /**
     * Format amount with locale-specific formatting
     */
    private String formatAmountWithLocale(BigDecimal amount, String currencyCode, 
                                        String localeStr, CurrencyConfig config) {
        try {
            Locale locale = parseLocale(localeStr);
            Currency currency = Currency.getInstance(currencyCode);
            
            NumberFormat formatter = NumberFormat.getCurrencyInstance(locale);
            formatter.setCurrency(currency);
            formatter.setMaximumFractionDigits(config.decimalPlaces);
            formatter.setMinimumFractionDigits(config.decimalPlaces);

            return formatter.format(amount);

        } catch (Exception e) {
            logger.debug("Error with locale-specific formatting, falling back to simple format", e);
            return formatAmountSimple(amount, config);
        }
    }

    /**
     * Simple amount formatting (fallback)
     */
    private String formatAmountSimple(BigDecimal amount, CurrencyConfig config) {
        String pattern = "%." + config.decimalPlaces + "f";
        return config.symbol + String.format(pattern, amount);
    }

    /**
     * Parse locale string to Locale object
     */
    private Locale parseLocale(String localeStr) {
        if (localeStr == null || localeStr.isEmpty()) {
            return Locale.getDefault();
        }

        String[] parts = localeStr.split("_");
        if (parts.length == 2) {
            return new Locale(parts[0], parts[1]);
        } else {
            return new Locale(parts[0]);
        }
    }

    /**
     * Initialize supported currencies configuration
     */
    private Map<String, CurrencyConfig> initializeSupportedCurrencies() {
        Map<String, CurrencyConfig> currencies = new HashMap<>();

        currencies.put("INR", new CurrencyConfig("INR", "Indian Rupee", "₹", 2, "Indian Rupee (INR)"));
        currencies.put("JPY", new CurrencyConfig("JPY", "Japanese Yen", "¥", 0, "Japanese Yen (JPY)"));
        currencies.put("KWD", new CurrencyConfig("KWD", "Kuwaiti Dinar", "د.ك", 3, "Kuwaiti Dinar (KWD)"));
        currencies.put("USD", new CurrencyConfig("USD", "US Dollar", "$", 2, "US Dollar (USD)"));
        currencies.put("EUR", new CurrencyConfig("EUR", "Euro", "€", 2, "Euro (EUR)"));
        currencies.put("GBP", new CurrencyConfig("GBP", "British Pound", "£", 2, "British Pound (GBP)"));

        return currencies;
    }

    /**
     * Currency configuration class
     */
    private static class CurrencyConfig {
        final String code;
        final String name;
        final String symbol;
        final int decimalPlaces;
        final String displayName;

        CurrencyConfig(String code, String name, String symbol, int decimalPlaces, String displayName) {
            this.code = code;
            this.name = name;
            this.symbol = symbol;
            this.decimalPlaces = decimalPlaces;
            this.displayName = displayName;
        }
    }

    /**
     * Validate currency code
     */
    public boolean isValidCurrencyCode(String currencyCode) {
        return currencyCode != null && supportedCurrencies.containsKey(currencyCode.toUpperCase());
    }

    /**
     * Get currency decimal places
     */
    public int getCurrencyDecimalPlaces(String currencyCode) {
        CurrencyConfig config = supportedCurrencies.get(currencyCode.toUpperCase());
        return config != null ? config.decimalPlaces : 2;
    }

    /**
     * Get currency symbol
     */
    public String getCurrencySymbol(String currencyCode) {
        CurrencyConfig config = supportedCurrencies.get(currencyCode.toUpperCase());
        return config != null ? config.symbol : currencyCode;
    }

    /**
     * Convert amount between currencies (placeholder for future enhancement)
     */
    public CurrencyDto.ConversionResponse convertAmount(CurrencyDto.ConversionRequest request) {
        // This is a placeholder implementation
        // In a real banking application, this would integrate with exchange rate services
        throw new UnsupportedOperationException("Currency conversion not yet implemented");
    }

    /**
     * Batch format amounts for multiple currencies
     */
    public List<CurrencyDto.FormatResponse> formatMultipleAmounts(List<CurrencyDto.FormatRequest> requests) {
        return requests.stream()
                .map(this::formatAmount)
                .collect(Collectors.toList());
    }
}