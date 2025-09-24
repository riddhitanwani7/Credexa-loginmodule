package com.example.loginmod_credexa.controller;



import com.example.loginmod_credexa.dto.CurrencyDto;
import com.example.loginmod_credexa.service.CurrencyService;
import com.example.loginmod_credexa.service.UserDetailsServiceImpl;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Currency Management Controller
 * Handles currency formatting, preferences, and related operations
 */
@RestController
@RequestMapping("/currency")
@CrossOrigin(origins = {"${security.allowed-origins}"})
public class CurrencyController {

    private static final Logger logger = LoggerFactory.getLogger(CurrencyController.class);

    @Autowired
    private CurrencyService currencyService;

    /**
     * Get supported currencies
     * GET /cdx-api/currency/supported
     */
    @GetMapping("/supported")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<CurrencyDto.SupportedCurrenciesResponse> getSupportedCurrencies() {
        try {
            CurrencyDto.SupportedCurrenciesResponse response = currencyService.getSupportedCurrencies();
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting supported currencies", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Format amount with specified currency
     * POST /cdx-api/currency/format
     */
    @PostMapping("/format")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<CurrencyDto.FormatResponse> formatAmount(
            @Valid @RequestBody CurrencyDto.FormatRequest request,
            BindingResult bindingResult) {
        try {
            // Check validation errors
            if (bindingResult.hasErrors()) {
                logger.warn("Currency format validation errors: {}", 
                           bindingResult.getFieldErrors().stream()
                                   .map(error -> error.getDefaultMessage())
                                   .collect(Collectors.toList()));
                return ResponseEntity.badRequest().build();
            }

            CurrencyDto.FormatResponse response = currencyService.formatAmount(request);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Invalid currency format request: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            logger.error("Error formatting currency amount", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Format multiple amounts
     * POST /cdx-api/currency/format-batch
     */
    @PostMapping("/format-batch")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<List<CurrencyDto.FormatResponse>> formatMultipleAmounts(
            @Valid @RequestBody List<CurrencyDto.FormatRequest> requests) {
        try {
            List<CurrencyDto.FormatResponse> responses = currencyService.formatMultipleAmounts(requests);
            return ResponseEntity.ok(responses);

        } catch (Exception e) {
            logger.error("Error formatting multiple currency amounts", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get user's currency preferences
     * GET /cdx-api/currency/preferences
     */
    @GetMapping("/preferences")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<CurrencyDto.UserPreferencesResponse> getUserPreferences(
            Authentication authentication) {
        try {
            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            CurrencyDto.UserPreferencesResponse response = currencyService.getUserPreferences(userId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting user currency preferences", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Update user's currency preference
     * PUT /cdx-api/currency/preferences
     */
    @PutMapping("/preferences")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<CurrencyDto.UserPreferencesResponse> updateUserPreferences(
            @Valid @RequestBody CurrencyDto.PreferenceUpdateRequest request,
            BindingResult bindingResult,
            Authentication authentication) {
        try {
            // Check validation errors
            if (bindingResult.hasErrors()) {
                List<String> errors = bindingResult.getFieldErrors().stream()
                        .map(error -> error.getDefaultMessage())
                        .collect(Collectors.toList());
                
                logger.warn("Currency preference validation errors: {}", errors);
                
                CurrencyDto.UserPreferencesResponse errorResponse = new CurrencyDto.UserPreferencesResponse();
                errorResponse.setSuccess(false);
                errorResponse.setMessage("Validation failed: " + String.join(", ", errors));
                
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                CurrencyDto.UserPreferencesResponse errorResponse = new CurrencyDto.UserPreferencesResponse();
                errorResponse.setSuccess(false);
                errorResponse.setMessage("User authentication required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
            }

            CurrencyDto.UserPreferencesResponse response = currencyService.updateUserPreference(userId, request);
            
            if (response.isSuccess()) {
                logger.info("Updated currency preferences for user ID: {} to {}", userId, request.getCurrencyCode());
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            logger.error("Error updating user currency preferences", e);
            
            CurrencyDto.UserPreferencesResponse errorResponse = new CurrencyDto.UserPreferencesResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Failed to update currency preferences");
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Format amount using user's preferred currency
     * POST /cdx-api/currency/format-user
     */
    @PostMapping("/format-user")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<CurrencyDto.FormatResponse> formatAmountForUser(
            @RequestBody Map<String, Object> request,
            Authentication authentication) {
        try {
            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            // Extract amount from request
            Object amountObj = request.get("amount");
            if (amountObj == null) {
                return ResponseEntity.badRequest().build();
            }

            java.math.BigDecimal amount;
            if (amountObj instanceof Number) {
                amount = java.math.BigDecimal.valueOf(((Number) amountObj).doubleValue());
            } else {
                amount = new java.math.BigDecimal(amountObj.toString());
            }

            CurrencyDto.FormatResponse response = currencyService.formatAmountForUser(userId, amount);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error formatting amount for user", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get currency statistics (Admin only)
     * GET /cdx-api/currency/statistics
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getCurrencyStatistics() {
        try {
            Map<String, Object> statistics = currencyService.getCurrencyStatistics();
            return ResponseEntity.ok(statistics);

        } catch (Exception e) {
            logger.error("Error getting currency statistics", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Validate currency code
     * GET /cdx-api/currency/validate/{currencyCode}
     */
    @GetMapping("/validate/{currencyCode}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> validateCurrency(@PathVariable String currencyCode) {
        try {
            boolean isValid = currencyService.isValidCurrencyCode(currencyCode);
            
            Map<String, Object> response = new HashMap<>();
            response.put("currencyCode", currencyCode.toUpperCase());
            response.put("valid", isValid);
            
            if (isValid) {
                response.put("decimalPlaces", currencyService.getCurrencyDecimalPlaces(currencyCode));
                response.put("symbol", currencyService.getCurrencySymbol(currencyCode));
            }
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error validating currency code: {}", currencyCode, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get currency formatting info
     * GET /cdx-api/currency/info/{currencyCode}
     */
    @GetMapping("/info/{currencyCode}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getCurrencyInfo(@PathVariable String currencyCode) {
        try {
            String upperCurrencyCode = currencyCode.toUpperCase();
            
            if (!currencyService.isValidCurrencyCode(upperCurrencyCode)) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Invalid currency code: " + currencyCode);
                return ResponseEntity.badRequest().body(error);
            }

            Map<String, Object> info = new HashMap<>();
            info.put("code", upperCurrencyCode);
            info.put("decimalPlaces", currencyService.getCurrencyDecimalPlaces(upperCurrencyCode));
            info.put("symbol", currencyService.getCurrencySymbol(upperCurrencyCode));
            info.put("valid", true);
            
            return ResponseEntity.ok(info);

        } catch (Exception e) {
            logger.error("Error getting currency info for: {}", currencyCode, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Sample formatting endpoint for demonstration
     * GET /cdx-api/currency/samples
     */
    @GetMapping("/samples")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getCurrencyFormattingSamples() {
        try {
            Map<String, Object> samples = new HashMap<>();
            java.math.BigDecimal sampleAmount = new java.math.BigDecimal("1234.567");
            
            // Format sample amount in different currencies
            CurrencyDto.SupportedCurrenciesResponse supportedCurrencies = currencyService.getSupportedCurrencies();
            
            for (CurrencyDto.CurrencyInfo currency : supportedCurrencies.getCurrencies()) {
                CurrencyDto.FormatRequest request = new CurrencyDto.FormatRequest(sampleAmount, currency.getCode());
                CurrencyDto.FormatResponse response = currencyService.formatAmount(request);
                
                Map<String, Object> currencyInfo = new HashMap<>();
                currencyInfo.put("formatted", response.getFormattedAmount());
                currencyInfo.put("decimalPlaces", currency.getDecimalPlaces());
                currencyInfo.put("symbol", currency.getSymbol());
                
                samples.put(currency.getCode(), currencyInfo);
            }
            
            return ResponseEntity.ok(samples);

        } catch (Exception e) {
            logger.error("Error generating currency samples", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Extract user ID from authentication - THIS WAS MISSING IN YOUR CODE
     */
    private Long getCurrentUserId(Authentication authentication) {
        try {
            if (authentication != null && authentication.getPrincipal() instanceof UserDetailsServiceImpl.UserPrincipal) {
                UserDetailsServiceImpl.UserPrincipal userPrincipal = 
                    (UserDetailsServiceImpl.UserPrincipal) authentication.getPrincipal();
                return userPrincipal.getUserId();
            }
            return null;
        } catch (Exception e) {
            logger.debug("Error extracting user ID from authentication", e);
            return null;
        }
    }

    /**
     * Handle currency validation exceptions
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleCurrencyValidationException(IllegalArgumentException e) {
        logger.warn("Currency validation error: {}", e.getMessage());
        
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", e.getMessage());
        error.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handle general exceptions
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception e) {
        logger.error("Unhandled exception in CurrencyController", e);
        
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", "An unexpected error occurred");
        error.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}