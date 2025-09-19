package com.sap.commerce.tools;

import java.time.Instant;

/**
 * Class to store environment configuration for SAP Commerce Cloud OCC API
 */
public class Environment {
    private final String name;
    private final String baseUrl;
    private final String authUrl;
    private final String clientId;
    private final String clientSecret;
    
    private String accessToken;
    private String tokenType;
    private Instant expiresAt;
    
    /**
     * Constructor for Environment
     * 
     * @param name Environment name (e.g., "Development", "Production")
     * @param baseUrl Base URL for OCC API
     * @param authUrl Authentication URL for OAuth tokens
     * @param clientId OAuth client ID
     * @param clientSecret OAuth client secret
     */
    public Environment(String name, String baseUrl, String authUrl, String clientId, String clientSecret) {
        this.name = name;
        this.baseUrl = baseUrl;
        this.authUrl = authUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }
    
    // Getters
    
    public String getName() {
        return name;
    }
    
    public String getBaseUrl() {
        return baseUrl;
    }
    
    public String getAuthUrl() {
        return authUrl;
    }
    
    public String getClientId() {
        return clientId;
    }
    
    public String getClientSecret() {
        return clientSecret;
    }
    
    public String getAccessToken() {
        return accessToken;
    }
    
    public String getTokenType() {
        return tokenType;
    }
    
    public Instant getExpiresAt() {
        return expiresAt;
    }
    
    // Setters for authentication data
    
    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
    
    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }
    
    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
    
    /**
     * Check if the access token is expired
     * 
     * @return true if token is expired or not set, false otherwise
     */
    public boolean isTokenExpired() {
        return accessToken == null || Instant.now().isAfter(expiresAt);
    }
    
    @Override
    public String toString() {
        return "Environment{" +
                "name='" + name + '\'' +
                ", baseUrl='" + baseUrl + '\'' +
                '}';
    }
}
