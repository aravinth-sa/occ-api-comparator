package com.sap.commerce.tools;

import org.apache.commons.cli.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Runner class that uses a configuration file
 */
public class CompareWithConfig {
    private static final Logger logger = LoggerFactory.getLogger(CompareWithConfig.class);
    
    public static void main(String[] args) {
        // Create command line options
        Options options = new Options();
        
        options.addOption(Option.builder("h")
                .longOpt("help")
                .desc("Show help")
                .build());
        
        options.addOption(Option.builder("c")
                .longOpt("config")
                .desc("Path to the configuration JSON file")
                .hasArg()
                .argName("FILE")
                .required()
                .build());
        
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
            
            // Load configuration
            ConfigHandler.Config config = ConfigHandler.loadConfig(cmd.getOptionValue("config"));
            
            // Create comparer
            OCCApiComparer comparer = new OCCApiComparer(config.getEnvA(), config.getEnvB());
            
            try {
                // Compare each endpoint
                for (String endpoint : config.getEndpoints()) {
                    Map<String, Object> result = comparer.compareResponses(
                            endpoint, null, config.getIgnoreFields());
                    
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
                if (config.getOutputFile() != null) {
                    comparer.saveDifferencesToFile(config.getOutputFile());
                }
            } finally {
                comparer.close();
            }
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            formatter.printHelp("java -cp occ-api-compare.jar " + 
                    CompareWithConfig.class.getName(), options);
            System.exit(1);
        }
    }
}
