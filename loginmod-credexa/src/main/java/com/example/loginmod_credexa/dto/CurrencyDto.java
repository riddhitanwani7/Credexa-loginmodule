package com.example.loginmod_credexa.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data Transfer Objects for Currency endpoints
 */
public class CurrencyDto {

    /**
     * Currency formatting request
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FormatRequest {
        
        private BigDecimal amount;
        
        @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency code must be 3 uppercase letters")
        private String currencyCode;
        
        private String locale;

        // Constructors
        public FormatRequest() {}

        public FormatRequest(BigDecimal amount, String currencyCode) {
            this.amount = amount;
            this.currencyCode = currencyCode;
        }

        // Getters and Setters
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getCurrencyCode() { return currencyCode; }
        public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }
    }

    /**
     * Currency formatting response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FormatResponse {
        
        private String formattedAmount;
        private BigDecimal rawAmount;
        private CurrencyInfo currency;
        private String locale;

        // Constructors
        public FormatResponse() {}

        public FormatResponse(String formattedAmount, BigDecimal rawAmount, CurrencyInfo currency) {
            this.formattedAmount = formattedAmount;
            this.rawAmount = rawAmount;
            this.currency = currency;
        }

        // Getters and Setters
        public String getFormattedAmount() { return formattedAmount; }
        public void setFormattedAmount(String formattedAmount) { this.formattedAmount = formattedAmount; }

        public BigDecimal getRawAmount() { return rawAmount; }
        public void setRawAmount(BigDecimal rawAmount) { this.rawAmount = rawAmount; }

        public CurrencyInfo getCurrency() { return currency; }
        public void setCurrency(CurrencyInfo currency) { this.currency = currency; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }
    }

    /**
     * Currency information
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CurrencyInfo {
        
        private String code;
        private String name;
        private String symbol;
        private int decimalPlaces;
        private String displayName;
        private boolean isDefault;

        // Constructors
        public CurrencyInfo() {}

        public CurrencyInfo(String code, String name, String symbol, int decimalPlaces) {
            this.code = code;
            this.name = name;
            this.symbol = symbol;
            this.decimalPlaces = decimalPlaces;
        }

        // Getters and Setters
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getSymbol() { return symbol; }
        public void setSymbol(String symbol) { this.symbol = symbol; }

        public int getDecimalPlaces() { return decimalPlaces; }
        public void setDecimalPlaces(int decimalPlaces) { this.decimalPlaces = decimalPlaces; }

        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }

        public boolean isDefault() { return isDefault; }
        public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
    }

    /**
     * Supported currencies response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SupportedCurrenciesResponse {
        
        private List<CurrencyInfo> currencies;
        private String defaultCurrency;
        private int totalCount;

        // Constructors
        public SupportedCurrenciesResponse() {}

        public SupportedCurrenciesResponse(List<CurrencyInfo> currencies, String defaultCurrency) {
            this.currencies = currencies;
            this.defaultCurrency = defaultCurrency;
            this.totalCount = currencies != null ? currencies.size() : 0;
        }

        // Getters and Setters
        public List<CurrencyInfo> getCurrencies() { return currencies; }
        public void setCurrencies(List<CurrencyInfo> currencies) { 
            this.currencies = currencies;
            this.totalCount = currencies != null ? currencies.size() : 0;
        }

        public String getDefaultCurrency() { return defaultCurrency; }
        public void setDefaultCurrency(String defaultCurrency) { this.defaultCurrency = defaultCurrency; }

        public int getTotalCount() { return totalCount; }
        public void setTotalCount(int totalCount) { this.totalCount = totalCount; }
    }

    /**
     * Currency preference update request
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PreferenceUpdateRequest {
        
        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency code must be 3 uppercase letters")
        private String currencyCode;

        @Pattern(regexp = "^[a-z]{2}_[A-Z]{2}$", message = "Locale must be in format xx_XX (e.g., en_US)")
        private String locale;

        @Pattern(regexp = "^(dd/MM/yyyy|MM/dd/yyyy|yyyy-MM-dd)$", message = "Date format must be dd/MM/yyyy, MM/dd/yyyy, or yyyy-MM-dd")
        private String dateFormat;

        @Pattern(regexp = "^(12h|24h)$", message = "Time format must be 12h or 24h")
        private String timeFormat;

        private boolean isPrimary = true;

        // Constructors
        public PreferenceUpdateRequest() {}

        public PreferenceUpdateRequest(String currencyCode) {
            this.currencyCode = currencyCode;
        }

        // Getters and Setters
        public String getCurrencyCode() { return currencyCode; }
        public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }

        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

        public String getTimeFormat() { return timeFormat; }
        public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }

        public boolean isPrimary() { return isPrimary; }
        public void setPrimary(boolean isPrimary) { this.isPrimary = isPrimary; }
    }

    /**
     * User currency preferences response
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserPreferencesResponse {
        
        private CurrencyPreference primary;
        private List<CurrencyPreference> all;
        private boolean success;
        private String message;

        // Constructors
        public UserPreferencesResponse() {}

        public UserPreferencesResponse(CurrencyPreference primary, List<CurrencyPreference> all) {
            this.primary = primary;
            this.all = all;
            this.success = true;
        }

        // Getters and Setters
        public CurrencyPreference getPrimary() { return primary; }
        public void setPrimary(CurrencyPreference primary) { this.primary = primary; }

        public List<CurrencyPreference> getAll() { return all; }
        public void setAll(List<CurrencyPreference> all) { this.all = all; }

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    /**
     * Currency preference details
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CurrencyPreference {
        
        private Long id;
        private CurrencyInfo currency;
        private String locale;
        private String dateFormat;
        private String timeFormat;
        private boolean isPrimary;
        private java.time.LocalDateTime createdDate;
        private java.time.LocalDateTime updatedDate;

        // Constructors
        public CurrencyPreference() {}

        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public CurrencyInfo getCurrency() { return currency; }
        public void setCurrency(CurrencyInfo currency) { this.currency = currency; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }

        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

        public String getTimeFormat() { return timeFormat; }
        public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }

        public boolean isPrimary() { return isPrimary; }
        public void setPrimary(boolean isPrimary) { this.isPrimary = isPrimary; }

        public java.time.LocalDateTime getCreatedDate() { return createdDate; }
        public void setCreatedDate(java.time.LocalDateTime createdDate) { this.createdDate = createdDate; }

        public java.time.LocalDateTime getUpdatedDate() { return updatedDate; }
        public void setUpdatedDate(java.time.LocalDateTime updatedDate) { this.updatedDate = updatedDate; }
    }

    /**
     * Currency conversion request (for future enhancement)
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConversionRequest {
        
        private BigDecimal amount;
        private String fromCurrency;
        private String toCurrency;
        private java.time.LocalDate rateDate;

        // Constructors
        public ConversionRequest() {}

        public ConversionRequest(BigDecimal amount, String fromCurrency, String toCurrency) {
            this.amount = amount;
            this.fromCurrency = fromCurrency;
            this.toCurrency = toCurrency;
        }

        // Getters and Setters
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getFromCurrency() { return fromCurrency; }
        public void setFromCurrency(String fromCurrency) { this.fromCurrency = fromCurrency; }

        public String getToCurrency() { return toCurrency; }
        public void setToCurrency(String toCurrency) { this.toCurrency = toCurrency; }

        public java.time.LocalDate getRateDate() { return rateDate; }
        public void setRateDate(java.time.LocalDate rateDate) { this.rateDate = rateDate; }
    }

    /**
     * Currency conversion response (for future enhancement)
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConversionResponse {
        
        private BigDecimal originalAmount;
        private BigDecimal convertedAmount;
        private String fromCurrency;
        private String toCurrency;
        private BigDecimal exchangeRate;
        private java.time.LocalDateTime rateTimestamp;
        private String formattedOriginal;
        private String formattedConverted;

        // Constructors
        public ConversionResponse() {}

        // Getters and Setters
        public BigDecimal getOriginalAmount() { return originalAmount; }
        public void setOriginalAmount(BigDecimal originalAmount) { this.originalAmount = originalAmount; }

        public BigDecimal getConvertedAmount() { return convertedAmount; }
        public void setConvertedAmount(BigDecimal convertedAmount) { this.convertedAmount = convertedAmount; }

        public String getFromCurrency() { return fromCurrency; }
        public void setFromCurrency(String fromCurrency) { this.fromCurrency = fromCurrency; }

        public String getToCurrency() { return toCurrency; }
        public void setToCurrency(String toCurrency) { this.toCurrency = toCurrency; }

        public BigDecimal getExchangeRate() { return exchangeRate; }
        public void setExchangeRate(BigDecimal exchangeRate) { this.exchangeRate = exchangeRate; }

        public java.time.LocalDateTime getRateTimestamp() { return rateTimestamp; }
        public void setRateTimestamp(java.time.LocalDateTime rateTimestamp) { this.rateTimestamp = rateTimestamp; }

        public String getFormattedOriginal() { return formattedOriginal; }
        public void setFormattedOriginal(String formattedOriginal) { this.formattedOriginal = formattedOriginal; }

        public String getFormattedConverted() { return formattedConverted; }
        public void setFormattedConverted(String formattedConverted) { this.formattedConverted = formattedConverted; }
    }
}