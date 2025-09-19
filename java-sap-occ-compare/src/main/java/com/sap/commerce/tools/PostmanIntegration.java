package com.sap.commerce.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Integration with Postman collections and environments
 */
public class PostmanIntegration {
    private static final Logger logger = LoggerFactory.getLogger(PostmanIntegration.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Extract API endpoints from a Postman collection
     * 
     * @param collectionFile Path to the Postman collection file
     * @return List of API endpoints
     * @throws IOException If there is an error reading the file
     */
    public static List<String> extractEndpointsFromCollection(String collectionFile) throws IOException {
        logger.info("Extracting endpoints from Postman collection: {}", collectionFile);
        
        List<String> endpoints = new ArrayList<>();
        JsonNode collectionData = objectMapper.readTree(new File(collectionFile));
        
        // Process items in the collection
        JsonNode itemsNode = collectionData.get("item");
        if (itemsNode != null && itemsNode.isArray()) {
            processItems(itemsNode, endpoints);
        }
        
        logger.info("Extracted {} endpoints from collection", endpoints.size());
        return endpoints;
    }
    
    /**
     * Recursively process items in a Postman collection
     * 
     * @param items Items array from the collection
     * @param endpoints List to add extracted endpoints to
     */
    private static void processItems(JsonNode items, List<String> endpoints) {
        for (JsonNode item : items) {
            // Skip folders without requests
            if (!item.has("request")) {
                // Recursively process any folders (item groups)
                if (item.has("item") && item.get("item").isArray()) {
                    processItems(item.get("item"), endpoints);
                }
                continue;
            }
            
            JsonNode request = item.get("request");
            
            // Skip if no URL
            if (!request.has("url")) {
                continue;
            }
            
            JsonNode url = request.get("url");
            
            // Handle both string URLs and URL objects
            if (url.isTextual()) {
                // Try to extract the path part after the base URL
                String urlStr = url.asText();
                Pattern pattern = Pattern.compile("(?:https?://[^/]+)?(/[^?#]*)");
                Matcher matcher = pattern.matcher(urlStr);
                
                if (matcher.find()) {
                    String path = matcher.group(1);
                    if (path != null && !path.isEmpty()) {
                        path = path.startsWith("/") ? path.substring(1) : path;
                        endpoints.add(path);
                    }
                }
            } else if (url.isObject()) {
                // For URL objects with path components
                if (url.has("path") && url.get("path").isArray()) {
                    JsonNode pathArray = url.get("path");
                    List<String> pathSegments = new ArrayList<>();
                    
                    for (JsonNode segment : pathArray) {
                        String segmentStr = segment.asText();
                        if (segmentStr != null && !segmentStr.isEmpty()) {
                            pathSegments.add(segmentStr);
                        }
                    }
                    
                    if (!pathSegments.isEmpty()) {
                        endpoints.add(String.join("/", pathSegments));
                    }
                }
            }
        }
    }
    
    /**
     * Extract environment configuration from a Postman environment file
     * 
     * @param envFile Path to the Postman environment file
     * @return Environment object
     * @throws IOException If there is an error reading the file
     */
    public static Environment extractEnvironmentFromFile(String envFile) throws IOException {
        logger.info("Extracting environment from Postman environment file: {}", envFile);
        
        JsonNode envData = objectMapper.readTree(new File(envFile));
        
        String name = envData.has("name") ? envData.get("name").asText() : "Unknown Environment";
        
        // Map of expected keys to their possible variable names in Postman
        String[][] keyMappings = {
            {"base_url", "baseUrl", "base_url", "apiUrl", "api_url"},
            {"auth_url", "authUrl", "auth_url", "tokenUrl", "token_url"},
            {"client_id", "clientId", "client_id", "apiKey", "api_key"},
            {"client_secret", "clientSecret", "client_secret", "apiSecret", "api_secret"}
        };
        
        // Extract variables from environment
        String baseUrl = "";
        String authUrl = "";
        String clientId = "";
        String clientSecret = "";
        
        if (envData.has("values") && envData.get("values").isArray()) {
            JsonNode valuesArray = envData.get("values");
            
            for (JsonNode varNode : valuesArray) {
                if (varNode.has("key") && varNode.has("value")) {
                    String key = varNode.get("key").asText();
                    String value = varNode.get("value").asText();
                    
                    // Check for base URL
                    if (Arrays.asList(keyMappings[0]).contains(key)) {
                        baseUrl = value;
                    }
                    // Check for auth URL
                    else if (Arrays.asList(keyMappings[1]).contains(key)) {
                        authUrl = value;
                    }
                    // Check for client ID
                    else if (Arrays.asList(keyMappings[2]).contains(key)) {
                        clientId = value;
                    }
                    // Check for client secret
                    else if (Arrays.asList(keyMappings[3]).contains(key)) {
                        clientSecret = value;
                    }
                }
            }
        }
        
        return new Environment(name, baseUrl, authUrl, clientId, clientSecret);
    }
    
    /**
     * Generate a configuration file from Postman exports
     * 
     * @param collectionPath Path to the Postman collection file (optional)
     * @param envAPath Path to the Postman environment A file
     * @param envBPath Path to the Postman environment B file
     * @param outputPath Path to save the generated configuration file
     * @param ignoreFields List of fields to ignore in comparison (optional)
     * @throws IOException If there is an error reading or writing files
     */
    public static void generateConfigFromPostman(String collectionPath, String envAPath, 
            String envBPath, String outputPath, List<String> ignoreFields) throws IOException {
        
        // Extract environments
        Environment envA = extractEnvironmentFromFile(envAPath);
        Environment envB = extractEnvironmentFromFile(envBPath);
        
        // Create config object
        ObjectNode config = objectMapper.createObjectNode();
        
        // Add environment A
        ObjectNode envANode = objectMapper.createObjectNode();
        envANode.put("name", envA.getName());
        envANode.put("base_url", envA.getBaseUrl());
        envANode.put("auth_url", envA.getAuthUrl());
        envANode.put("client_id", envA.getClientId());
        envANode.put("client_secret", envA.getClientSecret());
        config.set("environment_a", envANode);
        
        // Add environment B
        ObjectNode envBNode = objectMapper.createObjectNode();
        envBNode.put("name", envB.getName());
        envBNode.put("base_url", envB.getBaseUrl());
        envBNode.put("auth_url", envB.getAuthUrl());
        envBNode.put("client_id", envB.getClientId());
        envBNode.put("client_secret", envB.getClientSecret());
        config.set("environment_b", envBNode);
        
        // Add endpoints if collection is provided
        ArrayNode endpointsNode = objectMapper.createArrayNode();
        if (collectionPath != null && !collectionPath.isEmpty()) {
            List<String> endpoints = extractEndpointsFromCollection(collectionPath);
            for (String endpoint : endpoints) {
                endpointsNode.add(endpoint);
            }
        }
        config.set("endpoints", endpointsNode);
        
        // Add ignore fields
        ArrayNode ignoreFieldsNode = objectMapper.createArrayNode();
        if (ignoreFields != null && !ignoreFields.isEmpty()) {
            for (String field : ignoreFields) {
                ignoreFieldsNode.add(field);
            }
        } else {
            // Default ignore fields
            ignoreFieldsNode.add("modifiedTime");
            ignoreFieldsNode.add("url");
            ignoreFieldsNode.add("images.url");
            ignoreFieldsNode.add("creationTime");
            ignoreFieldsNode.add("uuid");
        }
        config.set("ignore_fields", ignoreFieldsNode);
        
        // Add output file
        config.put("output_file", "differences.json");
        
        // Save config
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(outputPath), config);
        logger.info("Configuration saved to {}", outputPath);
        
        // Check for missing fields
        List<String> missingFields = new ArrayList<>();
        
        if (envA.getBaseUrl().isEmpty()) missingFields.add("environment_a.base_url");
        if (envA.getAuthUrl().isEmpty()) missingFields.add("environment_a.auth_url");
        if (envA.getClientId().isEmpty()) missingFields.add("environment_a.client_id");
        if (envA.getClientSecret().isEmpty()) missingFields.add("environment_a.client_secret");
        
        if (envB.getBaseUrl().isEmpty()) missingFields.add("environment_b.base_url");
        if (envB.getAuthUrl().isEmpty()) missingFields.add("environment_b.auth_url");
        if (envB.getClientId().isEmpty()) missingFields.add("environment_b.client_id");
        if (envB.getClientSecret().isEmpty()) missingFields.add("environment_b.client_secret");
        
        if (endpointsNode.size() == 0) missingFields.add("endpoints");
        
        if (!missingFields.isEmpty()) {
            logger.warn("The following fields are missing and need to be filled manually:");
            for (String field : missingFields) {
                logger.warn("  - {}", field);
            }
        }
    }
}
