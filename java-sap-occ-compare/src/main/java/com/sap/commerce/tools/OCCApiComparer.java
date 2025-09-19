package com.sap.commerce.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.http.HttpEntity;
import org.apache.http.NameValuePair;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.fusesource.jansi.Ansi;
import org.fusesource.jansi.AnsiConsole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static org.fusesource.jansi.Ansi.ansi;

/**
 * Main class to compare OCC API responses from two different environments
 */
public class OCCApiComparer {
    private static final Logger logger = LoggerFactory.getLogger(OCCApiComparer.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    private final Environment envA;
    private final Environment envB;
    private final CloseableHttpClient httpClient;
    private final List<Map<String, Object>> differences;
    
    /**
     * Constructor for OCCApiComparer
     * 
     * @param envA Environment A configuration
     * @param envB Environment B configuration
     */
    public OCCApiComparer(Environment envA, Environment envB) {
        this.envA = envA;
        this.envB = envB;
        this.httpClient = HttpClients.createDefault();
        this.differences = new ArrayList<>();
        
        // Initialize ANSI console for colored output
        AnsiConsole.systemInstall();
    }
    
    /**
     * Authenticate to the OCC API and get an access token
     * 
     * @param env Environment to authenticate
     * @return true if authentication was successful, false otherwise
     */
    public boolean authenticate(Environment env) {
        try {
            HttpPost httpPost = new HttpPost(env.getAuthUrl());
            
            List<NameValuePair> params = new ArrayList<>();
            params.add(new BasicNameValuePair("client_id", env.getClientId()));
            params.add(new BasicNameValuePair("client_secret", env.getClientSecret()));
            params.add(new BasicNameValuePair("grant_type", "client_credentials"));
            
            httpPost.setEntity(new UrlEncodedFormEntity(params));
            
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                int statusCode = response.getStatusLine().getStatusCode();
                
                if (statusCode >= 200 && statusCode < 300) {
                    HttpEntity entity = response.getEntity();
                    String responseBody = EntityUtils.toString(entity);
                    
                    JsonNode authResponse = objectMapper.readTree(responseBody);
                    
                    env.setAccessToken(authResponse.get("access_token").asText());
                    env.setTokenType(authResponse.get("token_type").asText());
                    
                    // Calculate expiration time
                    int expiresIn = authResponse.get("expires_in").asInt();
                    env.setExpiresAt(Instant.now().plusSeconds(expiresIn));
                    
                    logger.info("Successfully authenticated to {}", env.getName());
                    return true;
                } else {
                    logger.error("Authentication failed for {}: HTTP {}", env.getName(), statusCode);
                    return false;
                }
            }
        } catch (Exception e) {
            logger.error("Authentication failed for {}: {}", env.getName(), e.getMessage());
            return false;
        }
    }
    
    /**
     * Call an OCC API endpoint with authentication
     * 
     * @param env Environment to use for the API call
     * @param endpoint API endpoint to call
     * @param params Query parameters for the API call
     * @return A Map containing success status and response data
     */
    public Map<String, Object> callApi(Environment env, String endpoint, Map<String, String> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("data", null);
        
        // Check if token is expired or not set
        if (env.isTokenExpired()) {
            if (!authenticate(env)) {
                return result;
            }
        }
        
        try {
            // Build the URL
            String url = env.getBaseUrl();
            if (!url.endsWith("/") && !endpoint.startsWith("/")) {
                url += "/";
            }
            url += endpoint.startsWith("/") ? endpoint.substring(1) : endpoint;
            
            URIBuilder uriBuilder = new URIBuilder(url);
            
            // Add query parameters if provided
            if (params != null) {
                for (Map.Entry<String, String> entry : params.entrySet()) {
                    uriBuilder.addParameter(entry.getKey(), entry.getValue());
                }
            }
            
            URI uri = uriBuilder.build();
            HttpGet httpGet = new HttpGet(uri);
            
            // Add authentication headers
            httpGet.addHeader("Authorization", env.getTokenType() + " " + env.getAccessToken());
            httpGet.addHeader("Content-Type", "application/json");
            
            try (CloseableHttpResponse response = httpClient.execute(httpGet)) {
                int statusCode = response.getStatusLine().getStatusCode();
                
                if (statusCode >= 200 && statusCode < 300) {
                    HttpEntity entity = response.getEntity();
                    String responseBody = EntityUtils.toString(entity);
                    
                    JsonNode jsonResponse = objectMapper.readTree(responseBody);
                    
                    result.put("success", true);
                    result.put("data", jsonResponse);
                } else {
                    logger.error("API call failed for {} at endpoint {}: HTTP {}", 
                            env.getName(), endpoint, statusCode);
                }
            }
        } catch (Exception e) {
            logger.error("API call failed for {} at endpoint {}: {}", 
                    env.getName(), endpoint, e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Compare API responses from both environments
     * 
     * @param endpoint API endpoint to compare
     * @param params Query parameters for the API call
     * @param ignoreFields Fields to ignore in comparison
     * @return A Map containing comparison results
     */
    public Map<String, Object> compareResponses(String endpoint, Map<String, String> params, List<String> ignoreFields) {
        logger.info("Comparing endpoint: {}", endpoint);
        
        Map<String, Object> result = new HashMap<>();
        result.put("endpoint", endpoint);
        result.put("params", params != null ? params : new HashMap<>());
        result.put("success", false);
        result.put("hasDifferences", false);
        result.put("differences", new ArrayList<>());
        result.put("error", null);
        
        // Call API for both environments
        Map<String, Object> responseA = callApi(envA, endpoint, params);
        Map<String, Object> responseB = callApi(envB, endpoint, params);
        
        boolean successA = (boolean) responseA.get("success");
        boolean successB = (boolean) responseB.get("success");
        
        if (!successA || !successB) {
            result.put("error", "Failed to retrieve data from " + 
                    (!successA ? envA.getName() : envB.getName()));
            return result;
        }
        
        // Mark as successful since both API calls succeeded
        result.put("success", true);
        
        JsonNode dataA = (JsonNode) responseA.get("data");
        JsonNode dataB = (JsonNode) responseB.get("data");
        
        // Filter out ignored fields if specified
        if (ignoreFields != null && !ignoreFields.isEmpty()) {
            dataA = filterIgnoredFields(dataA, ignoreFields);
            dataB = filterIgnoredFields(dataB, ignoreFields);
        }
        
        // Compare the responses
        List<Map<String, Object>> foundDifferences = findDifferences(dataA, dataB, "");
        
        if (!foundDifferences.isEmpty()) {
            result.put("hasDifferences", true);
            result.put("differences", foundDifferences);
            differences.add(result);
        }
        
        return result;
    }
    
    /**
     * Recursively filter out ignored fields from the response
     * 
     * @param data JSON data to filter
     * @param ignoreFields List of field paths to ignore
     * @return Filtered JSON data
     */
    private JsonNode filterIgnoredFields(JsonNode data, List<String> ignoreFields) {
        if (data.isObject()) {
            ObjectNode result = objectMapper.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> fields = data.fields();
            
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String fieldName = field.getKey();
                
                // Skip this field if it's in the ignore list
                if (ignoreFields.contains(fieldName)) {
                    continue;
                }
                
                // Recursively filter child nodes
                result.set(fieldName, filterIgnoredFields(field.getValue(), ignoreFields));
            }
            
            return result;
        } else if (data.isArray()) {
            ArrayNode result = objectMapper.createArrayNode();
            
            for (JsonNode item : data) {
                result.add(filterIgnoredFields(item, ignoreFields));
            }
            
            return result;
        } else {
            return data;
        }
    }
    
    /**
     * Recursively find differences between two JSON structures
     * 
     * @param dataA JSON data from environment A
     * @param dataB JSON data from environment B
     * @param path Current path in the JSON structure
     * @return List of differences found
     */
    private List<Map<String, Object>> findDifferences(JsonNode dataA, JsonNode dataB, String path) {
        List<Map<String, Object>> differences = new ArrayList<>();
        
        if (dataA.isObject() && dataB.isObject()) {
            // Check for fields in A but not in B
            Iterator<String> fieldsA = dataA.fieldNames();
            while (fieldsA.hasNext()) {
                String field = fieldsA.next();
                String newPath = path.isEmpty() ? field : path + "." + field;
                
                if (!dataB.has(field)) {
                    Map<String, Object> diff = new HashMap<>();
                    diff.put("path", newPath);
                    diff.put("type", "missing_in_b");
                    diff.put("valueA", dataA.get(field));
                    diff.put("valueB", null);
                    differences.add(diff);
                } else {
                    // Recursively check values
                    differences.addAll(findDifferences(dataA.get(field), dataB.get(field), newPath));
                }
            }
            
            // Check for fields in B but not in A
            Iterator<String> fieldsB = dataB.fieldNames();
            while (fieldsB.hasNext()) {
                String field = fieldsB.next();
                String newPath = path.isEmpty() ? field : path + "." + field;
                
                if (!dataA.has(field)) {
                    Map<String, Object> diff = new HashMap<>();
                    diff.put("path", newPath);
                    diff.put("type", "missing_in_a");
                    diff.put("valueA", null);
                    diff.put("valueB", dataB.get(field));
                    differences.add(diff);
                }
            }
        } else if (dataA.isArray() && dataB.isArray()) {
            // For simplicity, compare arrays by index
            int maxLength = Math.max(dataA.size(), dataB.size());
            
            for (int i = 0; i < maxLength; i++) {
                String newPath = path + "[" + i + "]";
                
                if (i >= dataA.size()) {
                    Map<String, Object> diff = new HashMap<>();
                    diff.put("path", newPath);
                    diff.put("type", "missing_in_a");
                    diff.put("valueA", null);
                    diff.put("valueB", dataB.get(i));
                    differences.add(diff);
                } else if (i >= dataB.size()) {
                    Map<String, Object> diff = new HashMap<>();
                    diff.put("path", newPath);
                    diff.put("type", "missing_in_b");
                    diff.put("valueA", dataA.get(i));
                    diff.put("valueB", null);
                    differences.add(diff);
                } else {
                    differences.addAll(findDifferences(dataA.get(i), dataB.get(i), newPath));
                }
            }
        } else if (!dataA.equals(dataB)) {
            Map<String, Object> diff = new HashMap<>();
            diff.put("path", path);
            diff.put("type", "value_mismatch");
            diff.put("valueA", dataA);
            diff.put("valueB", dataB);
            differences.add(diff);
        }
        
        return differences;
    }
    
    /**
     * Print all differences found in a readable format
     */
    public void printDifferences() {
        if (differences.isEmpty()) {
            System.out.println(ansi().fg(Ansi.Color.GREEN).a("No differences found between environments!").reset());
            return;
        }
        
        System.out.println(ansi().fg(Ansi.Color.YELLOW)
                .a("Found differences in " + differences.size() + " API calls:")
                .reset());
        
        int diffCount = 1;
        for (Map<String, Object> result : differences) {
            String endpoint = (String) result.get("endpoint");
            Map<String, String> params = (Map<String, String>) result.get("params");
            List<Map<String, Object>> diffs = (List<Map<String, Object>>) result.get("differences");
            
            System.out.println();
            System.out.println(ansi().fg(Ansi.Color.CYAN)
                    .a("Difference #" + diffCount + ": Endpoint " + endpoint)
                    .reset());
            
            if (!params.isEmpty()) {
                try {
                    System.out.println("Parameters: " + objectMapper.writeValueAsString(params));
                } catch (JsonProcessingException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
            
            for (Map<String, Object> diff : diffs) {
                String path = (String) diff.get("path");
                String type = (String) diff.get("type");
                JsonNode valueA = (JsonNode) diff.get("valueA");
                JsonNode valueB = (JsonNode) diff.get("valueB");
                
                System.out.println();
                System.out.println(ansi().fg(Ansi.Color.RED).a("  Path: " + path).reset());
                System.out.println("  Type: " + type);
                
                try {
                    if ("value_mismatch".equals(type)) {
                        System.out.println(ansi().fg(Ansi.Color.GREEN)
                                .a("  Env A: " + objectMapper.writeValueAsString(valueA))
                                .reset());
                        System.out.println(ansi().fg(Ansi.Color.YELLOW)
                                .a("  Env B: " + objectMapper.writeValueAsString(valueB))
                                .reset());
                    } else if ("missing_in_a".equals(type)) {
                        System.out.println(ansi().fg(Ansi.Color.RED).a("  Missing in Env A").reset());
                        System.out.println(ansi().fg(Ansi.Color.YELLOW)
                                .a("  Env B: " + objectMapper.writeValueAsString(valueB))
                                .reset());
                    } else if ("missing_in_b".equals(type)) {
                        System.out.println(ansi().fg(Ansi.Color.GREEN)
                                .a("  Env A: " + objectMapper.writeValueAsString(valueA))
                                .reset());
                        System.out.println(ansi().fg(Ansi.Color.RED).a("  Missing in Env B").reset());
                    }
                } catch (JsonProcessingException e) {
                    logger.error("Error processing JSON for display: {}", e.getMessage());
                }
            }
            
            diffCount++;
        }
    }
    
    /**
     * Save all differences to a JSON file
     * 
     * @param filename Filename to save differences to
     * @throws IOException If there is an error writing to the file
     */
    public void saveDifferencesToFile(String filename) throws IOException {
        if (differences.isEmpty()) {
            logger.info("No differences to save");
            return;
        }
        
        Map<String, Object> output = new HashMap<>();
        output.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        output.put("envA", envA.getName());
        output.put("envB", envB.getName());
        output.put("differences", differences);
        
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(filename), output);
        logger.info("Differences saved to {}", filename);
    }
    
    /**
     * Close resources when done
     */
    public void close() {
        try {
            httpClient.close();
            AnsiConsole.systemUninstall();
        } catch (IOException e) {
            logger.error("Error closing HTTP client: {}", e.getMessage());
        }
    }
}
