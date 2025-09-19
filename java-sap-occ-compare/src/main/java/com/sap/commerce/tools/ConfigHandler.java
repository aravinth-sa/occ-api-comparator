package com.sap.commerce.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handler for configuration file operations
 */
public class ConfigHandler {
    private static final Logger logger = LoggerFactory.getLogger(ConfigHandler.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Load configuration from a JSON file
     * 
     * @param configFile Path to the configuration file
     * @return Configuration object
     * @throws IOException If there is an error reading the file
     */
    public static Config loadConfig(String configFile) throws IOException {
        logger.info("Loading configuration from {}", configFile);
        
        JsonNode rootNode = objectMapper.readTree(new File(configFile));
        
        // Parse environment A
        JsonNode envANode = rootNode.get("environment_a");
        Environment envA = new Environment(
            envANode.get("name").asText(),
            envANode.get("base_url").asText(),
            envANode.get("auth_url").asText(),
            envANode.get("client_id").asText(),
            envANode.get("client_secret").asText()
        );
        
        // Parse environment B
        JsonNode envBNode = rootNode.get("environment_b");
        Environment envB = new Environment(
            envBNode.get("name").asText(),
            envBNode.get("base_url").asText(),
            envBNode.get("auth_url").asText(),
            envBNode.get("client_id").asText(),
            envBNode.get("client_secret").asText()
        );
        
        // Parse endpoints
        List<String> endpoints = new ArrayList<>();
        JsonNode endpointsNode = rootNode.get("endpoints");
        if (endpointsNode != null && endpointsNode.isArray()) {
            for (JsonNode endpoint : endpointsNode) {
                endpoints.add(endpoint.asText());
            }
        }
        
        // Parse ignore fields
        List<String> ignoreFields = new ArrayList<>();
        JsonNode ignoreFieldsNode = rootNode.get("ignore_fields");
        if (ignoreFieldsNode != null && ignoreFieldsNode.isArray()) {
            for (JsonNode field : ignoreFieldsNode) {
                ignoreFields.add(field.asText());
            }
        }
        
        // Parse output file
        String outputFile = null;
        JsonNode outputFileNode = rootNode.get("output_file");
        if (outputFileNode != null && !outputFileNode.isNull()) {
            outputFile = outputFileNode.asText();
        }
        
        return new Config(envA, envB, endpoints, ignoreFields, outputFile);
    }
    
    /**
     * Configuration class to hold all settings
     */
    public static class Config {
        private final Environment envA;
        private final Environment envB;
        private final List<String> endpoints;
        private final List<String> ignoreFields;
        private final String outputFile;
        
        public Config(Environment envA, Environment envB, List<String> endpoints, 
                     List<String> ignoreFields, String outputFile) {
            this.envA = envA;
            this.envB = envB;
            this.endpoints = endpoints;
            this.ignoreFields = ignoreFields;
            this.outputFile = outputFile;
        }
        
        public Environment getEnvA() {
            return envA;
        }
        
        public Environment getEnvB() {
            return envB;
        }
        
        public List<String> getEndpoints() {
            return endpoints;
        }
        
        public List<String> getIgnoreFields() {
            return ignoreFields;
        }
        
        public String getOutputFile() {
            return outputFile;
        }
    }
}
