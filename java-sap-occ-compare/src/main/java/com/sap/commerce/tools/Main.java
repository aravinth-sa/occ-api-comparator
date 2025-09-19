package com.sap.commerce.tools;

import org.apache.commons.cli.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Main class for the SAP Commerce Cloud OCC API Comparison Tool
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    
    public static void main(String[] args) {
        // Create command line options
        Options options = createOptions();
        
        CommandLineParser parser = new DefaultParser();
        HelpFormatter formatter = new HelpFormatter();
        
        try {
            // Parse command line arguments
            CommandLine cmd = parser.parse(options, args);
            
            // Show help if requested
            if (cmd.hasOption("help")) {
                formatter.printHelp("java -jar occ-api-compare.jar", options);
                return;
            }
            
            // Check for required options
            if (!cmd.hasOption("env-a-name") || !cmd.hasOption("env-a-base-url") ||
                !cmd.hasOption("env-a-auth-url") || !cmd.hasOption("env-a-client-id") ||
                !cmd.hasOption("env-a-client-secret") || !cmd.hasOption("env-b-name") ||
                !cmd.hasOption("env-b-base-url") || !cmd.hasOption("env-b-auth-url") ||
                !cmd.hasOption("env-b-client-id") || !cmd.hasOption("env-b-client-secret") ||
                !cmd.hasOption("endpoints")) {
                
                System.err.println("Missing required options");
                formatter.printHelp("java -jar occ-api-compare.jar", options);
                return;
            }
            
            // Create environment objects
            Environment envA = new Environment(
                cmd.getOptionValue("env-a-name"),
                cmd.getOptionValue("env-a-base-url"),
                cmd.getOptionValue("env-a-auth-url"),
                cmd.getOptionValue("env-a-client-id"),
                cmd.getOptionValue("env-a-client-secret")
            );
            
            Environment envB = new Environment(
                cmd.getOptionValue("env-b-name"),
                cmd.getOptionValue("env-b-base-url"),
                cmd.getOptionValue("env-b-auth-url"),
                cmd.getOptionValue("env-b-client-id"),
                cmd.getOptionValue("env-b-client-secret")
            );
            
            // Create comparer
            OCCApiComparer comparer = new OCCApiComparer(envA, envB);
            
            try {
                // Parse endpoints
                String[] endpoints = cmd.getOptionValue("endpoints").split(",");
                
                // Parse ignore fields
                List<String> ignoreFields = null;
                if (cmd.hasOption("ignore-fields")) {
                    ignoreFields = Arrays.asList(cmd.getOptionValue("ignore-fields").split(","));
                }
                
                // Compare each endpoint
                for (String endpoint : endpoints) {
                    endpoint = endpoint.trim();
                    Map<String, Object> result = comparer.compareResponses(endpoint, null, ignoreFields);
                    
                    boolean success = (boolean) result.get("success");
                    boolean hasDifferences = (boolean) result.get("hasDifferences");
                    
                    if (success) {
                        if (hasDifferences) {
                            logger.info("Found differences in endpoint {}", endpoint);
                        } else {
                            logger.info("No differences found in endpoint {}", endpoint);
                        }
                    } else {
                        String error = (String) result.get("error");
                        logger.error("Failed to compare endpoint {}: {}", endpoint, error);
                    }
                }
                
                // Print differences
                comparer.printDifferences();
                
                // Save differences to file if specified
                if (cmd.hasOption("output-file")) {
                    comparer.saveDifferencesToFile(cmd.getOptionValue("output-file"));
                }
            } finally {
                comparer.close();
            }
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            formatter.printHelp("java -jar occ-api-compare.jar", options);
            System.exit(1);
        }
    }
    
    /**
     * Create command line options
     * 
     * @return Options object with all defined options
     */
    private static Options createOptions() {
        Options options = new Options();
        
        // Help option
        options.addOption(Option.builder("h")
                .longOpt("help")
                .desc("Show help")
                .build());
        
        // Environment A options
        options.addOption(Option.builder()
                .longOpt("env-a-name")
                .desc("Name of environment A")
                .hasArg()
                .argName("NAME")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-a-base-url")
                .desc("Base URL for environment A OCC API")
                .hasArg()
                .argName("URL")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-a-auth-url")
                .desc("Auth URL for environment A")
                .hasArg()
                .argName("URL")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-a-client-id")
                .desc("Client ID for environment A")
                .hasArg()
                .argName("ID")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-a-client-secret")
                .desc("Client secret for environment A")
                .hasArg()
                .argName("SECRET")
                .build());
        
        // Environment B options
        options.addOption(Option.builder()
                .longOpt("env-b-name")
                .desc("Name of environment B")
                .hasArg()
                .argName("NAME")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-b-base-url")
                .desc("Base URL for environment B OCC API")
                .hasArg()
                .argName("URL")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-b-auth-url")
                .desc("Auth URL for environment B")
                .hasArg()
                .argName("URL")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-b-client-id")
                .desc("Client ID for environment B")
                .hasArg()
                .argName("ID")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("env-b-client-secret")
                .desc("Client secret for environment B")
                .hasArg()
                .argName("SECRET")
                .build());
        
        // Other options
        options.addOption(Option.builder()
                .longOpt("endpoints")
                .desc("Comma-separated list of API endpoints to compare")
                .hasArg()
                .argName("ENDPOINTS")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("ignore-fields")
                .desc("Comma-separated list of fields to ignore in comparison")
                .hasArg()
                .argName("FIELDS")
                .build());
        
        options.addOption(Option.builder()
                .longOpt("output-file")
                .desc("File to save differences to (JSON format)")
                .hasArg()
                .argName("FILE")
                .build());
        
        return options;
    }
}
