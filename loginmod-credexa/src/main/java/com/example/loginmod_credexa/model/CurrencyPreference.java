package com.example.loginmod_credexa.model;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * CurrencyPreference entity for storing user's currency and localization preferences
 * Supports multiple currencies with different decimal places and formatting
 */
@Entity
@Table(name = "currency_preferences", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "is_primary"}))
@EntityListeners(AuditingEntityListener.class)
public class CurrencyPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "currency_code", nullable = false, length = 3)
    @NotBlank(message = "Currency code is required")
    @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currencyCode = "INR";

    @Column(name = "is_primary")
    private Boolean isPrimary = true;

    @Column(name = "date_format", length = 20)
    private String dateFormat = "dd/MM/yyyy";

    @Column(name = "time_format", length = 10)
    private String timeFormat = "24h";

    @Column(name = "locale", length = 10)
    private String locale = "en_IN";

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "updated_date")
    private LocalDateTime updatedDate;

    // Constructors
    public CurrencyPreference() {}

    public CurrencyPreference(User user, String currencyCode) {
        this.user = user;
        this.currencyCode = currencyCode;
        this.isPrimary = true;
    }

    public CurrencyPreference(User user, String currencyCode, String locale, 
                            String dateFormat, String timeFormat) {
        this.user = user;
        this.currencyCode = currencyCode;
        this.locale = locale;
        this.dateFormat = dateFormat;
        this.timeFormat = timeFormat;
        this.isPrimary = true;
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

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public String getTimeFormat() {
        return timeFormat;
    }

    public void setTimeFormat(String timeFormat) {
        this.timeFormat = timeFormat;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }

    // Utility methods
    public int getDecimalPlaces() {
        return switch (currencyCode.toUpperCase()) {
            case "JPY" -> 0;
            case "KWD" -> 3;
            case "INR", "USD", "EUR", "GBP" -> 2;
            default -> 2;
        };
    }

    public String getCurrencySymbol() {
        return switch (currencyCode.toUpperCase()) {
            case "JPY" -> "¥";
            case "KWD" -> "د.ك";
            case "INR" -> "₹";
            case "USD" -> "$";
            case "EUR" -> "€";
            case "GBP" -> "£";
            default -> currencyCode;
        };
    }

    public boolean isRightToLeft() {
        return "ar_KW".equals(locale);
    }

    public boolean is24HourFormat() {
        return "24h".equals(timeFormat);
    }

    public String getLanguageCode() {
        if (locale == null) return "en";
        return locale.substring(0, 2);
    }

    public String getCountryCode() {
        if (locale == null || locale.length() < 5) return "IN";
        return locale.substring(3);
    }

    // PrePersist and PreUpdate callbacks
    @PrePersist
    protected void onCreate() {
        if (createdDate == null) {
            createdDate = LocalDateTime.now();
        }
        if (updatedDate == null) {
            updatedDate = LocalDateTime.now();
        }
        // Ensure currency code is uppercase
        if (currencyCode != null) {
            currencyCode = currencyCode.toUpperCase();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedDate = LocalDateTime.now();
        // Ensure currency code is uppercase
        if (currencyCode != null) {
            currencyCode = currencyCode.toUpperCase();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CurrencyPreference that = (CurrencyPreference) o;
        return Objects.equals(id, that.id) && 
               Objects.equals(user, that.user) && 
               Objects.equals(currencyCode, that.currencyCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, user, currencyCode);
    }

    @Override
    public String toString() {
        return "CurrencyPreference{" +
                "id=" + id +
                ", userId=" + (user != null ? user.getId() : null) +
                ", currencyCode='" + currencyCode + '\'' +
                ", isPrimary=" + isPrimary +
                ", locale='" + locale + '\'' +
                ", dateFormat='" + dateFormat + '\'' +
                ", timeFormat='" + timeFormat + '\'' +
                ", createdDate=" + createdDate +
                '}';
    }

    // Enum for supported currencies
    public enum SupportedCurrency {
        INR("₹", 2, "en_IN"),
        JPY("¥", 0, "ja_JP"),
        KWD("د.ك", 3, "ar_KW"),
        USD("$", 2, "en_US"),
        EUR("€", 2, "en_US"),
        GBP("£", 2, "en_GB");

        private final String symbol;
        private final int decimalPlaces;
        private final String defaultLocale;

        SupportedCurrency(String symbol, int decimalPlaces, String defaultLocale) {
            this.symbol = symbol;
            this.decimalPlaces = decimalPlaces;
            this.defaultLocale = defaultLocale;
        }

        public String getSymbol() {
            return symbol;
        }

        public int getDecimalPlaces() {
            return decimalPlaces;
        }

        public String getDefaultLocale() {
            return defaultLocale;
        }
    }
}