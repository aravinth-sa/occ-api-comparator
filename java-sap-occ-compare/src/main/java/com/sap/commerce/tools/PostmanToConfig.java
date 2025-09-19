package com.sap.commerce.tools;

import org.apache.commons.cli.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;

/**
 * Command-line tool to convert Postman collections and environments to configuration files
 */
public class PostmanToConfig {
    private static final Logger logger = LoggerFactory.getLogger(PostmanToConfig.class);
    
    public static void main(String[] args) {
        // Create command line options
        Options options = new Options();
        
        options.addOption(Option.builder("h")
                .longOpt("help")
                .desc("Show help")
                .build());
        
        options.addOption(Option.builder("c")
                .longOpt("collection")
                .desc("Path to Postman collection JSON file")
                .hasArg()
                .argName("FILE")
                .build());
        
        options.addOption(Option.builder("a")
                .longOpt("env-a")
                .desc("Path to Postman environment A JSON file")
                .hasArg()
                .argName("FILE")
                .required()
                .build());
        
        options.addOption(Option.builder("b")
                .longOpt("env-b")
                .desc("Path to Postman environment B JSON file")
                .hasArg()
                .argName("FILE")
                .required()
                .build());
        
        options.addOption(Option.builder("o")
                .longOpt("output")
                .desc("Output path for generated config file")
                .hasArg()
                .argName("FILE")
                .build());
        
        options.addOption(Option.builder("i")
                .longOpt("ignore-fields")
                .desc("Fields to ignore in comparison (comma-separated)")
                .hasArg()
                .argName("FIELDS")
                .build());
        
        CommandLineParser parser = new DefaultParser();
        HelpFormatter formatter = new HelpFormatter();
        
        try {
            // Parse command line arguments
            CommandLine cmd = parser.parse(options, args);
            
            // Show help if requested
            if (cmd.hasOption("help")) {
                formatter.printHelp("java -cp occ-api-compare.jar " + 
                        PostmanToConfig.class.getName(), options);
                return;
            }
            
            // Get paths
            String collectionPath = cmd.getOptionValue("collection");
            String envAPath = cmd.getOptionValue("env-a");
            String envBPath = cmd.getOptionValue("env-b");
            String outputPath = cmd.getOptionValue("output", "config.json");
            
            // Parse ignore fields
            List<String> ignoreFields = null;
            if (cmd.hasOption("ignore-fields")) {
                ignoreFields = Arrays.asList(cmd.getOptionValue("ignore-fields").split(","));
            }
            
            // Generate config
            PostmanIntegration.generateConfigFromPostman(
                    collectionPath, envAPath, envBPath, outputPath, ignoreFields);
            
            System.out.println("Configuration file generated successfully: " + outputPath);
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            formatter.printHelp("java -cp occ-api-compare.jar " + 
                    PostmanToConfig.class.getName(), options);
            System.exit(1);
        }
    }
}
