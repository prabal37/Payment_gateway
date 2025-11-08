package com.paymentgateway.shared.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TokenizationVaultService - Secures sensitive payment card data through tokenization.
 * Target latency: 20-40ms
 *
 * Provides:
 * - Card tokenization (replaces card data with token)
 * - Token storage and retrieval
 * - Card masking (last 4 digits)
 *
 * In production, this would integrate with an external tokenization provider
 * like AWS Payment Cryptography or HSM-backed vault.
 */
@Slf4j
@Service
public class TokenizationVaultService {

    // In-memory token store (production: use Redis, AWS Secrets Manager, etc.)
    private final ConcurrentHashMap<String, TokenizedCard> tokenStore = new ConcurrentHashMap<>();

    /**
     * Tokenizes a card number
     * @param cardNumber Full card number
     * @param cardholderName Cardholder name
     * @return Token representing the card
     */
    public String tokenizeCard(String cardNumber, String cardholderName) {
        long startTime = System.currentTimeMillis();

        try {
            // Create token from card number hash
            String token = generateToken(cardNumber);

            // Store card data securely (encrypted in production)
            TokenizedCard card = TokenizedCard.builder()
                    .token(token)
                    .cardNumber(encryptData(cardNumber))
                    .cardLastFour(getLastFour(cardNumber))
                    .cardholderName(cardholderName)
                    .createdAt(System.currentTimeMillis())
                    .expiresAt(System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000)) // 1 year
                    .build();

            tokenStore.put(token, card);

            long duration = System.currentTimeMillis() - startTime;
            if (duration > 40) {
                log.warn("Tokenization service exceeded SLA: {}ms", duration);
            }

            log.debug("Card tokenized successfully: {}", token);
            return token;

        } catch (Exception e) {
            log.error("Error tokenizing card", e);
            throw new RuntimeException("Tokenization failed", e);
        }
    }

    /**
     * Retrieves tokenized card details
     * @param token Token to retrieve
     * @return TokenizedCard if found, null otherwise
     */
    public TokenizedCard getTokenizedCard(String token) {
        TokenizedCard card = tokenStore.get(token);

        if (card != null && isTokenExpired(card)) {
            tokenStore.remove(token);
            return null;
        }

        return card;
    }

    /**
     * Detokenizes (retrieves original card number)
     * Should only be used in secure, audited contexts
     */
    public String detokenizeCard(String token) {
        TokenizedCard card = getTokenizedCard(token);
        if (card != null) {
            try {
                return decryptData(card.getCardNumber());
            } catch (Exception e) {
                log.error("Error detokenizing card", e);
            }
        }
        return null;
    }

    /**
     * Gets masked card number (last 4 digits only)
     */
    public String getMaskedCardNumber(String token) {
        TokenizedCard card = getTokenizedCard(token);
        return card != null ? "****-****-****-" + card.getCardLastFour() : null;
    }

    /**
     * Generates a token from card number
     */
    private String generateToken(String cardNumber) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(cardNumber.getBytes());
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        return "token_" + token;
    }

    /**
     * Encrypts sensitive data (simplified - use proper encryption in production)
     */
    private String encryptData(String data) {
        // In production: use AES encryption with proper key management
        return Base64.getEncoder().encodeToString(data.getBytes());
    }

    /**
     * Decrypts sensitive data
     */
    private String decryptData(String encryptedData) {
        // In production: use AES decryption with proper key management
        return new String(Base64.getDecoder().decode(encryptedData));
    }

    /**
     * Extracts last 4 digits of card number
     */
    private String getLastFour(String cardNumber) {
        if (cardNumber.length() >= 4) {
            return cardNumber.substring(cardNumber.length() - 4);
        }
        return cardNumber;
    }

    /**
     * Checks if token has expired
     */
    private boolean isTokenExpired(TokenizedCard card) {
        return System.currentTimeMillis() > card.getExpiresAt();
    }

    /**
     * Inner class representing a tokenized card
     */
    public static class TokenizedCard {
        private String token;
        private String cardNumber; // Encrypted
        private String cardLastFour;
        private String cardholderName;
        private long createdAt;
        private long expiresAt;

        public TokenizedCard() {}

        public TokenizedCard(String token, String cardNumber, String cardLastFour,
                            String cardholderName, long createdAt, long expiresAt) {
            this.token = token;
            this.cardNumber = cardNumber;
            this.cardLastFour = cardLastFour;
            this.cardholderName = cardholderName;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }

        public static TokenizedCardBuilder builder() {
            return new TokenizedCardBuilder();
        }

        // Getters
        public String getToken() { return token; }
        public String getCardNumber() { return cardNumber; }
        public String getCardLastFour() { return cardLastFour; }
        public String getCardholderName() { return cardholderName; }
        public long getCreatedAt() { return createdAt; }
        public long getExpiresAt() { return expiresAt; }

        // Builder
        public static class TokenizedCardBuilder {
            private String token;
            private String cardNumber;
            private String cardLastFour;
            private String cardholderName;
            private long createdAt;
            private long expiresAt;

            public TokenizedCardBuilder token(String token) {
                this.token = token;
                return this;
            }

            public TokenizedCardBuilder cardNumber(String cardNumber) {
                this.cardNumber = cardNumber;
                return this;
            }

            public TokenizedCardBuilder cardLastFour(String cardLastFour) {
                this.cardLastFour = cardLastFour;
                return this;
            }

            public TokenizedCardBuilder cardholderName(String cardholderName) {
                this.cardholderName = cardholderName;
                return this;
            }

            public TokenizedCardBuilder createdAt(long createdAt) {
                this.createdAt = createdAt;
                return this;
            }

            public TokenizedCardBuilder expiresAt(long expiresAt) {
                this.expiresAt = expiresAt;
                return this;
            }

            public TokenizedCard build() {
                return new TokenizedCard(token, cardNumber, cardLastFour, cardholderName, createdAt, expiresAt);
            }
        }
    }
}
